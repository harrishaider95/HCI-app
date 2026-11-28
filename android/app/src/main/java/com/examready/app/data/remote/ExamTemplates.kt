package com.examready.app.data.remote

import com.examready.app.domain.model.ExtractedPaperQuestion
import com.examready.app.domain.model.MarkingPoint
import com.examready.app.domain.model.NotificationRecord
import com.examready.app.domain.model.PastPaperRecord
import com.examready.app.domain.model.PreparationLevel
import com.examready.app.domain.model.QuestionBankItem
import com.examready.app.domain.model.SubjectRecord
import com.examready.app.domain.model.TopicRecord
import com.examready.app.domain.model.TopicStatus

data class ExamCategoryTemplate(
    val id: String,
    val category: String,
    val name: String,
    val boards: List<String>,
    val classes: List<String>,
    val groups: List<String>,
    val totalMarks: Int,
    val durationMinutes: Int,
    val notes: String
)

object ExamTemplates {
    val CATEGORIES = listOf(
        ExamCategoryTemplate(
            id = "board_fsc",
            category = "Pakistani Board",
            name = "Pakistani Board Examinations (SSC / HSSC)",
            boards = listOf(
                "Punjab (BISE Lahore)",
                "Punjab (BISE Rawalpindi / Multan / Faisalabad)",
                "Federal Board (FBISE)",
                "KPK Boards (BISE Peshawar / Abbottabad)",
                "Sindh Boards (BSEK / BIEK Karachi)",
                "Balochistan Board (BBISE Quetta)"
            ),
            classes = listOf("Class 9", "Class 10", "Part 1 (Class 11)", "Part 2 (Class 12)"),
            groups = listOf("Pre-Engineering", "Pre-Medical", "ICS", "General Science"),
            totalMarks = 85,
            durationMinutes = 180,
            notes = "Standard HSSC Science layout: 17 MCQs, 12 Short (attempt 9), 5 Long (attempt 3)."
        ),
        ExamCategoryTemplate(
            id = "mdcat",
            category = "Medical Entry Test",
            name = "MDCAT (PMDC National Medical Entry Test)",
            boards = listOf("PMDC / UHS", "KMU", "SZABMU", "DUHS", "BUMHS"),
            classes = listOf("Entry Test"),
            groups = listOf("Pre-Medical"),
            totalMarks = 200,
            durationMinutes = 210,
            notes = "200 MCQs (Biology 68, Chemistry 54, Physics 54, English 18, Logical Reasoning 6)."
        ),
        ExamCategoryTemplate(
            id = "ecat",
            category = "Engineering & University Entry Test",
            name = "ECAT / NUST NET / FAST / LUMS / GIKI / PIEAS",
            boards = listOf("UET ECAT", "NUST NET", "FAST-NUCES Test", "LUMS LCAT / SSE", "GIKI Entry Test", "PIEAS Entry Test"),
            classes = listOf("Entry Test"),
            groups = listOf("Pre-Engineering", "ICS"),
            totalMarks = 400,
            durationMinutes = 100,
            notes = "ECAT style (+4 / -1) or NUST NET 200 MCQs."
        )
    )

    val GROUP_SUBJECTS: Map<String, List<Triple<String, String, Int>>> = mapOf(
        "Pre-Engineering" to listOf(
            Triple("Physics", "#2055A5", 85),
            Triple("Chemistry", "#0F766E", 85),
            Triple("Mathematics", "#B45309", 100)
        ),
        "Pre-Medical" to listOf(
            Triple("Biology", "#15803D", 85),
            Triple("Physics", "#2055A5", 85),
            Triple("Chemistry", "#0F766E", 85)
        ),
        "ICS" to listOf(
            Triple("Computer Science", "#2055A5", 75),
            Triple("Physics", "#0F766E", 85),
            Triple("Mathematics", "#B45309", 100)
        ),
        "General Science" to listOf(
            Triple("Mathematics", "#B45309", 100),
            Triple("Computer Science", "#2055A5", 75),
            Triple("Statistics", "#4338CA", 85)
        )
    )

    fun seedSubjects(ownerId: String, group: String): List<SubjectRecord> {
        val list = GROUP_SUBJECTS[group] ?: GROUP_SUBJECTS["Pre-Engineering"]!!
        return list.mapIndexed { idx, (name, color, marks) ->
            SubjectRecord(
                id = "sub_${name.lowercase().replace(" ", "_")}_$idx",
                ownerId = ownerId,
                name = name,
                colorHex = color,
                targetMarks = marks,
                preparationLevel = PreparationLevel.SOME_DONE.label
            )
        }
    }

    fun seedTopics(ownerId: String, subjects: List<SubjectRecord>): List<TopicRecord> {
        val byName = subjects.associateBy { it.name }
        val result = mutableListOf<TopicRecord>()

        fun add(
            sub: String,
            ch: Int,
            name: String,
            desc: String,
            diff: String,
            mins: Int,
            marks: Int,
            freq: Int,
            status: String,
            mastery: Int,
            quiz: Int?,
            keyPts: List<String>,
            weak: List<String> = emptyList()
        ) {
            val subject = byName[sub] ?: return
            result.add(
                TopicRecord(
                    id = "top_${sub.lowercase().take(3)}_ch${ch}_${result.size}",
                    ownerId = ownerId,
                    subjectId = subject.id,
                    subjectName = sub,
                    chapterNumber = ch,
                    name = name,
                    description = desc,
                    difficulty = diff,
                    estimatedMinutes = mins,
                    historicalMarks = marks,
                    frequencyCount = freq,
                    totalPapersAnalyzed = 6,
                    status = status,
                    masteryScore = mastery,
                    lastQuizScore = quiz,
                    keyPoints = keyPts,
                    weakConcepts = weak
                )
            )
        }

        add(
            "Physics", 12, "Current Electricity",
            "Ohm's law, resistivity, series/parallel combinations, Kirchhoff's rules, Wheatstone bridge, potentiometer.",
            "Hard", 45, 12, 5, TopicStatus.IN_PROGRESS.label, 52, 70,
            listOf(
                "Ohm's law: V = IR at constant physical temperature.",
                "Resistivity: R = ρL/A; metallic resistance rises with temperature.",
                "Parallel equivalent resistance is always smaller than the smallest resistor.",
                "Kirchhoff's rules: Junction rule (ΣI = 0, charge) and Loop rule (ΣE = ΣIR, energy)."
            ),
            listOf("Kirchhoff loop sign convention", "Wheatstone bridge balance derivation")
        )
        add(
            "Physics", 14, "Electromagnetic Induction",
            "Faraday's law, Lenz's law, motional emf, mutual & self-induction, AC generator and transformer.",
            "Hard", 50, 11, 6, TopicStatus.NOT_STARTED.label, 45, null,
            listOf(
                "Faraday's law: induced emf ε = -N ΔΦ/Δt.",
                "Lenz's law: induced current opposes the cause producing it.",
                "Motional emf: ε = vBL sinθ.",
                "Transformer voltage ratio Vp/Vs = Np/Ns."
            ),
            listOf("Lenz's law direction problems")
        )
        add(
            "Physics", 13, "Electromagnetism",
            "Magnetic force on charges/conductors, Ampere's law, solenoid, e/m ratio, CRO, galvanometer.",
            "Medium", 45, 10, 5, TopicStatus.NOT_STARTED.label, 60, null,
            listOf(
                "Magnetic force F = ILB sinθ; F = q(v × B).",
                "Ampere's law: ΣB·ΔL = μ₀I; solenoid B = μ₀nI.",
                "Galvanometer conversion into ammeter (shunt) & voltmeter (high series R)."
            )
        )
        add(
            "Physics", 15, "Alternating Current",
            "RMS values, AC through R/L/C, impedance, series/parallel RLC resonance.",
            "Hard", 45, 8, 4, TopicStatus.NOT_STARTED.label, 40, null,
            listOf(
                "Irms = I₀/√2; Vrms = V₀/√2.",
                "XL = ωL (I lags V by 90°); XC = 1/(ωC) (I leads V by 90°).",
                "Series RLC impedance Z = √(R² + (XL - XC)²); f₀ = 1/(2π√LC)."
            )
        )
        add(
            "Physics", 17, "Electronics",
            "PN junction diode, rectification, BJT transistor amplifier, op-amp, logic gates.",
            "Medium", 40, 8, 4, TopicStatus.NOT_STARTED.label, 55, null,
            listOf(
                "Half-wave vs bridge full-wave rectifier.",
                "Transistor gain β = IC/IB; inverting & non-inverting op-amp gain."
            )
        )
        add(
            "Physics", 11, "Electrostatics",
            "Coulomb's law, Gauss's law, electric potential, Millikan's experiment, capacitors.",
            "Medium", 40, 10, 5, TopicStatus.STUDIED.label, 80, 80,
            listOf(
                "Gauss's law: Φe = Q/ε₀.",
                "Electric field intensity E = -ΔV/Δr.",
                "Energy stored in capacitor: U = 1/2 CV²."
            )
        )
        add(
            "Chemistry", 12, "Aldehydes and Ketones",
            "Nucleophilic addition, Aldol condensation, Cannizzaro reaction, identification tests.",
            "Hard", 45, 10, 5, TopicStatus.NOT_STARTED.label, 42, null,
            listOf(
                "Aldol condensation requires α-hydrogen; Cannizzaro occurs without α-hydrogen.",
                "Tollens & Fehling tests distinguish aldehydes from ketones."
            )
        )
        add(
            "Chemistry", 7, "Fundamental Principles of Organic Chemistry",
            "Cracking, reforming, hybridization (sp3, sp2, sp), isomerism, functional groups.",
            "Medium", 40, 9, 6, TopicStatus.STUDIED.label, 75, 75,
            listOf("sp3 tetrahedral (109.5°), sp2 trigonal planar (120°), sp linear (180°).")
        )
        add(
            "Mathematics", 3, "Integration",
            "Indefinite integrals, integration by parts, partial fractions, definite integrals.",
            "Hard", 60, 14, 6, TopicStatus.NOT_STARTED.label, 40, null,
            listOf("Integration by parts: ∫u dv = uv - ∫v du (ILATE rule)."),
            listOf("Integration by parts", "Definite integral limits")
        )
        add(
            "Mathematics", 2, "Differentiation",
            "Chain rule, implicit differentiation, derivatives of trig/exp functions, maxima/minima.",
            "Hard", 55, 12, 6, TopicStatus.STUDIED.label, 68, 65,
            listOf("Second derivative test for relative maxima and minima.")
        )
        add(
            "Biology", 15, "Homeostasis",
            "Osmoregulation, thermoregulation, excretion in humans, nephron structure.",
            "Medium", 45, 11, 6, TopicStatus.NOT_STARTED.label, 50, null,
            listOf("Counter-current multiplier in Loop of Henle; ADH & aldosterone roles.")
        )
        add(
            "Computer Science", 1, "Data Basics & Normalization",
            "File processing vs DBMS, keys, ERD diagrams, 1NF, 2NF, 3NF normalization.",
            "Medium", 40, 12, 6, TopicStatus.NOT_STARTED.label, 55, null,
            listOf("1NF removes repeating groups; 2NF partial dependency; 3NF transitive dependency.")
        )

        return result
    }

    val SAMPLE_QUESTION_BANK = listOf(
        QuestionBankItem(
            id = "q_phy_ce_1",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Resistivity",
            type = "MCQ",
            questionText = "The SI unit of resistivity (specific resistance) is:",
            options = listOf("Ω·m", "Ω/m", "m/Ω", "Ω·m²"),
            correctIndex = 0,
            explanation = "From R = ρL/A, ρ = RA/L = (Ω × m²) / m = Ω·m.",
            commonMistake = "Confusing conductivity (Ω⁻¹m⁻¹) with resistivity (Ω·m).",
            hint = "Rearrange R = ρL/A to isolate ρ.",
            modelAnswer = "Ω·m",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2023",
            yearsAsked = listOf(2019, 2020, 2021, 2022, 2023),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_2",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Series and parallel",
            type = "MCQ",
            questionText = "6 Ω, 3 Ω and 2 Ω resistors are joined in parallel. What is their equivalent resistance?",
            options = listOf("11 Ω", "1 Ω", "2 Ω", "6 Ω"),
            correctIndex = 1,
            explanation = "1/Req = 1/6 + 1/3 + 1/2 = (1 + 2 + 3)/6 = 6/6 = 1, so Req = 1 Ω.",
            commonMistake = "Picking the smallest resistor (2 Ω). Equivalent parallel resistance is always smaller than the smallest resistor.",
            hint = "Sum reciprocals first, then invert the fraction.",
            modelAnswer = "1 Ω",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2022",
            yearsAsked = listOf(2020, 2022, 2024),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_3",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Kirchhoff's rules",
            type = "MCQ",
            questionText = "Kirchhoff's first rule (junction rule) is based on the conservation of:",
            options = listOf("Energy", "Charge", "Momentum", "Mass"),
            correctIndex = 1,
            explanation = "Because electric charge cannot accumulate or vanish at a circuit node, ΣI_in = ΣI_out.",
            commonMistake = "Mixing up first rule (charge) with second/loop rule (energy).",
            hint = "First rule deals with current I = ΔQ/Δt.",
            modelAnswer = "Charge",
            marks = 1,
            sourceType = "AI-drafted",
            yearsAsked = listOf(2019, 2021, 2023),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_4",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Ohm's law",
            type = "MCQ",
            questionText = "Which of the following is a non-ohmic device?",
            options = listOf("Copper wire at constant temperature", "Silver strip", "Semiconductor diode", "Manganin coil"),
            correctIndex = 2,
            explanation = "A semiconductor diode has a non-linear I-V curve and does not obey Ohm's law.",
            commonMistake = "Assuming all conductors are non-ohmic at room temperature.",
            hint = "Look for a device with a non-linear I-V graph.",
            modelAnswer = "Semiconductor diode",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2024",
            yearsAsked = listOf(2021, 2024),
            likelihood = "Medium"
        ),
        QuestionBankItem(
            id = "q_phy_ce_short_1",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Resistivity",
            type = "Short",
            questionText = "Why does the resistance of a metal increase with rise in temperature?",
            modelAnswer = "Higher temperature increases the thermal vibration amplitude of lattice atoms, leading to more frequent collisions with free electrons, reducing drift velocity and increasing resistance.",
            markingScheme = listOf(
                MarkingPoint("Atoms vibrate with greater amplitude at higher temperature", 1),
                MarkingPoint("More frequent collisions with free electrons increase resistance", 1)
            ),
            marks = 2,
            sourceType = "Past paper",
            boardYear = "Lahore 2022",
            yearsAsked = listOf(2020, 2022),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_short_2",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Resistivity",
            type = "Short",
            questionText = "Define resistivity and write its SI unit.",
            modelAnswer = "Resistivity (ρ) is the resistance of a unit length of a conductor having unit cross-sectional area (ρ = RA/L). Its SI unit is ohm-metre (Ω·m).",
            markingScheme = listOf(
                MarkingPoint("Accurate definition and formula ρ = RA/L", 1),
                MarkingPoint("Correct SI unit: Ω·m", 1)
            ),
            marks = 2,
            sourceType = "Past paper",
            boardYear = "Lahore 2020",
            yearsAsked = listOf(2020, 2023),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_long_1",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Kirchhoff's rules",
            type = "Long",
            questionText = "State and explain Kirchhoff's rules. Use a labelled circuit diagram for each.",
            modelAnswer = "1. Junction Rule (ΣI = 0): Algebraic sum of currents meeting at a junction is zero, based on conservation of charge. 2. Loop Rule (ΣE = ΣIR): Algebraic sum of potential changes around a closed loop is zero, based on conservation of energy.",
            markingScheme = listOf(
                MarkingPoint("States junction rule (ΣI = 0)", 1),
                MarkingPoint("Reason: conservation of charge", 1),
                MarkingPoint("States loop rule (ΣE = ΣIR)", 1),
                MarkingPoint("Reason: conservation of energy", 1),
                MarkingPoint("Labelled diagrams for junction and closed loop", 1)
            ),
            marks = 5,
            sourceType = "Past paper",
            boardYear = "Lahore 2023",
            yearsAsked = listOf(2019, 2021, 2023),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_ce_long_2",
            subjectName = "Physics",
            chapterName = "Current Electricity",
            subtopic = "Wheatstone bridge",
            type = "Long",
            questionText = "Describe the Wheatstone bridge and derive its balance condition.",
            modelAnswer = "A Wheatstone bridge has four resistors P, Q, R, and X in a diamond with galvanometer G across the central branch. Using Kirchhoff's loop rule when Ig = 0 gives I1P = I2R and I1Q = I2X, yielding P/Q = R/X.",
            markingScheme = listOf(
                MarkingPoint("Labelled bridge circuit diagram", 1),
                MarkingPoint("Loop equations with Ig = 0", 2),
                MarkingPoint("Derivation yielding P/Q = R/X", 2)
            ),
            marks = 5,
            sourceType = "Past paper",
            boardYear = "Lahore 2021",
            yearsAsked = listOf(2021, 2024),
            likelihood = "Medium"
        ),
        QuestionBankItem(
            id = "q_phy_emi_1",
            subjectName = "Physics",
            chapterName = "Electromagnetic Induction",
            subtopic = "Lenz's law",
            type = "MCQ",
            questionText = "The direction of induced current always opposes the change that produces it. This statement is:",
            options = listOf("Faraday's law", "Lenz's law", "Ampere's law", "Gauss's law"),
            correctIndex = 1,
            explanation = "Lenz's law gives the direction of induced emf in accordance with conservation of energy.",
            modelAnswer = "Lenz's law",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2024",
            yearsAsked = listOf(2020, 2022, 2024),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_phy_emi_short_1",
            subjectName = "Physics",
            chapterName = "Electromagnetic Induction",
            subtopic = "Faraday's law",
            type = "Short",
            questionText = "State Faraday's law of electromagnetic induction.",
            modelAnswer = "The average emf induced in a coil of N turns is directly proportional to the negative rate of change of magnetic flux: ε = -N ΔΦ/Δt.",
            markingScheme = listOf(
                MarkingPoint("Statement of proportionality to rate of change of flux", 1),
                MarkingPoint("Formula ε = -N ΔΦ/Δt", 1)
            ),
            marks = 2,
            sourceType = "Past paper",
            boardYear = "Lahore 2023",
            yearsAsked = listOf(2019, 2020, 2021, 2022, 2023, 2024),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_chem_ak_1",
            subjectName = "Chemistry",
            chapterName = "Aldehydes and Ketones",
            subtopic = "Cannizzaro reaction",
            type = "MCQ",
            questionText = "Which compound undergoes the Cannizzaro reaction when treated with concentrated NaOH?",
            options = listOf("Acetaldehyde", "Acetone", "Formaldehyde", "Butanone"),
            correctIndex = 2,
            explanation = "Formaldehyde (HCHO) has no α-hydrogen atom, so it undergoes self-oxidation-reduction.",
            modelAnswer = "Formaldehyde",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2023",
            yearsAsked = listOf(2020, 2023),
            likelihood = "High"
        ),
        QuestionBankItem(
            id = "q_math_int_1",
            subjectName = "Mathematics",
            chapterName = "Integration",
            subtopic = "Standard integrals",
            type = "MCQ",
            questionText = "What is the integral ∫ (1 / x) dx for x > 0?",
            options = listOf("x² / 2 + C", "ln|x| + C", "-1 / x² + C", "e^x + C"),
            correctIndex = 1,
            explanation = "The antiderivative of 1/x is the natural logarithm ln|x| + C.",
            modelAnswer = "ln|x| + C",
            marks = 1,
            sourceType = "Past paper",
            boardYear = "Lahore 2024",
            yearsAsked = listOf(2019, 2021, 2024),
            likelihood = "High"
        )
    )

    fun seedPastPapers(ownerId: String): List<PastPaperRecord> = listOf(
        PastPaperRecord(
            id = "paper_lahore_phy_2024",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2024,
            title = "Physics 2024 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "Attempted 62%",
            topicCounts = mapOf("Current Electricity" to 10, "Electromagnetic Induction" to 11, "Electromagnetism" to 9),
            extractedQuestions = listOf(
                ExtractedPaperQuestion("MCQ", "The direction of induced current always opposes the change producing it. This is:", "Electromagnetic Induction", 1, listOf("Faraday's law", "Lenz's law", "Ampere's law", "Gauss's law"), "Lenz's law"),
                ExtractedPaperQuestion("Short", "Why does the resistance of a metallic conductor rise with temperature?", "Current Electricity", 2, emptyList(), "Increased thermal vibrations cause more frequent electron collisions.")
            )
        ),
        PastPaperRecord(
            id = "paper_lahore_phy_2023",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2023,
            title = "Physics 2023 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "Attempted 58%",
            topicCounts = mapOf("Current Electricity" to 12, "Electromagnetic Induction" to 11, "Electromagnetism" to 8),
            extractedQuestions = listOf(
                ExtractedPaperQuestion("MCQ", "The SI unit of resistivity is:", "Current Electricity", 1, listOf("Ω·m", "Ω/m", "m/Ω", "Ω·m²"), "Ω·m"),
                ExtractedPaperQuestion("Long", "State and explain Kirchhoff's rules. Use a diagram for each.", "Current Electricity", 5, emptyList(), "Junction rule (ΣI = 0); Loop rule (ΣE = ΣIR).")
            )
        ),
        PastPaperRecord(
            id = "paper_lahore_phy_2022",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2022,
            title = "Physics 2022 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "Not attempted",
            topicCounts = mapOf("Current Electricity" to 7, "Electromagnetic Induction" to 10)
        ),
        PastPaperRecord(
            id = "paper_lahore_phy_2021",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2021,
            title = "Physics 2021 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "Not attempted",
            topicCounts = mapOf("Current Electricity" to 12, "Electromagnetic Induction" to 9)
        ),
        PastPaperRecord(
            id = "paper_lahore_phy_2020",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2020,
            title = "Physics 2020 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "In progress",
            topicCounts = mapOf("Electromagnetic Induction" to 11, "Electronics" to 8)
        ),
        PastPaperRecord(
            id = "paper_lahore_phy_2019",
            ownerId = ownerId,
            board = "Punjab (BISE Lahore)",
            subjectName = "Physics",
            year = 2019,
            title = "Physics 2019 (Annual)",
            totalMarks = 50,
            questionsCount = 34,
            status = "Not attempted",
            topicCounts = mapOf("Current Electricity" to 10, "Electromagnetic Induction" to 9)
        )
    )

    fun seedNotifications(ownerId: String): List<NotificationRecord> = listOf(
        NotificationRecord(
            id = "notif_1",
            ownerId = ownerId,
            category = "lesson",
            title = "Time for Physics: Current Electricity",
            body = "45 min scheduled session · High priority (12 marks in past papers).",
            actionRoute = "chapter_detail/top_phy_ch12_0",
            read = false,
            createdAtLabel = "Today · 6:00 PM"
        ),
        NotificationRecord(
            id = "notif_2",
            ownerId = ownerId,
            category = "test",
            title = "Physics mock test reminder",
            body = "You scheduled a timed Physics 2020 paper resume. Pick up right where you left off.",
            actionRoute = "practice_resume",
            read = false,
            createdAtLabel = "Today · 4:15 PM"
        ),
        NotificationRecord(
            id = "notif_3",
            ownerId = ownerId,
            category = "revision",
            title = "SM-2 revision due: Electrostatics",
            body = "Quick 10-question quiz recommended to keep your 80% mastery locked in.",
            actionRoute = "chapter_quiz/top_phy_ch11_5",
            read = false,
            createdAtLabel = "Earlier · Yesterday"
        )
    )
}
