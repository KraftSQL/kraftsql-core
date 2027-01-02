package rocks.frieler.kraftsql.expressions

import rocks.frieler.kraftsql.data.Type
import rocks.frieler.kraftsql.data.Type.Companion.makeNullable
import java.util.Objects

/**
 * An [Expression] that compares two [Expression]s for equality.
 *
 * It evaluates to `true`, if the values of both sides are equal, and to `false` otherwise. The semantics are those of
 * Kotlin's `==`, not of SQL's `=`:
 * - `null` equals `null` and nothing else. The result itself is never `null`, so the [type] is always the non-nullable
 *   [Type.BOOLEAN].
 * - Both sides must have the same [Type], apart from nullability. There is no implicit type-conversion.
 *
 * An [Equals] is created by the [eq] functions, which ensure matching types at compile-time.
 *
 * @param left the left-hand side of the comparison
 * @param right the right-hand side of the comparison
 * @throws IllegalArgumentException if the [Type]s of [left] and [right] differ in more than their nullability
 */
/* Design decision: NULLs are compared the "Kotlin-way" instead of SQL's three-valued logic, because KraftSQL defines
 * its own, Kotlin-idiomatic semantics. */
/* Design decision: The constructor is internal, because it cannot check the types at compile-time. It still checks them
 * at runtime to detect Expressions whose Kotlin type was forced by an unchecked cast. */
class Equals internal constructor(
    val left: Expression<*>,
    val right: Expression<*>,
) : Expression<Boolean> {
    init {
        require(left.type.makeNullable() == right.type.makeNullable()) { "Cannot compare expressions of different types '${left.type}' and '${right.type}'." }
    }

    /**
     * Always the non-nullable [Type.BOOLEAN].
     */
    override val type: Type
        get() = Type.BOOLEAN

    /**
     * The [left] and [right] sides, in this order.
     */
    override val subexpressions: List<Expression<*>>
        get() = listOf(left, right)

    /**
     * Returns the comparison in infix notation, with both sides in parentheses, e.g. `(category) eq (stuff)`.
     */
    override fun toString(): String = "($left) eq ($right)"

    /**
     * Checks whether the other object is an [Equals] with equal [left] and [right] sides.
     *
     * This compares the [Expression]s themselves, not the values they evaluate to. The sides are not interchangeable,
     * i.e. `a eq b` is another [Expression] than `b eq a`, although both evaluate to the same value.
     */
    override fun equals(other: Any?): Boolean = other is Equals
            && left == other.left
            && right == other.right

    override fun hashCode(): Int = Objects.hash(left, right)
}

/* Design decision: There is one overload of `eq` for each supported Type, so that comparing different types does not
 * compile. A single generic function `Expression<T>.eq(Expression<T>)` would not ensure that: because Expression is
 * covariant, Kotlin would infer a common supertype, e.g. Any, for T. Kotlin's @OnlyInputTypes would solve this, but is
 * internal to its standard library.
 * Hence, each new Type needs its own overload. The nullable parameters also accept non-nullable Expressions. */

/**
 * Compares this [Int] [Expression] with another one for equality, e.g. `data[Thing::id] eq Constant(42)`.
 *
 * Each side may be nullable or not; `null` equals `null`.
 *
 * @param other the [Expression] to compare with
 * @return an [Equals] expression with this [Expression] on the left-hand side and the [other] on the right-hand side
 * @throws IllegalArgumentException if the [Type]s of the [Expression]s do not match, despite their Kotlin types
 * @see Equals
 */
@JvmName("eqInt")
infix fun Expression<Int?>.eq(other: Expression<Int?>): Equals = Equals(this, other)

/**
 * Compares this [String] [Expression] with another one for equality, e.g. `data[Thing::name] eq Constant("foo")`.
 *
 * Each side may be nullable or not; `null` equals `null`, but not an empty or whitespace-only string.
 *
 * @param other the [Expression] to compare with
 * @return an [Equals] expression with this [Expression] on the left-hand side and the [other] on the right-hand side
 * @throws IllegalArgumentException if the [Type]s of the [Expression]s do not match, despite their Kotlin types
 * @see Equals
 */
@JvmName("eqString")
infix fun Expression<String?>.eq(other: Expression<String?>): Equals = Equals(this, other)

/**
 * Compares this [Boolean] [Expression] with another one for equality, e.g. `data[Thing::active] eq Constant(true)`.
 *
 * Each side may be nullable or not; `null` equals `null`, but not `false`.
 *
 * @param other the [Expression] to compare with
 * @return an [Equals] expression with this [Expression] on the left-hand side and the [other] on the right-hand side
 * @throws IllegalArgumentException if the [Type]s of the [Expression]s do not match, despite their Kotlin types
 * @see Equals
 */
@JvmName("eqBoolean")
infix fun Expression<Boolean?>.eq(other: Expression<Boolean?>): Equals = Equals(this, other)
