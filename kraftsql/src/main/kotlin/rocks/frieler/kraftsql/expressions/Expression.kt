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

    /**
     * The [Expression]s directly nested in this [Expression], empty if there are none.
     *
     * @see allSubexpressions
     */
    val subexpressions: List<Expression<*>>

    override fun equals(other: Any?): Boolean

    override fun hashCode(): Int
}

/**
 * Collects all [Expression]s in the tree of this [Expression], i.e. itself and all directly or indirectly nested ones.
 *
 * Each [Expression] comes before its [subexpressions][Expression.subexpressions]. An [Expression] that occurs multiple
 * times in the tree is also contained multiple times.
 *
 * @return this [Expression] and all [Expression]s nested in it
 */
fun Expression<*>.allSubexpressions(): List<Expression<*>> = listOf(this) + subexpressions.flatMap { it.allSubexpressions() }
