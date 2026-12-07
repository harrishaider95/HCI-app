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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.HelpLinks
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors

private data class FormulaCard(
    val subject: String,
    val chapter: String,
    val title: String,
    val formula: String,
    val note: String
)

private val FORMULAS = listOf(
    // Physics
    FormulaCard("Physics", "Electrostatics", "Coulomb's law", "F = k q₁q₂ / r²", "k = 9 × 10⁹ N·m²/C². Force falls with the square of distance."),
    FormulaCard("Physics", "Electrostatics", "Electric field", "E = F / q = kq / r²", "Unit: N/C or V/m."),
    FormulaCard("Physics", "Electrostatics", "Electric potential", "V = W / q = kq / r", "Unit: volt (J/C)."),
    FormulaCard("Physics", "Electrostatics", "Capacitance", "C = Q / V", "Unit: farad (F)."),
    FormulaCard("Physics", "Electrostatics", "Parallel-plate capacitor", "C = ε₀A / d", "Halve the gap and the capacitance doubles."),
    FormulaCard("Physics", "Electrostatics", "Energy stored in a capacitor", "U = ½CV² = ½QV = Q² / 2C", "Do not forget the ½."),
    FormulaCard("Physics", "Electrostatics", "Capacitors in series / parallel", "Series: 1/C = 1/C₁ + 1/C₂\nParallel: C = C₁ + C₂", "Opposite to resistors."),
    FormulaCard("Physics", "Current Electricity", "Ohm's law", "V = IR", "Valid for ohmic conductors at constant temperature."),
    FormulaCard("Physics", "Current Electricity", "Resistance of a wire", "R = ρL / A", "Doubling the length doubles R."),
    FormulaCard("Physics", "Current Electricity", "Electrical power", "P = VI = I²R = V² / R", "Unit: watt."),
    FormulaCard("Physics", "Current Electricity", "Resistors in series / parallel", "Series: R = R₁ + R₂\nParallel: 1/R = 1/R₁ + 1/R₂", "Parallel total is always smaller than the smallest resistor."),
    FormulaCard("Physics", "Current Electricity", "Temperature effect", "R_t = R₀(1 + αΔT)", "α is the temperature coefficient of resistance."),
    FormulaCard("Physics", "Electromagnetism", "Force on a moving charge", "F = qvB sinθ", "Zero when the charge moves along the field."),
    FormulaCard("Physics", "Electromagnetism", "Force on a current-carrying wire", "F = BIL sinθ", "Direction by the right-hand rule."),
    FormulaCard("Physics", "Electromagnetism", "Field inside a solenoid", "B = μ₀nI", "n = turns per unit length."),
    FormulaCard("Physics", "Electromagnetism", "Field near a long straight wire", "B = μ₀I / (2πr)", "μ₀ = 4π × 10⁻⁷ T·m/A."),
    FormulaCard("Physics", "Electromagnetism", "Torque on a coil", "τ = NIAB sinθ", "Basis of the moving-coil galvanometer."),
    FormulaCard("Physics", "Electromagnetic Induction", "Faraday's law", "ε = −N ΔΦ / Δt", "The minus sign is Lenz's law."),
    FormulaCard("Physics", "Electromagnetic Induction", "Motional emf", "ε = BLv sinθ", "A rod of length L moving at speed v."),
    FormulaCard("Physics", "Electromagnetic Induction", "Self-induction", "ε = −L ΔI / Δt", "Unit of L: henry."),
    FormulaCard("Physics", "Electromagnetic Induction", "Energy in an inductor", "U = ½LI²", "Same form as ½CV²."),
    FormulaCard("Physics", "Electromagnetic Induction", "Transformer", "Vs / Vp = Ns / Np", "Step-up has more turns in the secondary."),
    FormulaCard("Physics", "Alternating Current", "RMS values", "V_rms = V₀ / √2\nI_rms = I₀ / √2", "RMS ≈ 0.707 × peak."),
    FormulaCard("Physics", "Alternating Current", "Reactance", "X_L = 2πfL\nX_C = 1 / (2πfC)", "Inductor: current lags by 90°. Capacitor: current leads by 90°."),
    FormulaCard("Physics", "Alternating Current", "Impedance (series RLC)", "Z = √(R² + (X_L − X_C)²)", "Use Pythagoras."),
    FormulaCard("Physics", "Alternating Current", "Resonance frequency", "f₀ = 1 / (2π√(LC))", "At resonance X_L = X_C."),
    FormulaCard("Physics", "Alternating Current", "AC power", "P = V_rms I_rms cosφ", "cosφ is the power factor."),
    FormulaCard("Physics", "Electronics", "Transistor currents", "I_E = I_B + I_C\nβ = I_C / I_B", "β is the current gain."),
    // Chemistry
    FormulaCard("Chemistry", "Basics of Moles", "Number of moles", "n = mass / molar mass", "Unit: mol."),
    FormulaCard("Chemistry", "Basics of Moles", "Avogadro's number", "1 mol = 6.022 × 10²³ particles", "Applies to atoms, molecules or ions."),
    FormulaCard("Chemistry", "Solutions", "Molarity", "M = moles of solute / volume of solution (L)", "Convert mL to L first."),
    FormulaCard("Chemistry", "Acids and Bases", "pH and pOH", "pH = −log[H⁺]\npOH = −log[OH⁻]", "pH + pOH = 14 at 25 °C."),
    FormulaCard("Chemistry", "Acids and Bases", "Ionic product of water", "K_w = [H⁺][OH⁻] = 10⁻¹⁴", "At 25 °C."),
    FormulaCard("Chemistry", "Gases", "Ideal gas equation", "PV = nRT", "R = 0.0821 L·atm/(mol·K). T in kelvin."),
    FormulaCard("Chemistry", "Aldehydes and Ketones", "General formula", "CₙH₂ₙO", "Aldehyde: –CHO. Ketone: >C=O between two carbons."),
    FormulaCard("Chemistry", "Aldehydes and Ketones", "Tests", "Tollens': silver mirror (aldehydes)\nFehling's: red Cu₂O (aldehydes)\nIodoform: CH₃CO– group", "Ketones give no silver mirror or Fehling's test."),
    FormulaCard("Chemistry", "Organic Chemistry Basics", "Hybridization", "Alkane sp³ (109.5°)\nAlkene sp² (120°)\nAlkyne sp (180°)", "Count σ bonds and lone pairs on the carbon."),
    FormulaCard("Chemistry", "Organic Chemistry Basics", "Carbocation stability", "3° > 2° > 1° > methyl", "More alkyl groups mean more stable."),
    FormulaCard("Chemistry", "Percent yield", "Percentage yield", "% yield = (actual / theoretical) × 100", "Actual is what you really obtain."),
    // Mathematics
    FormulaCard("Mathematics", "Differentiation", "Power rule", "d/dx (xⁿ) = n xⁿ⁻¹", "Bring the power down, then subtract 1."),
    FormulaCard("Mathematics", "Differentiation", "Product rule", "(uv)′ = u′v + uv′", "Differentiate one factor at a time."),
    FormulaCard("Mathematics", "Differentiation", "Quotient rule", "(u/v)′ = (u′v − uv′) / v²", "Order in the numerator matters."),
    FormulaCard("Mathematics", "Differentiation", "Chain rule", "dy/dx = (dy/du)(du/dx)", "Multiply by the inner derivative."),
    FormulaCard("Mathematics", "Differentiation", "Trigonometric derivatives", "d/dx sin x = cos x\nd/dx cos x = −sin x\nd/dx tan x = sec² x", "Co-functions get a minus sign."),
    FormulaCard("Mathematics", "Differentiation", "Exponential and log", "d/dx eˣ = eˣ\nd/dx aˣ = aˣ ln a\nd/dx ln x = 1/x", "x > 0 for ln x."),
    FormulaCard("Mathematics", "Integration", "Power rule", "∫ xⁿ dx = xⁿ⁺¹ / (n+1) + C  (n ≠ −1)", "Add 1 to the power, then divide."),
    FormulaCard("Mathematics", "Integration", "Basic integrals", "∫ 1/x dx = ln|x| + C\n∫ eˣ dx = eˣ + C\n∫ aˣ dx = aˣ / ln a + C", "Do not forget + C."),
    FormulaCard("Mathematics", "Integration", "Trigonometric integrals", "∫ sin x dx = −cos x + C\n∫ cos x dx = sin x + C\n∫ sec² x dx = tan x + C", "Check by differentiating."),
    FormulaCard("Mathematics", "Integration", "Integration by parts", "∫ u dv = uv − ∫ v du", "Pick u so that du is simpler."),
    FormulaCard("Mathematics", "Integration", "Definite integral", "∫ₐᵇ f(x) dx = F(b) − F(a)", "No + C needed.")
)

@Composable
fun FormulaCardsScreen(onBack: () -> Unit) {
    var subject by remember { mutableStateOf("Physics") }
    var chapter by remember { mutableStateOf("All") }
    var revealed by remember { mutableStateOf(setOf<String>()) }

    val chapters = listOf("All") + FORMULAS.filter { it.subject == subject }.map { it.chapter }.distinct()
    val shown = FORMULAS.filter { it.subject == subject && (chapter == "All" || it.chapter == chapter) }

    Column(modifier = Modifier.fillMaxSize().background(ExamReadyColors.Background)) {
        ExamReadyTopBar(title = "Formula Cards", subtitle = "Tap a card to reveal the formula. Works offline.", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Physics", "Chemistry", "Mathematics").forEach { s ->
                    FilterChip(selected = subject == s, onClick = { subject = s; chapter = "All" }, label = { Text(s) })
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chapters.forEach { c ->
                    FilterChip(selected = chapter == c, onClick = { chapter = c }, label = { Text(c) })
                }
            }
            Text("${shown.size} cards. Try to recall each formula before you tap.", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.OnSurfaceVariant)

            shown.forEach { card ->
                val key = card.subject + card.title + card.chapter
                val open = key in revealed
                ExamCard(
                    highlighted = open,
                    onClick = { revealed = if (open) revealed - key else revealed + key }
                ) {
                    SemanticTag(card.chapter)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(card.title, style = MaterialTheme.typography.titleMedium)
                    if (open) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(card.formula, style = MaterialTheme.typography.titleMedium, color = ExamReadyColors.Primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(card.note, style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.OnSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        HelpLinks(topic = card.title + " " + card.chapter, subject = card.subject)
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tap to reveal", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.OnSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
