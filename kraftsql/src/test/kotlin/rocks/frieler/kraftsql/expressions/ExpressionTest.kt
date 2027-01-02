package rocks.frieler.kraftsql.expressions

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test

class ExpressionTest {
    private fun mockExpression(vararg subexpressions: Expression<*>): Expression<*> = mockk {
        every { this@mockk.subexpressions } returns subexpressions.toList()
    }

    @Test
    fun `allSubexpressions() returns only the Expression itself, if it has no subexpressions`() {
        val expression = mockExpression()

        expression.allSubexpressions() shouldBe listOf(expression)
    }

    @Test
    fun `allSubexpressions() returns the Expression itself and all directly and indirectly nested Expressions`() {
        val grandChild = mockExpression()
        val leftChild = mockExpression(grandChild)
        val rightChild = mockExpression()
        val expression = mockExpression(leftChild, rightChild)

        expression.allSubexpressions() shouldBe listOf(expression, leftChild, grandChild, rightChild)
    }
}
