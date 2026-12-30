package rocks.frieler.kraftsql.expressions

import rocks.frieler.kraftsql.data.Type

/**
 * An expression, that evaluates to a value for each row of [Data][rocks.frieler.kraftsql.data.Data].
 *
 * @param T the Kotlin type of the [Expression]'s value
 */
interface Expression<out T> {
    /**
     * The result type of this [Expression]. Must comply with [T].
     */
    val type: Type

    // TODO(plan) step 6 (optional): Add `val subexpressions: List<Expression<*>>` with KDoc: the Expressions directly nested
    //  in this one, empty if there are none. Don't provide a default implementation, so that the compiler forces each new
    //  Expression to declare its nested ones, instead of Selection silently not checking them.
    //  This refactoring extends the public API: custom implementations of Expression have to add the property.
    override fun equals(other: Any?): Boolean

    override fun hashCode(): Int
}
