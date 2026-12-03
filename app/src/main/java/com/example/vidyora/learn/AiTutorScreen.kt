package com.example.vidyora.learn

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.ai.TutorMode
import com.example.core.firebase.UiState
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.learnCardBorder
import com.example.ui.theme.learnCardColors

@Composable
fun AiTutorScreen(vm: LearnViewModel) {
    val messagesState by vm.aiMessagesState.collectAsStateWithLifecycle()
    val streamState by vm.aiStreamState.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val userSubjects = profile?.subjects?.ifEmpty { listOf("Physics", "Mathematics", "Chemistry", "Biology") }
        ?: listOf("Physics", "Mathematics", "Chemistry", "Biology")

    var selectedMode by remember { mutableStateOf(TutorMode.STEP_BY_STEP) }
    var selectedSubject by remember(userSubjects) { mutableStateOf(userSubjects.first()) }
    var promptText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            attachedBitmap = runCatching {
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
        }
    }

    val usedToday = messages.count { it.role == "user" }
    val quotaLimit = vm.dailyAiQuotaLimit()

    Column(modifier = Modifier.fillMaxSize()) {
        // Tutor Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vidyora_mascot_1796302279697),
                            contentDescription = "Vidyora Genius Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("VIDYORA GENIUS", style = MaterialTheme.typography.titleMedium, color = RoyalIndigo)
                            Text("Gemini AI Academic Tutor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LavenderSurface
                    ) {
                        Text(
                            "$usedToday / $quotaLimit quota",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalIndigo
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(userSubjects) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TutorMode.entries) { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalIndigo,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
        }

        // Conversation List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamState is AiStreamState.Idle) {
                item {
                    Card(
                        shape = VidyoraCardShape,
                        colors = learnCardColors(),
                        border = learnCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Ask anything in $selectedSubject", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Choose any of the 8 explanation modes above, or attach a photo of a handwritten problem using the gallery icon.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = { promptText = "Derive Gauss's Law with a clear step-by-step example." },
                                    label = { Text("Gauss Law example") }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { promptText = "Explain Integration by Parts using ILATE rule." },
                                    label = { Text("ILATE trick") }
                                )
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.90f),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) RoyalIndigo else MaterialTheme.colorScheme.surface
                        ),
                        border = if (isUser) null else learnCardBorder()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isUser) "${msg.subjectName} • ${msg.mode}" else "Vidyora Genius (${msg.mode})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUser) PureWhite.copy(alpha = 0.8f) else RoyalIndigo
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) PureWhite else MaterialTheme.colorScheme.onSurface
                            )
                            if (!isUser) {
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(msg.text)) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy answer", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { vm.bookmarkAiAnswer(msg) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save answer", modifier = Modifier.size(18.dp))
                                    }
                                    val lastUserPrompt = messages.lastOrNull { it.role == "user" }?.text
                                    if (!lastUserPrompt.isNullOrBlank()) {
                                        IconButton(
                                            onClick = { vm.askAiTutor(lastUserPrompt, selectedMode, selectedSubject) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (val st = streamState) {
                is AiStreamState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Vidyora Genius is thinking...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiStreamState.Streaming -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = learnCardColors(),
                            border = learnCardBorder()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Streaming live...", style = MaterialTheme.typography.labelSmall, color = RoyalIndigo)
                                Spacer(Modifier.height(4.dp))
                                Text(st.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                is AiStreamState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Text(
                                st.message,
                                modifier = Modifier.padding(14.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                AiStreamState.Idle -> Unit
            }
        }

        // Attached Image Preview + Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                attachedBitmap?.let { bmp ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Attached question image",
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Image attached", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { attachedBitmap = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove image")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("ai_attach_photo_btn")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach question photo", tint = RoyalIndigo)
                    }
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = { Text("Ask a doubt or paste a problem...") },
                        modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                        shape = RoundedCornerShape(16.dp),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RoyalIndigo)
                    ) {
                        IconButton(
                            onClick = {
                                val q = promptText
                                val img = attachedBitmap
                                promptText = ""
                                attachedBitmap = null
                                vm.askAiTutor(q, selectedMode, selectedSubject, img)
                            },
                            enabled = promptText.isNotBlank() && streamState !is AiStreamState.Loading,
                            modifier = Modifier.fillMaxSize().testTag("ai_send_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send question", tint = PureWhite)
                        }
                    }
                }
            }
        }
    }
}
