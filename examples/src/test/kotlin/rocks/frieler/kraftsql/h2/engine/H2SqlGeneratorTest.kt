package rocks.frieler.kraftsql.h2.engine

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import rocks.frieler.kraftsql.data.Column
import rocks.frieler.kraftsql.data.ConstantData
import rocks.frieler.kraftsql.data.DataRow
import rocks.frieler.kraftsql.data.Selection
import rocks.frieler.kraftsql.data.Table
import rocks.frieler.kraftsql.data.Type
import rocks.frieler.kraftsql.data.named
import rocks.frieler.kraftsql.expressions.Constant
import rocks.frieler.kraftsql.expressions.eq
import rocks.frieler.kraftsql.expressions.get

class H2SqlGeneratorTest {
    @Test
    fun `makeSQL selects ConstantData of DataRows as union of casted constants`() {
        val data = ConstantData(
            DataRow("number" to 1, "name" to "one"),
            DataRow("number" to 2, "name" to "two"),
        )

        H2SqlGenerator.makeSQL(data).normalized() shouldBe
            "SELECT CAST(1 AS INTEGER) AS `number`,CAST('one' AS VARCHAR) AS `name` " +
            "UNION ALL " +
            "SELECT CAST(2 AS INTEGER) AS `number`,CAST('two' AS VARCHAR) AS `name`"
    }

    @Test
    fun `makeSQL casts null values of ConstantData to their column's type`() {
        val data = ConstantData(
            DataRow("number" to 1, "name" to null),
            DataRow("number" to null, "name" to "two"),
        )

        H2SqlGenerator.makeSQL(data).normalized() shouldBe
            "SELECT CAST(1 AS INTEGER) AS `number`,CAST(NULL AS VARCHAR) AS `name` " +
            "UNION ALL " +
            "SELECT CAST(NULL AS INTEGER) AS `number`,CAST('two' AS VARCHAR) AS `name`"
    }

    @Test
    fun `makeSQL() selects specified columns of a table`() {
        val table = Table<DataRow>("db", "ns", "things", listOf(
            Column("id", Type.INTEGER),
            Column("value", Type.NULLABLE_STRING),
        ))

        H2SqlGenerator.makeSQL(table).normalized() shouldBe "SELECT `id`,`value` FROM `db`.`ns`.`things`"
    }

    @Test
    fun `makeSQL selects a named Constant of a Selection as literal casted to its type and aliased by its name`() {
        val source = ConstantData(DataRow("foo" to "bar"))
        val selection = Selection(source, listOf(Constant(42) named "answer"))

        H2SqlGenerator.makeSQL(selection).normalized() shouldBe
                "SELECT CAST(42 AS INTEGER) AS `answer` " +
                "FROM (${H2SqlGenerator.makeSQL(source).normalized()}) AS `source`"
    }

    @Test
    fun `makeSQL selects a named NULL Constant of a Selection casted to its type`() {
        val source = ConstantData(DataRow("foo" to "bar"))
        val selection = Selection(source, listOf(Constant<Int?>(null) named "answer"))

        H2SqlGenerator.makeSQL(selection).normalized() shouldBe
                "SELECT CAST(NULL AS INTEGER) AS `answer` " +
                "FROM (${H2SqlGenerator.makeSQL(source).normalized()}) AS `source`"
    }

    @Test
    fun `makeSQL selects a named Equals of a Selection as null-safe comparison aliased by its name`() {
        val source = ConstantData(DataRow("foo" to "bar"))
        val selection = Selection(source, listOf((source.get<String>("foo") eq Constant("bar")) named "is_bar"))

        H2SqlGenerator.makeSQL(selection).normalized() shouldBe
                "SELECT (`foo`) IS NOT DISTINCT FROM (CAST('bar' AS VARCHAR)) AS `is_bar` " +
                "FROM (${H2SqlGenerator.makeSQL(source).normalized()}) AS `source`"
    }

    @Test
    fun `literal() renders null as NULL`() {
        H2SqlGenerator.literal(null) shouldBe "NULL"
    }

    @Test
    fun `literal() renders an Int as integer literal`() {
        H2SqlGenerator.literal(42) shouldBe "42"
    }

    @Test
    fun `literal() renders a String as single-quoted string literal`() {
        H2SqlGenerator.literal("text") shouldBe "'text'"
    }

    @Test
    fun `literal() escapes single quotes in a String by doubling them`() {
        val stringWithSpecialCharacters = """
            it's a \ test
            with a second line
        """.trimIndent()

        H2SqlGenerator.literal(stringWithSpecialCharacters) shouldBe "'it''s a \\ test\nwith a second line'"
    }

    @Test
    fun `literal() renders a Boolean as boolean literal`() {
        H2SqlGenerator.literal(true) shouldBe "true"
        H2SqlGenerator.literal(false) shouldBe "false"
    }

    @Test
    fun `makeSQL selects an expression of a Selection aliased by its given name`() {
        val source = ConstantData(DataRow("foo" to "bar"))
        val selection = Selection(source, listOf(source.get<String>("foo") named "fu"))

        H2SqlGenerator.makeSQL(selection).normalized() shouldBe
            "SELECT `foo` AS `fu` " +
            "FROM (${H2SqlGenerator.makeSQL(source).normalized()}) AS `source`"
    }

    @Test
    fun `makeSQL selects the columns of a Selection from its source data as subquery`() {
        val data = ConstantData(
            DataRow("number" to 1, "name" to "one"),
            DataRow("number" to 2, "name" to "two"),
        )
        val selection = Selection(data, listOf(data.get<String>("name")))

        H2SqlGenerator.makeSQL(selection).normalized() shouldBe
            "SELECT `name` AS `name` " +
            "FROM (" +
                "SELECT CAST(1 AS INTEGER) AS `number`,CAST('one' AS VARCHAR) AS `name` " +
                "UNION ALL " +
                "SELECT CAST(2 AS INTEGER) AS `number`,CAST('two' AS VARCHAR) AS `name`" +
            ") AS `source`"
    }

    @Test
    fun `makeCreateTableStatement creates the Table in its database and namespace with the native types of its columns`() {
        val table = Table<DataRow>("db", "ns", "table", listOf(
            Column("nullable_int", Type.NULLABLE_INTEGER),
            Column("nullable_string", Type.NULLABLE_STRING),
        ))

        H2SqlGenerator.makeCreateTableStatement(table).normalized() shouldBe
            "CREATE TABLE `db`.`ns`.`table` (`nullable_int` INTEGER,`nullable_string` VARCHAR)"
    }

    @Test
    fun `makeCreateTableStatement declares non-nullable columns as NOT NULL`() {
        val table = Table<DataRow>("ns", "table", listOf(
            Column("int", Type.INTEGER),
            Column("string", Type.STRING),
        ))

        H2SqlGenerator.makeCreateTableStatement(table).normalized() shouldBe
            "CREATE TABLE `ns`.`table` (`int` INTEGER NOT NULL,`string` VARCHAR NOT NULL)"
    }

    @Test
    fun `makeDropTableStatement drops the Table from its database and namespace`() {
        val table = Table<DataRow>("db", "ns", "table", listOf(Column("id", Type.INTEGER)))

        H2SqlGenerator.makeDropTableStatement(table, ifExists = false).normalized() shouldBe
            "DROP TABLE `db`.`ns`.`table`"
    }

    @Test
    fun `makeDropTableStatement adds IF EXISTS if requested`() {
        val table = Table<DataRow>("ns", "table", listOf(Column("id", Type.INTEGER)))

        H2SqlGenerator.makeDropTableStatement(table, ifExists = true).normalized() shouldBe
            "DROP TABLE `ns`.`table` IF EXISTS"
    }

    @Test
    fun `makeInsertIntoStatement() inserts explicit columns of the given Data into a Table`() {
        val table = Table<DataRow>("ns", "table", listOf(
            Column("int", Type.INTEGER),
            Column("string", Type.NULLABLE_STRING),
        ))
        val data = ConstantData(DataRow("id" to 1))

        H2SqlGenerator.makeInsertIntoStatement(table, data).normalized() shouldBe
            "INSERT INTO `ns`.`table` (`id`) ${H2SqlGenerator.makeSQL(data).normalized()}"
    }

    // ATTENTION: Does not respect String literal, but changes them as well!
    private fun String.normalized() = trim()
        .replace(Regex("""([(,\[])\s*"""), "$1")
        .replace(Regex("""\s*([),\]])"""), "$1")
        .replace(Regex("""\s+"""), " ")
}
