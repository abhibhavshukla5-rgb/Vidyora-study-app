package com.example

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ai.VidyoraAiService
import com.example.core.data.OwnerRepository
import com.example.core.data.StudentRepository
import com.example.core.firebase.attemptAutoSignIn
import com.example.core.firebase.authStateFlow
import com.example.core.firebase.isVerifiedBootstrappedOwner
import com.example.core.firebase.onGoogleSignInClicked
import com.example.core.firebase.signOutUser
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.RedSoft
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.VidyoraLearnTheme
import com.example.ui.theme.VidyoraVectorLogo
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors
import com.example.vidyora.control.ControlViewModel
import com.example.vidyora.control.VidyoraControlRoot
import com.example.vidyora.learn.LearnViewModel
import com.example.vidyora.learn.VidyoraLearnRoot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private enum class EcosystemSurface {
    LEARN,
    CONTROL
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val credentialManager = remember { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )

    if (currentUser == null) {
        AuthScreen(
            credentialManager = credentialManager,
            onSignInSuccess = {}
        )
        return
    }

    val user = currentUser!!
    val uid = user.uid

    androidx.compose.runtime.key(uid) {
        val db = remember(appContext) {
            FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        }

        var isOwnerOrAdmin by remember(uid) {
            mutableStateOf(user.isVerifiedBootstrappedOwner())
        }
        LaunchedEffect(uid) {
            if (!isOwnerOrAdmin) {
                isOwnerOrAdmin = try {
                    db.collection("admins").document(uid).get().await().exists()
                } catch (_: Exception) {
                    false
                }
            }
        }

        var activeSurface by rememberSaveable(uid) {
            mutableStateOf(
                if (user.isVerifiedBootstrappedOwner()) EcosystemSurface.CONTROL
                else EcosystemSurface.LEARN
            )
        }

        // If owner role resolves asynchronously from /admins/{uid}, default stays Learn unless switched
        if (isOwnerOrAdmin && activeSurface == EcosystemSurface.CONTROL) {
            BackHandler { activeSurface = EcosystemSurface.LEARN }
            val controlVm: ControlViewModel = viewModel(
                key = "control_$uid",
                factory = viewModelFactory {
                    initializer {
                        ControlViewModel(
                            repo = OwnerRepository(db),
                            db = db,
                            ownerUid = uid,
                            ownerEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            VidyoraControlRoot(
                vm = controlVm,
                onSwitchToLearn = { activeSurface = EcosystemSurface.LEARN },
                onSignOut = { signOutUser(credentialManager, scope) }
            )
        } else {
            val learnVm: LearnViewModel = viewModel(
                key = "learn_$uid",
                factory = viewModelFactory {
                    initializer {
                        LearnViewModel(
                            repo = StudentRepository(db),
                            aiService = VidyoraAiService(),
                            currentUserId = uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName ?: "Student"
                        )
                    }
                }
            )
            VidyoraLearnRoot(
                vm = learnVm,
                isOwnerAccount = isOwnerOrAdmin,
                onSwitchToControl = {
                    if (isOwnerOrAdmin) activeSurface = EcosystemSurface.CONTROL
                },
                onSignOut = { signOutUser(credentialManager, scope) }
            )
        }
    }
}

@Composable
private fun AuthScreen(
    credentialManager: CredentialManager,
    onSignInSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var checkingAuto by remember { mutableStateOf(true) }
    var signingIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                checkingAuto = false
                onSignInSuccess()
            },
            onUnauthenticated = {
                checkingAuto = false
            },
            scope = scope
        )
    }

    VidyoraLearnTheme {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VidyoraVectorLogo(size = 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("VIDYORA AI", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Learn Smarter. Think Deeper. Achieve More.", style = MaterialTheme.typography.labelMedium, color = RoyalIndigo)
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.img_student_hero_1796302279983),
                        contentDescription = "Vidyora AI Educational Ecosystem",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Card(shape = VidyoraCardShape, colors = learnCardColors(), border = learnCardBorder()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AuthFeatureRow(
                                icon = Icons.Rounded.School,
                                title = "VIDYORA LEARN",
                                subtitle = "Student learning workspace: Notes, Timed Quizzes, Mistake Book, Flashcards & Planner."
                            )
                            AuthFeatureRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "VIDYORA GENIUS & INSIGHTS",
                                subtitle = "8-mode multimodal AI tutor, study schedule generator, and weakness analytics."
                            )
                            AuthFeatureRow(
                                icon = Icons.Rounded.Lock,
                                title = "VIDYORA CONTROL (Owner Restricted)",
                                subtitle = "Private Command Center unlocked strictly for the verified platform owner."
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(14.dp), color = RedSoft) {
                            Text(
                                text = errorMessage!!,
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonRed
                            )
                        }
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            signingIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    signingIn = false
                                    onSignInSuccess()
                                },
                                onAuthError = { msg ->
                                    signingIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    signingIn = false
                                }
                            )
                        },
                        enabled = !checkingAuto && !signingIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
                    ) {
                        if (checkingAuto || signingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(if (checkingAuto) "Checking session..." else "Signing in with Google...")
                        } else {
                            Text("Continue with Google", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    Text(
                        "Public sign-in opens Vidyora Learn. Administrative access is restricted by Firebase security rules to the verified owner identity.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = ElectricViolet, modifier = Modifier.padding(top = 2.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        }
    }
}
