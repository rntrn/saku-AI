package com.ald.sakuai.domain

/**
 * Small models write math as LaTeX ($3 \times 10^{15}$), which a chat bubble would show raw.
 * This rewrites the math parts as readable text (3 × 10¹⁵); everything outside math is untouched.
 */
fun plainMath(text: String): String {
    var result = DISPLAY_DOLLARS.replace(text) { latexToPlain(it.groupValues[1]) }
    result = DISPLAY_BRACKETS.replace(result) { latexToPlain(it.groupValues[1]) }
    result = INLINE_PARENS.replace(result) { latexToPlain(it.groupValues[1]) }
    // Pandoc's rule: no space just inside the $ pair and no digit right after it, so "$5 and $10" stays money.
    return INLINE_DOLLARS.replace(result) { latexToPlain(it.groupValues[1]) }
}

private val DISPLAY_DOLLARS = Regex("""\$\$(.+?)\$\$""", RegexOption.DOT_MATCHES_ALL)
private val DISPLAY_BRACKETS = Regex("""\\\[(.+?)\\]""", RegexOption.DOT_MATCHES_ALL)
private val INLINE_PARENS = Regex("""\\\((.+?)\\\)""", RegexOption.DOT_MATCHES_ALL)
private val INLINE_DOLLARS = Regex("""(?<![\\$])\$(?=\S)([^$\n]+?)(?<=\S)\$(?![\d$])""")

/** Converts one math expression, without its delimiters, to plain text. */
fun latexToPlain(math: String): String = Latex(math).convert().replace(Regex(" {2,}"), " ").trim()

private class Latex(private val s: String) {
    private var i = 0

    fun convert(): String {
        val out = StringBuilder()
        while (i < s.length) {
            val c = s[i]
            when (c) {
                '\\' -> out.append(command())
                '^' -> { i++; out.append(script(next(), SUPERSCRIPT, "^")) }
                '_' -> { i++; out.append(script(next(), SUBSCRIPT, "_")) }
                '{', '}' -> i++
                '~' -> { out.append(' '); i++ }
                else -> { out.append(c); i++ }
            }
        }
        return out.toString()
    }

    private fun command(): String {
        i++ // the backslash
        val start = i
        while (i < s.length && s[i].isLetter()) i++
        val name = s.substring(start, i)
        if (name.isEmpty()) {
            if (i >= s.length) return ""
            val symbol = s[i++]
            return when (symbol) {
                ',', ';', ':', ' ' -> " "
                '!' -> ""
                '\\' -> "\n"
                else -> symbol.toString() // \{ \} \$ \% \& \_ \#
            }
        }
        return when (name) {
            "frac", "dfrac", "tfrac" -> {
                val top = Latex(next()).convert()
                val bottom = Latex(next()).convert()
                "${group(top)}/${group(bottom)}"
            }
            "sqrt" -> {
                skipSpaces()
                val root = if (i < s.length && s[i] == '[') {
                    val end = s.indexOf(']', i).takeIf { it > 0 } ?: s.length
                    Latex(s.substring(i + 1, end)).convert().also { i = minOf(end + 1, s.length) }
                } else ""
                val radical = when (root) {
                    "", "2" -> "√"
                    "3" -> "∛"
                    "4" -> "∜"
                    else -> "$root√"
                }
                radical + group(Latex(next()).convert())
            }
            in TEXT_COMMANDS -> Latex(next()).convert()
            "left", "right" -> { if (i < s.length && s[i] == '.') i++; "" }
            in IGNORED -> ""
            else -> SYMBOLS[name] ?: name
        }
    }

    /** The next argument: a {group}, a \command, or a single character. */
    private fun next(): String {
        skipSpaces()
        if (i >= s.length) return ""
        return when (s[i]) {
            '{' -> {
                var depth = 0
                val start = i
                while (i < s.length) {
                    when (s[i]) { '{' -> depth++; '}' -> depth-- }
                    i++
                    if (depth == 0) break
                }
                s.substring(start + 1, if (depth == 0) i - 1 else i)
            }
            '\\' -> {
                val start = i++
                if (i < s.length && s[i].isLetter()) {
                    while (i < s.length && s[i].isLetter()) i++
                } else {
                    i++
                }
                s.substring(start, minOf(i, s.length))
            }
            else -> s[i++].toString()
        }
    }

    private fun skipSpaces() { while (i < s.length && s[i] == ' ') i++ }

    private fun script(argument: String, map: Map<Char, Char>, marker: String): String {
        val text = Latex(argument).convert().trim()
        if (text.isNotEmpty() && text.all { it in map }) return text.map { map.getValue(it) }.joinToString("")
        return marker + if (text.length <= 1) text else "($text)"
    }

    private fun group(text: String): String =
        if (text.length <= 1 || text.all { it.isLetterOrDigit() || it == '.' || it == ',' }) text else "($text)"
}

private val TEXT_COMMANDS = setOf(
    "text", "textrm", "textbf", "textit", "mathrm", "mathbf", "mathit", "mathsf", "mathtt",
    "operatorname", "mbox", "boldsymbol", "bm", "emph",
)

private val IGNORED = setOf(
    "displaystyle", "textstyle", "big", "Big", "bigg", "Bigg", "bigl", "bigr", "Bigl", "Bigr", "limits",
)

private val SYMBOLS = mapOf(
    "times" to "×", "cdot" to "·", "div" to "÷", "pm" to "±", "mp" to "∓", "ast" to "*",
    "approx" to "≈", "sim" to "~", "simeq" to "≃", "equiv" to "≡", "cong" to "≅", "propto" to "∝",
    "neq" to "≠", "ne" to "≠", "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "ll" to "≪", "gg" to "≫",
    "infty" to "∞", "partial" to "∂", "nabla" to "∇", "degree" to "°", "circ" to "°", "prime" to "′",
    "to" to "→", "rightarrow" to "→", "Rightarrow" to "⇒", "leftarrow" to "←", "Leftarrow" to "⇐",
    "leftrightarrow" to "↔", "Leftrightarrow" to "⇔", "implies" to "⇒", "iff" to "⇔", "mapsto" to "↦",
    "sum" to "Σ", "prod" to "Π", "int" to "∫", "oint" to "∮", "lim" to "lim", "log" to "log", "ln" to "ln",
    "sin" to "sin", "cos" to "cos", "tan" to "tan", "exp" to "exp", "max" to "max", "min" to "min",
    "in" to "∈", "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆", "cup" to "∪", "cap" to "∩",
    "emptyset" to "∅", "forall" to "∀", "exists" to "∃", "neg" to "¬", "land" to "∧", "lor" to "∨",
    "ldots" to "…", "cdots" to "⋯", "dots" to "…", "quad" to " ", "qquad" to " ", "percent" to "%",
    "angle" to "∠", "perp" to "⊥", "parallel" to "∥", "therefore" to "∴", "because" to "∵",
    "langle" to "⟨", "rangle" to "⟩", "lfloor" to "⌊", "rfloor" to "⌋", "lceil" to "⌈", "rceil" to "⌉",
    "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε", "varepsilon" to "ε",
    "zeta" to "ζ", "eta" to "η", "theta" to "θ", "iota" to "ι", "kappa" to "κ", "lambda" to "λ", "mu" to "μ",
    "nu" to "ν", "xi" to "ξ", "pi" to "π", "rho" to "ρ", "sigma" to "σ", "tau" to "τ", "phi" to "φ",
    "varphi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω",
    "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ", "Pi" to "Π", "Sigma" to "Σ",
    "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
)

private val SUPERSCRIPT = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷',
    '8' to '⁸', '9' to '⁹', '+' to '⁺', '-' to '⁻', '−' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
    'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', '°' to '°', '′' to '′',
)

private val SUBSCRIPT = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄', '5' to '₅', '6' to '₆', '7' to '₇',
    '8' to '₈', '9' to '₉', '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
    'a' to 'ₐ', 'e' to 'ₑ', 'o' to 'ₒ', 'x' to 'ₓ', 'i' to 'ᵢ', 'n' to 'ₙ',
)
