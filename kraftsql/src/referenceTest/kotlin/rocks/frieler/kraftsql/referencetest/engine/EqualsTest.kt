package rocks.frieler.kraftsql.referencetest.engine

import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import org.junit.jupiter.api.Test
import rocks.frieler.kraftsql.data.ConstantData
import rocks.frieler.kraftsql.data.DataRow
import rocks.frieler.kraftsql.data.named
import rocks.frieler.kraftsql.data.select
import rocks.frieler.kraftsql.engine.collect
import rocks.frieler.kraftsql.expressions.Constant
import rocks.frieler.kraftsql.expressions.eq
import rocks.frieler.kraftsql.expressions.get

class EqualsTest {
    @Test
    fun `Engine can compare Int values`() {
        data class Value(val value: Int)
        val data = ConstantData(Value(42), Value(-42))

        val result = data.select(
            data[Value::value],
            (data[Value::value] eq Constant(42)) named "equals_42",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow("value" to 42, "equals_42" to true),
            DataRow("value" to -42, "equals_42" to false),
        )
    }

    @Test
    fun `Engine can compare String values`() {
        data class Value(val value: String)
        val data = ConstantData(Value("foo"), Value("bar"))

        val result = data.select(
            data[Value::value],
            (data[Value::value] eq Constant("foo")) named "equals_foo",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow("value" to "foo", "equals_foo" to true),
            DataRow("value" to "bar", "equals_foo" to false),
        )
    }

    @Test
    fun `Engine compares String values exactly, respecting case and whitespaces`() {
        data class Value(val value: String)
        val data = ConstantData(Value("foo"), Value("Foo"), Value(" foo"), Value("foo "))

        val result = data.select(
            data[Value::value],
            (data[Value::value] eq Constant("foo")) named "equals_foo",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow("value" to "foo", "equals_foo" to true),
            DataRow("value" to "Foo", "equals_foo" to false),
            DataRow("value" to " foo", "equals_foo" to false),
            DataRow("value" to "foo ", "equals_foo" to false),
        )
    }

    @Test
    fun `Engine can compare Boolean values`() {
        data class Value(val value: Boolean)
        val data = ConstantData(Value(true), Value(false))

        val result = data.select(
            data[Value::value],
            (data[Value::value] eq Constant(true)) named "equals_true",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow("value" to true, "equals_true" to true),
            DataRow("value" to false, "equals_true" to false),
        )
    }

    @Test
    fun `Engine evaluates the comparison of null with null to true for all types`() {
        data class Values(val nullInt: Int?, val nullString: String?, val nullBoolean: Boolean?)
        val data = ConstantData(Values(null, null, null))

        val result = data.select(
            (data[Values::nullInt] eq Constant<Int?>(null)) named "int_equals_null",
            (data[Values::nullString] eq Constant<String?>(null)) named "string_equals_null",
            (data[Values::nullBoolean] eq Constant<Boolean?>(null)) named "boolean_equals_null",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow(
                "int_equals_null" to true,
                "string_equals_null" to true,
                "boolean_equals_null" to true,
            ),
        )
    }

    @Test
    fun `Engine evaluates the comparison of null with a non-null value to false`() {
        data class Values(
            val int: Int,
            val string: String,
            val boolean: Boolean,
        )
        val data = ConstantData(Values(0, "", false))

        val result = data.select(
            (data[Values::int] eq Constant<Int?>(null)) named "int_equals_null",
            (data[Values::string] eq Constant<String?>(null)) named "string_equals_null",
            (data[Values::boolean] eq Constant<Boolean?>(null)) named "boolean_equals_null",
        ).collect()

        result shouldContainExactlyInAnyOrder listOf(
            DataRow(
                "int_equals_null" to false,
                "string_equals_null" to false,
                "boolean_equals_null" to false,
            ),
        )
    }
}
