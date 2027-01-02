package rocks.frieler.kraftsql.expressions

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import rocks.frieler.kraftsql.data.Type
import kotlin.reflect.typeOf

class EqualsTest {
    private inline fun <reified T> mockExpression(): Expression<T> = mockk {
        every { type } returns Type.get(typeOf<T>())
    }

    @Test
    fun `eq creates an Equals of two Int Expressions`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()

        val equals = left eq right

        equals.left shouldBe left
        equals.right shouldBe right
    }

    @Test
    fun `eq creates an Equals of two String Expressions`() {
        val left = mockExpression<String>()
        val right = mockExpression<String>()

        val equals = left eq right

        equals.left shouldBe left
        equals.right shouldBe right
    }

    @Test
    fun `eq creates an Equals of two Boolean Expressions`() {
        val left = mockExpression<Boolean>()
        val right = mockExpression<Boolean>()

        val equals = left eq right

        equals.left shouldBe left
        equals.right shouldBe right
    }

    @Test
    fun `eq accepts any combination of nullable and non-nullable Expressions of the same type`() {
        val nonNullable = mockExpression<Int>()
        val nullable = mockExpression<Int?>()

        (nonNullable eq nonNullable) shouldBe Equals(nonNullable, nonNullable)
        (nonNullable eq nullable) shouldBe Equals(nonNullable, nullable)
        (nullable eq nonNullable) shouldBe Equals(nullable, nonNullable)
        (nullable eq nullable) shouldBe Equals(nullable, nullable)
    }

    @Test
    fun `Equals has the non-nullable Boolean type, even if it compares nullable Expressions`() {
        val equals = mockExpression<Int?>() eq mockExpression<Int?>()

        equals.type shouldBe Type.BOOLEAN
    }

    @Test
    fun `Equals rejects Expressions of different types`() {
        // eq does not compile for different types
        shouldThrow<IllegalArgumentException> {
            Equals(mockExpression<Int>(), mockExpression<String?>())
        }.apply {
            message shouldContain "'Int'"
            message shouldContain "'String?'"
        }
    }

    @Test
    fun `Equals accepts Expressions whose types differ only in nullability`() {
        val nonNullable = mockExpression<String>()
        val nullable = mockExpression<String?>()

        val equals = Equals(nonNullable, nullable)

        equals.left shouldBe nonNullable
        equals.right shouldBe nullable
    }

    @Test
    fun `Equals has its left and right side as subexpressions`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()

        val equals = left eq right

        equals.subexpressions shouldBe listOf(left, right)
    }

    @Test
    fun `Equals equals another Equals with equal left and right Expressions`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()

        (left eq right) shouldBe (left eq right)
    }

    @Test
    fun `Equals does not equal an Equals with a different left or right Expression`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()
        val other = mockExpression<Int>()

        (left eq right) shouldNotBe (other eq right)
        (left eq right) shouldNotBe (left eq other)
    }

    @Test
    fun `Equals does not equal an Equals with swapped sides`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()

        (left eq right) shouldNotBe (right eq left)
    }

    @Test
    fun `Equals does not equal something that is not an Equals`() {
        (mockExpression<Int>() eq mockExpression<Int>()) shouldNotBe Any()
    }

    @Test
    fun `Equal Equals have the same hashCode`() {
        val left = mockExpression<Int>()
        val right = mockExpression<Int>()

        (left eq right).hashCode() shouldBe (left eq right).hashCode()
    }

    @Test
    fun `Equals' toString() returns both sides in parentheses joined by eq`() {
        val left = mockExpression<String>().also { every { it.toString() } returns "category" }
        val right = mockExpression<String>().also { every { it.toString() } returns "stuff" }

        val equals = left eq right

        equals.toString() shouldBe "(category) eq (stuff)"
    }
}
