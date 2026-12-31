package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudentEntity::class,
        AdminEntity::class,
        SubjectEntity::class,
        SyllabusEntity::class,
        SyllabusTopicEntity::class,
        TimetableSlotEntity::class,
        LessonLogEntity::class,
        AiMessageEntity::class,
        ExamEntity::class,
        ExamScriptPhotoEntity::class,
        ExamChallengeEntity::class,
        NotebookEntryEntity::class,
        AnnouncementEntity::class,
        DiscussionMessageEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudyProDatabase : RoomDatabase() {
    abstract fun dao(): StudyProDao

    companion object {
        @Volatile
        private var INSTANCE: StudyProDatabase? = null

        fun getInstance(context: Context): StudyProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyProDatabase::class.java,
                    "study_pro_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Seeds authentic ZIMSEC O Level & A Level subject metadata, AI Subject Teachers,
 * and structured syllabus reference outlines (clearly labeled as reference guides
 * linking to zimsec.co.zw — no fabricated copyrighted past papers or PDFs).
 */
object DatabaseSeeder {
    suspend fun seedIfEmpty(dao: StudyProDao) {
        if (dao.countSubjects() > 0) return

        val subjects = listOf(
            // O LEVEL
            SubjectEntity(
                name = "Mathematics", level = "O Level", syllabusCode = "4004", department = "Sciences",
                teacherName = "Mr Anderson", teacherTitle = "Senior Mathematics Tutor",
                teacherPersonality = "Patient, structured, step-by-step problem solver who rewards neat working.",
                description = "Number, Algebra, Geometry, Trigonometry, Matrices, Vectors, Statistics & Probability.",
                colorHex = 0xFF0D3B2E
            ),
            SubjectEntity(
                name = "English Language", level = "O Level", syllabusCode = "4005", department = "Languages",
                teacherName = "Mrs Tendai", teacherTitle = "Lead English Educator",
                teacherPersonality = "Warm, articulate coach focused on clarity, comprehension, and composition craft.",
                description = "Comprehension, Summary, Directed Writing, Essays, Grammar & Language Structures.",
                colorHex = 0xFF1F6A73
            ),
            SubjectEntity(
                name = "Combined Science", level = "O Level", syllabusCode = "4003", department = "Sciences",
                teacherName = "Dr Patricia", teacherTitle = "Integrated Science Specialist",
                teacherPersonality = "Encouraging, experiment-minded tutor using everyday Zimbabwean examples.",
                description = "Integrated Biology, Chemistry & Physics fundamentals and laboratory skills.",
                colorHex = 0xFF1B6E43
            ),
            SubjectEntity(
                name = "Biology", level = "O Level", syllabusCode = "4025", department = "Sciences",
                teacherName = "Dr Patricia", teacherTitle = "Biology Specialist",
                teacherPersonality = "Detailed visual teacher emphasizing labeled diagrams and biological terminology.",
                description = "Cell Structure, Nutrition, Transport, Respiration, Genetics & Ecology.",
                colorHex = 0xFF2E6F40
            ),
            SubjectEntity(
                name = "Chemistry", level = "O Level", syllabusCode = "4024", department = "Sciences",
                teacherName = "Dr Williams", teacherTitle = "Chemistry Specialist",
                teacherPersonality = "Precise, energetic mentor emphasizing balanced equations and mole ratios.",
                description = "Atomic Structure, Stoichiometry, Acids/Bases, Electrolysis, Organic Chemistry.",
                colorHex = 0xFF7B4F19
            ),
            SubjectEntity(
                name = "Physics", level = "O Level", syllabusCode = "4023", department = "Sciences",
                teacherName = "Mr Thompson", teacherTitle = "Physics Specialist",
                teacherPersonality = "Logical coach linking formulas to real motion, circuits, and energy.",
                description = "Measurements, Kinematics, Dynamics, Waves, Electricity, Magnetism & Atomic Physics.",
                colorHex = 0xFF234E70
            ),
            SubjectEntity(
                name = "Geography", level = "O Level", syllabusCode = "4022", department = "Humanities",
                teacherName = "Mrs Charlotte", teacherTitle = "Geography Educator",
                teacherPersonality = "Practical map-work guide connecting weather, landforms, and sustainable development.",
                description = "Weather & Climate, Landforms, Ecosystems, Population, Agriculture & Map Reading.",
                colorHex = 0xFF3E6B5C
            ),
            SubjectEntity(
                name = "History", level = "O Level", syllabusCode = "4044", department = "Humanities",
                teacherName = "Mr Harrison", teacherTitle = "History Educator",
                teacherPersonality = "Engaging storyteller focused on source analysis, causes, and structured essays.",
                description = "Pre-colonial Zimbabwe, Chimurenga, Southern Africa, World Wars & International Affairs.",
                colorHex = 0xFF6B3E26
            ),
            SubjectEntity(
                name = "Principles of Accounting", level = "O Level", syllabusCode = "4051", department = "Commercials",
                teacherName = "Mrs Elizabeth", teacherTitle = "Accounting Specialist",
                teacherPersonality = "Meticulous mentor stressing double-entry accuracy and clean financial statements.",
                description = "Books of Prime Entry, Trial Balance, Financial Statements, Ratios & Cash Books.",
                colorHex = 0xFF8A6518
            ),
            SubjectEntity(
                name = "Computer Science", level = "O Level", syllabusCode = "4021", department = "Tech",
                teacherName = "Mr Moyo", teacherTitle = "Computing & ICT Tutor",
                teacherPersonality = "Hands-on systems thinker teaching algorithms, logic gates, and clean pseudocode.",
                description = "Hardware, Software, Data Representation, Databases, Algorithms & Cybersecurity.",
                colorHex = 0xFF2D4759
            ),
            SubjectEntity(
                name = "Shona", level = "O Level", syllabusCode = "4007", department = "Languages",
                teacherName = "Mrs Ndlovu", teacherTitle = "Indigenous Languages Tutor",
                teacherPersonality = "Culturally grounded mentor supporting fluent Shona writing and literature.",
                description = "Nzwisiso, Pfupiso, Rondedzero, Mutauro & Uvaranomwe.",
                colorHex = 0xFF4F5D2F
            ),
            SubjectEntity(
                name = "Ndebele", level = "O Level", syllabusCode = "4008", department = "Languages",
                teacherName = "Mr Ncube", teacherTitle = "IsiNdebele Educator",
                teacherPersonality = "Supportive educator strengthening grammar, idioms, and composition mastery.",
                description = "Indaba, Ukufinyeza, Ulimi, Izaga & Izincwadi zokubala.",
                colorHex = 0xFF5A4E3C
            ),

            // A LEVEL
            SubjectEntity(
                name = "Pure Mathematics", level = "A Level", syllabusCode = "6042", department = "Sciences",
                teacherName = "Mr Anderson", teacherTitle = "A Level Mathematics Chair",
                teacherPersonality = "Rigorous proof-oriented coach preparing learners for paper precision.",
                description = "Algebra, Calculus, Differential Equations, Complex Numbers, Coordinate Geometry & Vectors.",
                colorHex = 0xFF0D3B2E
            ),
            SubjectEntity(
                name = "Biology", level = "A Level", syllabusCode = "6030", department = "Sciences",
                teacherName = "Dr Patricia", teacherTitle = "A Level Biology Specialist",
                teacherPersonality = "Analytical mentor linking biochemistry, genetics, and practical microscopy.",
                description = "Biomolecules, Cell Biology, Enzymes, Genetics, Immunity, Ecology & Inheritance.",
                colorHex = 0xFF2E6F40
            ),
            SubjectEntity(
                name = "Chemistry", level = "A Level", syllabusCode = "6031", department = "Sciences",
                teacherName = "Dr Williams", teacherTitle = "A Level Chemistry Specialist",
                teacherPersonality = "Structured physical, inorganic, and organic mechanisms specialist.",
                description = "Energetics, Equilibria, Kinetics, Transition Elements & Organic Synthesis.",
                colorHex = 0xFF7B4F19
            ),
            SubjectEntity(
                name = "Physics", level = "A Level", syllabusCode = "6032", department = "Sciences",
                teacherName = "Mr Thompson", teacherTitle = "A Level Physics Specialist",
                teacherPersonality = "Quantitative problem-solver focused on derivations, fields, and error analysis.",
                description = "Mechanics, Fields, Oscillations, Electromagnetism, Quantum & Nuclear Physics.",
                colorHex = 0xFF234E70
            ),
            SubjectEntity(
                name = "Economics", level = "A Level", syllabusCode = "6073", department = "Commercials",
                teacherName = "Dr Mutasa", teacherTitle = "Economics Lecturer",
                teacherPersonality = "Data-driven strategist linking economic graphs to regional policy evaluation.",
                description = "Microeconomics, Market Structures, Macroeconomics, Trade & Development Economics.",
                colorHex = 0xFF8A6518
            ),
            SubjectEntity(
                name = "Accounting", level = "A Level", syllabusCode = "6001", department = "Commercials",
                teacherName = "Mrs Elizabeth", teacherTitle = "A Level Accounting Specialist",
                teacherPersonality = "Detail-oriented mentor covering IFRS principles, partnerships, and costing.",
                description = "Company Accounts, Cash Flows, Marginal & Absorption Costing, Budgeting & Investment.",
                colorHex = 0xFF9C721B
            ),
            SubjectEntity(
                name = "Geography", level = "A Level", syllabusCode = "6037", department = "Humanities",
                teacherName = "Mrs Charlotte", teacherTitle = "A Level Geography Specialist",
                teacherPersonality = "Case-study specialist integrating physical processes and GIS analysis.",
                description = "Hydrology, Fluvial Geomorphology, Atmosphere, Urban Systems & Regional Development.",
                colorHex = 0xFF3E6B5C
            ),
            SubjectEntity(
                name = "History", level = "A Level", syllabusCode = "6035", department = "Humanities",
                teacherName = "Mr Harrison", teacherTitle = "A Level History Lecturer",
                teacherPersonality = "Critical historian training balanced essays and historiographical arguments.",
                description = "Zimbabwean Heritage, African Nationalism, European History & Cold War Diplomacy.",
                colorHex = 0xFF6B3E26
            )
        )
        dao.insertSubjects(subjects)

        // Seed Reference Syllabuses & Core Topics
        subjects.forEach { subj ->
            val syllabusId = dao.insertSyllabus(
                SyllabusEntity(
                    subjectName = subj.name,
                    level = subj.level,
                    code = subj.syllabusCode,
                    versionPeriod = "Reference Guide • Verify current cycle at zimsec.co.zw",
                    sourceType = "OFFICIAL_REF",
                    officialUrl = "https://www5.zimsec.co.zw/",
                    aims = "Provide a structured framework for ${subj.level} ${subj.name} covering knowledge, analytical skills, practical application, and heritage-based competencies.",
                    objectives = "Enable learners to recall core facts, apply principles to novel scenarios, interpret data/diagrams accurately, and communicate structured arguments.",
                    competencies = "Critical thinking, problem solving, scientific/commercial literacy, research, and digital readiness.",
                    practicalRequirements = if (subj.department == "Sciences" || subj.department == "Tech")
                        "School-based continuous assessment (CALA / Practical investigations), apparatus handling, observation recording, and error evaluation."
                    else
                        "Structured essay/case-study assignments, source interpretation, fieldwork or financial presentation accuracy.",
                    assessmentObjectives = "AO1: Knowledge & Understanding • AO2: Application & Problem Solving • AO3: Analysis, Synthesis & Evaluation."
                )
            )

            val topicNames = buildTopicList(subj.name, subj.level)
            val topics = topicNames.mapIndexed { idx, (title, subtopics, def, ex, pract) ->
                SyllabusTopicEntity(
                    syllabusId = syllabusId,
                    title = title,
                    subtopics = subtopics,
                    isCompleted = false,
                    masteryPercent = 0,
                    lessonNotes = "Structured overview of $title for ${subj.level} ${subj.name} (${subj.syllabusCode}). Review definitions carefully, copy worked steps into your Digital Notebook, and practice with ${subj.teacherName}.",
                    definitions = def,
                    workedExample = ex,
                    practicalActivity = pract,
                    orderIndex = idx
                )
            }
            dao.insertTopics(topics)
        }

        // Welcome Institutional Announcement
        dao.insertAnnouncement(
            AnnouncementEntity(
                title = "Welcome to Study Pro Academy",
                message = "Your O Level & A Level digital school is ready. Complete your profile, generate your study timetable, and download official syllabus references verified from zimsec.co.zw.",
                targetScope = "ALL",
                senderName = "Academic Office"
            )
        )
    }

    private data class TopicSeed(
        val title: String,
        val subtopics: String,
        val definitions: String,
        val example: String,
        val practical: String
    )

    private fun buildTopicList(subjectName: String, level: String): List<TopicSeed> = when (subjectName) {
        "Mathematics" -> listOf(
            TopicSeed("Number & Operations", "Indices, Standard Form, Percentages, Ratio", "Standard form expresses numbers as A × 10ⁿ where 1 ≤ A < 10.", "Write 0.0045 in standard form → 4.5 × 10⁻³.", "Calculate currency & discount comparisons from local price lists."),
            TopicSeed("Algebra & Equations", "Linear, Quadratic, Simultaneous, Inequalities", "A quadratic equation has highest degree 2: ax² + bx + c = 0.", "Solve x² - 5x + 6 = 0 → (x-2)(x-3)=0 → x=2 or 3.", "Model area of a rectangular garden with algebra."),
            TopicSeed("Geometry & Trigonometry", "Angles, Circle Theorems, SOHCAHTOA, Sine/Cosine", "Tangent to a circle is perpendicular to the radius at point of contact.", "In right triangle, sin(30°) = opposite / hypotenuse = 0.5.", "Measure shadow length to estimate building height."),
            TopicSeed("Statistics & Probability", "Histograms, Cumulative Frequency, Combined Events", "Median is the 50th percentile value of an ordered dataset.", "P(A and B) for independent events = P(A) × P(B).", "Survey class heights and plot a cumulative frequency curve.")
        )
        "Pure Mathematics" -> listOf(
            TopicSeed("Functions & Algebra", "Polynomials, Partial Fractions, Logarithms", "The Factor Theorem states (x-a) divides f(x) iff f(a)=0.", "Expand (1+x)⁻² up to x³ for |x| < 1.", "Compare exponential growth models numerically."),
            TopicSeed("Differentiation", "Product, Quotient, Chain Rule, Stationary Points", "Derivative f'(x) gives instantaneous rate of change/gradient.", "d/dx [sin(3x)] = 3cos(3x).", "Optimize surface area of a cylindrical water tank."),
            TopicSeed("Integration", "Substitutions, Integration by Parts, Volumes", "Definite integral ∫ₐᵇ f(x)dx measures signed area under curve.", "∫ 2x·e^(x²) dx = e^(x²) + C.", "Estimate irregular cross-section areas numerically."),
            TopicSeed("Differential Equations", "First Order Separable Equations, Modelling", "Separable form dy/dx = g(x)h(y) integrates both sides separately.", "Population model dP/dt = kP → P = P₀e^(kt).", "Model cooling curve of hot liquid in lab.")
        )
        "Chemistry" -> listOf(
            TopicSeed("Atomic Structure & Bonding", "Isotopes, Electronic Config, Ionic & Covalent", "Isotopes are atoms of same element with different neutron numbers.", "Na (2,8,1) transfers 1e⁻ to Cl (2,8,7) forming Na⁺Cl⁻.", "Test conductivity of ionic vs covalent solutions."),
            TopicSeed("Stoichiometry & Mole Concept", "Molar Mass, Limiting Reagent, Titrations", "1 mole contains 6.02 × 10²³ particles.", "Moles = mass(g) / molar mass(g/mol).", "Acid-base titration using methyl orange indicator."),
            TopicSeed("Energetics & Rates", "Exothermic/Endothermic, Collision Theory, Catalysts", "Catalyst lowers activation energy without being consumed.", "ΔH = Σ(bonds broken) - Σ(bonds formed).", "Track CO₂ gas volume vs time with marble chips & HCl."),
            TopicSeed("Organic Chemistry", "Alkanes, Alkenes, Alcohols, Esters, Polymers", "Homologous series share general formula & functional group.", "C₂H₄ + H₂O → C₂H₅OH (steam, H₃PO₄ catalyst).", "Test unsaturation with bromine water.")
        )
        "Biology" -> listOf(
            TopicSeed("Cell Structure & Transport", "Organelles, Diffusion, Osmosis, Active Transport", "Osmosis is net movement of water across partially permeable membrane.", "Plant cells become turgid in dilute solution.", "Onion epidermis plasmolysis slide observation."),
            TopicSeed("Nutrition & Enzymes", "Photosynthesis, Digestive System, Lock & Key", "Enzyme is a biological catalyst made of protein.", "6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂ (light & chlorophyll).", "Investigate catalase activity at varied temperatures."),
            TopicSeed("Transport & Respiration", "Heart, Blood, Xylem/Phloem, Aerobic/Anaerobic", "Aerobic respiration releases energy using oxygen in mitochondria.", "C₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + ATP.", "Compare pulse rate before and after exercise."),
            TopicSeed("Genetics & Ecology", "Mitosis, Meiosis, Monohybrid Crosses, Ecosystems", "Alleles are alternative forms of the same gene.", "Tt × Tt yields 3 tall : 1 short phenotypic ratio.", "Quadrat sampling of school field plant diversity.")
        )
        "Physics" -> listOf(
            TopicSeed("Measurements & Kinematics", "SI Units, Scalars/Vectors, Velocity-Time Graphs", "Acceleration is rate of change of velocity (m/s²).", "Gradient of v-t graph = acceleration; area = distance.", "Use ticker-timer or stopwatch to measure g."),
            TopicSeed("Forces & Energy", "Newton's Laws, Moments, Work, Power, Efficiency", "Principle of Moments: Σ clockwise = Σ anticlockwise.", "Efficiency = (Useful output / Total input) × 100%.", "Balance a metre rule with known masses."),
            TopicSeed("Electricity & Circuits", "Ohm's Law, Series/Parallel, Electrical Power", "V = IR where V is potential difference in volts.", "In parallel: 1/R_total = 1/R₁ + 1/R₂.", "Plot I-V characteristic curve for a filament lamp."),
            TopicSeed("Waves & Optics", "Reflection, Refraction, Electromagnetic Spectrum", "Wave speed v = fλ.", "Snell's law: n = sin(i) / sin(r).", "Trace light rays through a rectangular glass block.")
        )
        else -> listOf(
            TopicSeed("Core Principles & Foundations", "Key Terms, Framework, Historical/Applied Context", "Accurate definitions establish clarity in every $level $subjectName answer.", "Always state the core concept first, then illustrate with a concise Zimbabwean example.", "Compile a glossary of 15 essential terms in your Digital Notebook."),
            TopicSeed("Analytical Methods & Application", "Data Analysis, Worked Problems, Interpretation", "Apply structured theory directly to unseen question contexts.", "Link cause → mechanism → consequence in structured responses.", "Complete one timed 25-minute structured practice question."),
            TopicSeed("Extended Synthesis & Case Studies", "Evaluation, Essays, Real-World Links", "Evaluation weighs strengths, limitations, and balanced conclusions.", "Structure paragraphs using Point → Evidence → Explanation → Link.", "Draft a summary mind-map connecting all key syllabus themes."),
            TopicSeed("Examination Readiness", "Command Words, Timing, Review of Mistakes", "Command words dictate depth: Define, Outline, Explain, Analyse, Evaluate.", "Allocate roughly 1.2 minutes per mark during timed revision.", "Take a weekly diagnostic check and review weak areas with your AI teacher.")
        )
    }
}
