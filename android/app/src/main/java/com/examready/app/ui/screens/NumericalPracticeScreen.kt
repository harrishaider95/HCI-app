package com.examready.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.HelpLinks
import com.examready.app.ui.components.McqOptionCard
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/** One auto-generated practice numerical. Everything is made on the phone: no AI, no internet, no limit. */
data class GeneratedNumerical(
    val subject: String,
    val topic: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val solution: String
)

object NumericalGenerator {

    private fun fmt(v: Double): String {
        val r = round(v * 100.0) / 100.0
        return if (abs(r - round(r)) < 1e-9) round(r).toLong().toString()
        else "%.2f".format(r).trimEnd('0').trimEnd('.')
    }

    /** Builds 4 distinct options: the right answer plus the first 3 usable wrong ones. */
    private fun build(
        subject: String, topic: String, question: String, unit: String,
        correct: Double, wrong: List<Double>, solution: String
    ): GeneratedNumerical {
        val seen = mutableListOf(fmt(correct))
        val pool = wrong + listOf(correct * 2, correct / 2, correct * 4, correct + 1, correct * 10, correct + 5)
        for (w in pool) {
            val s = fmt(w)
            if (s !in seen && w > 0.0 && seen.size < 4) seen.add(s)
        }
        var extra = 3.0
        while (seen.size < 4) {
            val s = fmt(correct + extra)
            if (s !in seen) seen.add(s)
            extra += 2.0
        }
        val answerText = seen[0]
        val shuffled = seen.shuffled()
        val suffix = if (unit.isBlank()) "" else " $unit"
        return GeneratedNumerical(
            subject, topic, question,
            shuffled.map { it + suffix },
            shuffled.indexOf(answerText),
            solution
        )
    }

    private fun <T> pick(vararg items: T): T = items[Random.nextInt(items.size)]

    // ----------------------------------------------------------- Physics
    private fun ohm(): GeneratedNumerical {
        val i = pick(0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0)
        val r = pick(2.0, 4.0, 5.0, 10.0, 12.0)
        val v = i * r
        return build("Physics", "Current Electricity",
            "A conductor of resistance ${fmt(r)} Ω has a potential difference of ${fmt(v)} V across it. Find the current.",
            "A", i, listOf(v * r, r / v, v + r),
            "Ohm's law: V = IR\nI = V / R = ${fmt(v)} / ${fmt(r)} = ${fmt(i)} A")
    }

    private fun series(): GeneratedNumerical {
        val a = pick(2.0, 3.0, 4.0, 5.0, 6.0)
        val b = pick(4.0, 6.0, 8.0, 10.0)
        val c = pick(1.0, 2.0, 5.0, 12.0)
        val total = a + b + c
        val parallel = 1.0 / (1.0 / a + 1.0 / b + 1.0 / c)
        return build("Physics", "Current Electricity",
            "Three resistors of ${fmt(a)} Ω, ${fmt(b)} Ω and ${fmt(c)} Ω are connected in series. Find the equivalent resistance.",
            "Ω", total, listOf(parallel, total - c, a * b * c),
            "In series, resistances add.\nR = ${fmt(a)} + ${fmt(b)} + ${fmt(c)} = ${fmt(total)} Ω")
    }

    private fun power(): GeneratedNumerical {
        val v = pick(110.0, 220.0, 230.0)
        val i = pick(1.0, 2.0, 3.0, 4.0, 5.0)
        return build("Physics", "Current Electricity",
            "A heater draws ${fmt(i)} A from a ${fmt(v)} V supply. Find the power it uses.",
            "W", v * i, listOf(v / i, v + i, v * i * i),
            "P = VI = ${fmt(v)} × ${fmt(i)} = ${fmt(v * i)} W")
    }

    private fun capacitor(): GeneratedNumerical {
        val c = pick(2.0, 4.0, 10.0, 20.0)
        val v = pick(10.0, 20.0, 50.0, 100.0)
        val mj = c * v * v / 2000.0
        return build("Physics", "Electrostatics",
            "A ${fmt(c)} μF capacitor is charged to ${fmt(v)} V. Find the energy stored in it.",
            "mJ", mj, listOf(mj * 2, c * v / 2000.0, mj / 1000.0),
            "U = ½ C V²\nU = ½ × ${fmt(c)}×10⁻⁶ × ${fmt(v)}² = ${fmt(mj)} mJ")
    }

    private fun coulomb(): GeneratedNumerical {
        val f = pick(144.0, 288.0, 720.0)
        val k = pick(2.0, 3.0, 4.0)
        val newF = f / (k * k)
        return build("Physics", "Electrostatics",
            "The force between two point charges is ${fmt(f)} N. If the distance between them is made ${fmt(k)} times larger, find the new force.",
            "N", newF, listOf(f / k, f * k * k, f * k),
            "F ∝ 1/r². The distance becomes ${fmt(k)}× so the force becomes 1/${fmt(k * k)}.\nF' = ${fmt(f)} / ${fmt(k * k)} = ${fmt(newF)} N")
    }

    private fun rms(): GeneratedNumerical {
        val v0 = pick(10.0, 20.0, 50.0, 100.0, 200.0)
        val vr = v0 / sqrt(2.0)
        return build("Physics", "Alternating Current",
            "The peak value of an alternating voltage is ${fmt(v0)} V. Find its RMS value.",
            "V", vr, listOf(v0 * sqrt(2.0), v0 / 2.0, v0),
            "V_rms = V₀ / √2 = ${fmt(v0)} / 1.414 = ${fmt(vr)} V")
    }

    private fun transformer(): GeneratedNumerical {
        val np = pick(100.0, 200.0, 500.0)
        val ratio = pick(0.5, 2.0, 4.0, 10.0)
        val ns = np * ratio
        val vp = pick(110.0, 220.0)
        val vs = vp * ns / np
        return build("Physics", "Electromagnetic Induction",
            "A transformer has ${fmt(np)} turns in the primary and ${fmt(ns)} turns in the secondary. The primary voltage is ${fmt(vp)} V. Find the secondary voltage.",
            "V", vs, listOf(vp * np / ns, vp + ns / np, vp * ns),
            "Vs / Vp = Ns / Np\nVs = ${fmt(vp)} × ${fmt(ns)} / ${fmt(np)} = ${fmt(vs)} V")
    }

    private fun wireForce(): GeneratedNumerical {
        val b = pick(0.2, 0.5, 1.0)
        val i = pick(2.0, 4.0, 5.0)
        val l = pick(0.1, 0.2, 0.5, 1.0)
        val f = b * i * l
        return build("Physics", "Electromagnetism",
            "A wire of length ${fmt(l)} m carries ${fmt(i)} A perpendicular to a magnetic field of ${fmt(b)} T. Find the force on the wire.",
            "N", f, listOf(b * i / l, b * l / i, i * l),
            "F = B I L sinθ, with θ = 90°\nF = ${fmt(b)} × ${fmt(i)} × ${fmt(l)} = ${fmt(f)} N")
    }

    // ----------------------------------------------------------- Mathematics
    private fun derivativeAt(): GeneratedNumerical {
        val a = Random.nextInt(1, 6).toDouble()
        val n = Random.nextInt(2, 5)
        val k = Random.nextInt(1, 4).toDouble()
        val d = a * n * k.pow(n - 1)
        return build("Mathematics", "Differentiation",
            "If y = ${fmt(a)}x^$n, find dy/dx at x = ${fmt(k)}.",
            "", d, listOf(a * k.pow(n), a * n * k.pow(n), a * (n - 1) * k.pow(n - 1)),
            "dy/dx = ${fmt(a)} × $n × x^${n - 1} = ${fmt(a * n)}x^${n - 1}\nAt x = ${fmt(k)}: ${fmt(d)}")
    }

    private fun tangentSlope(): GeneratedNumerical {
        val a = Random.nextInt(1, 5).toDouble()
        val b = Random.nextInt(1, 8).toDouble()
        val k = Random.nextInt(1, 5).toDouble()
        val s = 2 * a * k + b
        return build("Mathematics", "Differentiation",
            "Find the slope of the curve y = ${fmt(a)}x² + ${fmt(b)}x at x = ${fmt(k)}.",
            "", s, listOf(a * k * k + b * k, 2 * a * k, a * k + b),
            "dy/dx = 2(${fmt(a)})x + ${fmt(b)}\nAt x = ${fmt(k)}: ${fmt(2 * a)}(${fmt(k)}) + ${fmt(b)} = ${fmt(s)}")
    }

    private fun definiteIntegral(): GeneratedNumerical {
        val n = Random.nextInt(1, 4)
        val a = ((n + 1) * Random.nextInt(1, 4)).toDouble()
        val b = Random.nextInt(1, 4).toDouble()
        val v = a / (n + 1) * b.pow(n + 1)
        return build("Mathematics", "Integration",
            "Evaluate the definite integral of ${fmt(a)}x^$n dx from x = 0 to x = ${fmt(b)}.",
            "", v, listOf(a * b.pow(n), a * b.pow(n + 1), a / (n + 1) * b.pow(n)),
            "∫ ${fmt(a)}x^$n dx = ${fmt(a)}x^${n + 1} / ${n + 1}\nAt x = ${fmt(b)}: ${fmt(v)}   (at x = 0 it is 0)")
    }

    // ----------------------------------------------------------- Chemistry
    private fun moles(): GeneratedNumerical {
        val (name, mm) = pick("NaOH" to 40.0, "H₂SO₄" to 98.0, "CaCO₃" to 100.0, "NaCl" to 58.5, "HCl" to 36.5)
        val n = pick(0.25, 0.5, 1.0, 2.0, 5.0)
        val mass = mm * n
        return build("Chemistry", "Basics of Moles",
            "How many moles are present in ${fmt(mass)} g of $name? (Molar mass = ${fmt(mm)} g/mol)",
            "mol", n, listOf(mm / mass, mass - mm, mass * mm),
            "n = mass / molar mass = ${fmt(mass)} / ${fmt(mm)} = ${fmt(n)} mol")
    }

    private fun molarity(): GeneratedNumerical {
        val mass = pick(4.0, 8.0, 20.0)
        val vol = pick(250.0, 500.0, 1000.0)
        val n = mass / 40.0
        val m = n * 1000.0 / vol
        return build("Chemistry", "Solutions",
            "${fmt(mass)} g of NaOH (molar mass 40 g/mol) is dissolved to make ${fmt(vol)} mL of solution. Find the molarity.",
            "M", m, listOf(n / vol, n * vol / 1000.0, mass / vol),
            "Moles = ${fmt(mass)} / 40 = ${fmt(n)} mol\nMolarity = moles / volume(L) = ${fmt(n)} / ${fmt(vol / 1000.0)} = ${fmt(m)} M")
    }

    private fun ph(): GeneratedNumerical {
        val k = Random.nextInt(1, 5)
        val base = Random.nextBoolean()
        val answer = if (base) 14.0 - k else k.toDouble()
        val sup = listOf("", "¹", "²", "³", "⁴")[k]
        val conc = "10⁻$sup"
        val q = if (base) "Find the pH of a $conc M NaOH solution (strong base, 25 °C)."
        else "Find the pH of a $conc M HCl solution (strong acid)."
        val sol = if (base) "[OH⁻] = $conc, so pOH = $k\npH = 14 − $k = ${14 - k}"
        else "[H⁺] = $conc, so pH = −log($conc) = $k"
        return build("Chemistry", "Acids and Bases", q, "",
            answer, listOf(answer + 1, 14.0 - answer, answer - 1, answer + 2), sol)
    }

    fun next(subject: String): GeneratedNumerical {
        val physics: List<() -> GeneratedNumerical> = listOf(
            { ohm() }, { series() }, { power() }, { capacitor() },
            { coulomb() }, { rms() }, { transformer() }, { wireForce() }
        )
        val maths: List<() -> GeneratedNumerical> = listOf(
            { derivativeAt() }, { tangentSlope() }, { definiteIntegral() }
        )
        val chem: List<() -> GeneratedNumerical> = listOf(
            { moles() }, { molarity() }, { ph() }
        )
        val pool = when (subject) {
            "Physics" -> physics
            "Mathematics" -> maths
            "Chemistry" -> chem
            else -> physics + maths + chem
        }
        return pool[Random.nextInt(pool.size)]()
    }
}

@Composable
fun NumericalPracticeScreen(onBack: () -> Unit) {
    var subject by remember { mutableStateOf("Mixed") }
    var item by remember { mutableStateOf(NumericalGenerator.next("Mixed")) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var correct by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }

    fun newQuestion(sub: String) {
        subject = sub
        item = NumericalGenerator.next(sub)
        picked = null
    }

    Column(modifier = Modifier.fillMaxSize().background(ExamReadyColors.Background)) {
        ExamReadyTopBar(title = "Numerical Practice", subtitle = "New numbers every time. Works offline.", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Mixed", "Physics", "Chemistry", "Mathematics").forEach { s ->
                    FilterChip(selected = subject == s, onClick = { newQuestion(s) }, label = { Text(s) })
                }
            }

            Text("Score: $correct / $total", style = MaterialTheme.typography.titleSmall, color = ExamReadyColors.Primary)

            ExamCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SemanticTag(item.subject)
                    SemanticTag(item.topic)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(item.question, style = MaterialTheme.typography.titleMedium)
            }

            item.options.forEachIndexed { idx, text ->
                McqOptionCard(
                    letter = ('A' + idx).toString(),
                    text = text,
                    selected = picked == idx,
                    isChecked = picked != null,
                    isCorrectOption = idx == item.correctIndex,
                    onClick = {
                        if (picked == null) {
                            picked = idx
                            total += 1
                            if (idx == item.correctIndex) correct += 1
                        }
                    }
                )
            }

            if (picked != null) {
                ExamCard(highlighted = true) {
                    Text(
                        if (picked == item.correctIndex) "Correct!" else "Not quite. Here is the working:",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.solution, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    HelpLinks(topic = item.topic, subject = item.subject)
                }
            }

            Button(onClick = { newQuestion(subject) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (picked == null) "Skip / new question" else "Next question")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
