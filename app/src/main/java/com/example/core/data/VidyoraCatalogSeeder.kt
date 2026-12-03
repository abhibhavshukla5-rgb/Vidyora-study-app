package com.example.core.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object VidyoraCatalogSeeder {

    suspend fun bootstrapInitialEcosystem(db: FirebaseFirestore, ownerEmail: String, ownerUid: String): Result<Unit> = runCatching {
        // 1. Platform settings
        db.collection("platformSettings").document("global").set(
            mapOf(
                "appName" to "Vidyora AI",
                "tagline" to "Learn Smarter. Think Deeper. Achieve More.",
                "supportEmail" to "support@vidyora.ai",
                "maintenanceMode" to false,
                "communityEnabled" to true,
                "aiTutorEnabled" to true,
                "razorpayMode" to "test",
                "boards" to listOf("CBSE", "ICSE", "State Board", "JEE / NEET"),
                "classes" to listOf("Class 9", "Class 10", "Class 11", "Class 12", "Dropper / Competitive"),
                "freeDailyAiQuota" to 10L,
                "proDailyAiQuota" to 75L,
                "premiumDailyAiQuota" to 250L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // 2. Owner Admin record
        db.collection("admins").document(ownerUid).set(
            mapOf(
                "uid" to ownerUid,
                "email" to ownerEmail,
                "role" to "owner",
                "displayName" to "Platform Owner",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // 3. Three Subscription Plans
        val plans = listOf(
            mapOf(
                "planCode" to "free",
                "title" to "FREE",
                "priceInr" to 0L,
                "billingPeriod" to "monthly",
                "description" to "Essential study notes, daily goals, chapter tracking & starter AI doubts.",
                "dailyAiQuota" to 10L,
                "features" to listOf(
                    "Core study notes library",
                    "Daily goals & streak tracker",
                    "Chapter progress tracking",
                    "10 AI tutor doubts / day",
                    "Starter chapter quizzes"
                ),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "planCode" to "pro",
                "title" to "PRO",
                "priceInr" to 99L,
                "billingPeriod" to "monthly",
                "description" to "Complete exam prep with AI Tutor, Mistake Book, Smart Planner & Bookmarks.",
                "dailyAiQuota" to 75L,
                "features" to listOf(
                    "Full study notes & authorized PDFs",
                    "Expanded chapter & topic quizzes",
                    "75 AI tutor requests / day",
                    "Personal Mistake Book & revision",
                    "Smart Study Planner & Bookmarks"
                ),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "planCode" to "premium",
                "title" to "PREMIUM",
                "priceInr" to 199L,
                "billingPeriod" to "monthly",
                "description" to "Everything in Pro plus Mock Exams, AI Schedules & Deep Analytics.",
                "dailyAiQuota" to 250L,
                "features" to listOf(
                    "Everything in Pro",
                    "250 AI tutor requests / day",
                    "AI-personalized study schedules",
                    "Full Mock Examinations & custom tests",
                    "Vidyora Insights deep weakness analytics"
                ),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        plans.forEach { plan ->
            db.collection("plans").document(plan["planCode"] as String).set(plan).await()
        }

        // 4. Subjects
        val subjects = listOf(
            Triple("sub_physics_12", "Physics", "science"),
            Triple("sub_math_12", "Mathematics", "calculate"),
            Triple("sub_chem_12", "Chemistry", "biotech"),
            Triple("sub_bio_12", "Biology", "spa")
        )
        subjects.forEach { (id, name, icon) ->
            db.collection("subjects").document(id).set(
                mapOf(
                    "name" to name,
                    "board" to "CBSE",
                    "studentClass" to "Class 12",
                    "iconKey" to icon,
                    "published" to true,
                    "chapterCount" to 2L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 5. Chapters
        val chapters = listOf(
            mapOf(
                "id" to "ch_phys_electro",
                "subjectId" to "sub_physics_12",
                "subjectName" to "Physics",
                "studentClass" to "Class 12",
                "board" to "CBSE",
                "title" to "Electrostatics & Gauss Law",
                "summary" to "Electric charge conservation, Coulomb's law in vector form, electric field lines, electric flux, and Gauss's theorem applications.",
                "keyFormulas" to listOf(
                    "F = (1 / 4πε₀) · (q₁q₂ / r²)",
                    "Φ = ∮ E · dA = q_enclosed / ε₀",
                    "E (infinite line) = λ / (2πε₀r)"
                ),
                "orderIndex" to 1L
            ),
            mapOf(
                "id" to "ch_math_calc",
                "subjectId" to "sub_math_12",
                "subjectName" to "Mathematics",
                "studentClass" to "Class 12",
                "board" to "CBSE",
                "title" to "Integrals & Definite Areas",
                "summary" to "Indefinite integration by substitution and parts, partial fractions, Fundamental Theorem of Calculus, and area under curves.",
                "keyFormulas" to listOf(
                    "∫ xⁿ dx = xⁿ⁺¹ / (n + 1) + C (n ≠ -1)",
                    "∫ u dv = uv - ∫ v du",
                    "∫ₐᵇ f(x) dx = F(b) - F(a)"
                ),
                "orderIndex" to 1L
            ),
            mapOf(
                "id" to "ch_chem_kinetics",
                "subjectId" to "sub_chem_12",
                "subjectName" to "Chemistry",
                "studentClass" to "Class 12",
                "board" to "CBSE",
                "title" to "Chemical Kinetics",
                "summary" to "Rate of reaction, order & molecularity, integrated rate equations for zero and first order, half-life, and Arrhenius equation.",
                "keyFormulas" to listOf(
                    "k = (2.303 / t) · log([R]₀ / [R])",
                    "t₁/₂ (first order) = 0.693 / k",
                    "k = A · e^(-Ea / RT)"
                ),
                "orderIndex" to 1L
            )
        )
        chapters.forEach { ch ->
            val id = ch["id"] as String
            db.collection("chapters").document(id).set(
                ch.filterKeys { it != "id" } + mapOf(
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // 6. Original Copyrighted Notes
        val notes = listOf(
            mapOf(
                "id" to "note_gauss_law",
                "subjectId" to "sub_physics_12",
                "subjectName" to "Physics",
                "chapterId" to "ch_phys_electro",
                "chapterTitle" to "Electrostatics & Gauss Law",
                "topicTitle" to "Gauss's Theorem & Symmetric Fields",
                "studentClass" to "Class 12",
                "board" to "CBSE",
                "contentMarkdown" to """
                    1. Core Statement
                    The total electric flux Φ through any closed Gaussian surface equals 1/ε₀ times the net charge enclosed inside that surface: Φ = q_enclosed / ε₀.

                    2. Three-Step Problem Strategy
                    • Choose a Gaussian surface matching symmetry (spherical, cylindrical, or pillbox).
                    • Evaluate E · dA where E is constant and normal to the surface.
                    • Sum only the charges strictly enclosed inside the Gaussian boundary.

                    3. Exam Traps to Avoid
                    • Charges outside the Gaussian surface affect the field at points, yet contribute zero net flux through the closed surface.
                    • Always check dielectric constant κ when medium is not vacuum: ε = κ ε₀.
                """.trimIndent(),
                "creatorName" to "Vidyora Academic Board",
                "ownershipInfo" to "Original Educational Material owned by Vidyora AI",
                "licenseType" to "Vidyora Proprietary Academic License",
                "sourceAttribution" to "Vidyora Physics Curriculum Lab",
                "copyrightNotice" to "© 2026 Vidyora AI. Authorized for registered student study only.",
                "downloadPermitted" to true,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            mapOf(
                "id" to "note_integration_parts",
                "subjectId" to "sub_math_12",
                "subjectName" to "Mathematics",
                "chapterId" to "ch_math_calc",
                "chapterTitle" to "Integrals & Definite Areas",
                "topicTitle" to "Integration by Parts & ILATE Rule",
                "studentClass" to "Class 12",
                "board" to "CBSE",
                "contentMarkdown" to """
                    1. Standard Formula
                    ∫ u(x) · v(x) dx = u(x) ∫ v(x) dx − ∫ [u'(x) · ∫ v(x) dx] dx

                    2. Choosing First Function (ILATE)
                    Priority order for choosing u(x): Inverse Trig → Logarithmic → Algebraic → Trigonometric → Exponential.

                    3. Classic Board Pattern
                    ∫ eˣ [f(x) + f'(x)] dx = eˣ f(x) + C. Always scan for this structure before applying full parts twice!
                """.trimIndent(),
                "creatorName" to "Vidyora Academic Board",
                "ownershipInfo" to "Original Educational Material owned by Vidyora AI",
                "licenseType" to "Vidyora Proprietary Academic License",
                "sourceAttribution" to "Vidyora Mathematics Curriculum Lab",
                "copyrightNotice" to "© 2026 Vidyora AI. Authorized for registered student study only.",
                "downloadPermitted" to true,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        notes.forEach { n ->
            val id = n["id"] as String
            db.collection("notes").document(id).set(n.filterKeys { it != "id" }).await()
        }

        // 7. Quiz Set
        db.collection("quizzes").document("quiz_electrostatics_1").set(
            mapOf(
                "subjectId" to "sub_physics_12",
                "subjectName" to "Physics",
                "chapterId" to "ch_phys_electro",
                "chapterTitle" to "Electrostatics & Gauss Law",
                "title" to "Electrostatics Mastery Check",
                "quizType" to "chapter",
                "durationMinutes" to 10L,
                "questions" to listOf(
                    mapOf(
                        "prompt" to "If a charge q is placed at the center of a cube of side a, what is the electric flux through ONE face of the cube?",
                        "options" to listOf("q / ε₀", "q / 6ε₀", "6q / ε₀", "q / 4πε₀a²"),
                        "correctIndex" to 1L,
                        "explanation" to "Total flux through all 6 symmetric faces is q/ε₀ by Gauss's Law, so one face receives q/(6ε₀)."
                    ),
                    mapOf(
                        "prompt" to "What happens to the electrostatic force between two point charges if the distance between them is doubled?",
                        "options" to listOf("Doubles", "Halves", "Becomes one-fourth", "Becomes four times"),
                        "correctIndex" to 2L,
                        "explanation" to "By Coulomb's law, F ∝ 1/r². Doubling r reduces force by 2² = 4."
                    ),
                    mapOf(
                        "prompt" to "The SI unit of electric flux is:",
                        "options" to listOf("N·m²/C", "N/C", "J/C", "V/m"),
                        "correctIndex" to 0L,
                        "explanation" to "Φ = E · A, where E is in N/C and A is in m², giving N·m²/C."
                    )
                ),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // 8. Announcement
        db.collection("announcements").document("ann_welcome_2026").set(
            mapOf(
                "title" to "Welcome to VIDYORA AI Ecosystem",
                "message" to "Explore Vidyora Genius AI Tutor with 8 explanation modes, Spaced-Repetition Flashcards, and Smart Study Schedules.",
                "category" to "Launch",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
