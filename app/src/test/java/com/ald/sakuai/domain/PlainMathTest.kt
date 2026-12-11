package com.ald.sakuai.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlainMathTest {
    @Test
    fun rewritesTheAnswerFromThePhone() {
        val answer = """
            Karena ${'$'}3,3 \times 10^{15}${'$'} adalah ${'$'}3,3${'$'} quadrillion, maka:

            ${'$'}${'$'}\frac{9,9 \text{ quadrillion}}{2,9992547282} \approx 3,3 \text{ quadrillion}${'$'}${'$'}
        """.trimIndent()
        val expected = """
            Karena 3,3 × 10¹⁵ adalah 3,3 quadrillion, maka:

            (9,9 quadrillion)/2,9992547282 ≈ 3,3 quadrillion
        """.trimIndent()
        assertEquals(expected, plainMath(answer))
    }

    @Test
    fun leavesMoneyAndPlainTextAlone() {
        assertEquals("Harga \$5 dan \$10.", plainMath("Harga \$5 dan \$10."))
        assertEquals("Tidak ada rumus di sini.", plainMath("Tidak ada rumus di sini."))
    }

    @Test
    fun handlesOtherDelimitersAndCommands() {
        assertEquals("x² + y² = r²", plainMath("\\(x^2 + y^2 = r^2\\)"))
        assertEquals("√(a + b) ≠ √a + √b", plainMath("\\[\\sqrt{a + b} \\neq \\sqrt{a} + \\sqrt{b}\\]"))
        assertEquals("H₂O pada 100°C", plainMath("\$H_2O\$ pada \$100^\\circ\$C"))
        assertEquals("e^(iπ) + 1 = 0", latexToPlain("e^{i\\pi} + 1 = 0"))
        assertEquals("1/2", latexToPlain("\\frac{1}{2}"))
    }
}
