package rocks.frieler.kraftsql.data

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import rocks.frieler.kraftsql.expressions.Constant
import rocks.frieler.kraftsql.expressions.eq
import rocks.frieler.kraftsql.expressions.get
import rocks.frieler.kraftsql.expressions.Column as ColumnExpression

class SelectionTest {
    private val source = mockk<Data<*>> {
        every { schema } returns listOf(Column("id", Type.INTEGER), Column("name", Type.NULLABLE_STRING))
    }
    private val id = ColumnExpression<Int>("id")
    private val name = ColumnExpression<String?>("name")

    @Test
    fun `Selection can select columns of the source`() {
        val selection = Selection(source, listOf(id, name))

        selection.source shouldBe source
        selection.expressions shouldBe listOf(id, name)
    }

    @Test
    fun `Selection has the names of the NamedExpressions and the types of their Expressions as schema`() {
        val selection = Selection(source, listOf(name, id, Constant(42) named "answer"))

        selection.schema shouldBe listOf(
            Column("name", Type.NULLABLE_STRING),
            Column("id", Type.INTEGER),
            Column("answer", Type.INTEGER)
        )
    }

    @Test
    fun `Selection rejects an empty list of columns`() {
        shouldThrow<IllegalArgumentException> {
            Selection(source, emptyList())
        }
    }

    @Test
    fun `Selection rejects a duplicate column name`() {
        val anotherDefinitionForColumnId = mockk<NamedExpression<*>> {
            every { name } returns id.name
        }

        shouldThrow<IllegalArgumentException> {
            Selection(source, listOf(id, anotherDefinitionForColumnId))
        }
    }

    @Test
    fun `Selection can select the same Expression twice under different names`() {
        val selection = Selection(source, listOf(id named "c1", id named "c2"))

        selection.schema.map { it.name } shouldBe listOf("c1", "c2")
    }

    @Test
    fun `Selection rejects using a column whose name is not in the schema of the source`() {
        shouldThrow<IllegalArgumentException> {
            Selection(source, listOf(ColumnExpression<String>("unknown")))
        }.apply {
            message shouldContain "'unknown'"
            message shouldContain source.schema.map { column -> column.name }.toString()
        }
    }

    @Test
    fun `Selection rejects using a column whose type differs from the column of the same name in the schema of the source`() {
        shouldThrow<IllegalArgumentException> {
            Selection(source, listOf(ColumnExpression<String>("id")))
        }
    }

    @Test
    // TODO(plan) step 6 (optional): Replace the Equals by a mocked generic Expression, that returns the column as one of its
    //  subexpressions.
    fun `Selection rejects using a column nested in another Expression, whose name is not in the schema of the source`() {
        shouldThrow<IllegalArgumentException> {
            Selection(source, listOf((name eq ColumnExpression<String>("unknown")) named "equal"))
        }.apply {
            message shouldContain "'unknown'"
            message shouldContain source.schema.map { column -> column.name }.toString()
        }
    }

    @Test
    // TODO(plan) step 6 (optional): Replace the Equals by a mocked generic Expression, that returns the column as one of its
    //  subexpressions.
    fun `Selection rejects using a column nested in another Expression, whose type differs from the column of the same name in the schema of the source`() {
        shouldThrow<IllegalArgumentException> {
            Selection(source, listOf((ColumnExpression<String>("id") eq name) named "equal"))
        }
    }

    @Test
    fun `Selection can select a column retrieved from other Data, if the source has a column of the same name and type`() {
        val otherData = mockk<Data<DataRow>> {
            every { schema } returns listOf(Column("id", Type.INTEGER))
        }
        val foreignIdColumn: ColumnExpression<Int> = otherData["id"]

        val selection = Selection(source, listOf(foreignIdColumn))

        selection.source shouldBe source
        selection.expressions shouldBe listOf(foreignIdColumn)
    }

    @Test
    fun `select() creates a Selection of the given columns from the Data`() {
        val selection = source.select(listOf(id, name))

        selection.shouldBeInstanceOf<Selection>()
        selection.source shouldBe source
        selection.expressions shouldBe listOf(id, name)
    }

    @Test
    fun `select() also accepts the columns as vararg`() {
        val selection = source.select(id, name)

        selection.shouldBeInstanceOf<Selection>()
        selection.source shouldBe source
        selection.expressions shouldBe listOf(id, name)
    }
}
