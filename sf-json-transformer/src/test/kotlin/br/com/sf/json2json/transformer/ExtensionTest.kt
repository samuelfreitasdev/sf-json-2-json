package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.model.Mapping
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.Operation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Operators and rules added through the builder")
class ExtensionTest {

    private val upper = Operator.unary("UPPER", ValueType.TEXT) { (it as String).uppercase() }
    private val power =
        Operator.binary("POW", ValueType.WHOLE_NUMBER) { base, exponent ->
            require((exponent as Int) >= 0) { "Exponent must not be negative" }
            Math.pow((base as Int).toDouble(), exponent.toDouble()).toLong()
        }
    private val transformer =
        JsonTransformer.builder()
            .operator(upper)
            .operator(power)
            .operator(power.swapped("POWER_OF"))
            .build()

    private fun mapping(operator: String, constant: Any? = null) =
        MappingSpec(
            mappings =
                listOf(
                    Mapping(
                        source = "$.v",
                        target = "$.r",
                        operation = Operation(operator = operator, operand = constant),
                    ),
                ),
        )

    @Test
    fun `runs a unary operator added to the builder`() {
        val output = transformer.compile(mapping("UPPER")).transform(mapOf("v" to "abc"))

        assertEquals(mapOf("r" to "ABC"), output)
    }

    @Test
    fun `runs a binary operator and its swapped twin`() {
        assertEquals(
            mapOf("r" to 8L),
            transformer.compile(mapping("POW", 3)).transform(mapOf("v" to 2)),
        )
        assertEquals(
            mapOf("r" to 9L),
            transformer.compile(mapping("POWER_OF", 3)).transform(mapOf("v" to 2)),
        )
    }

    @Test
    fun `validates an added operator's operand like a built-in one`() {
        val error =
            assertThrows<SpecValidationException> { transformer.compile(mapping("UPPER", "x")) }

        assertEquals(listOf(ErrorCode.UNARY_OPERATOR_WITH_OPERAND), error.errors.map { it.code })
    }

    @Test
    fun `checks the value type before running an added operator`() {
        val error =
            assertThrows<TransformationException> {
                transformer.compile(mapping("UPPER")).transform(mapOf("v" to 1))
            }

        assertEquals(ErrorCode.WRONG_VALUE_TYPE, error.code)
    }

    @Test
    fun `reports what an added operator rejects as a failed operation`() {
        val error =
            assertThrows<TransformationException> {
                transformer.compile(mapping("POW", -1)).transform(mapOf("v" to 2))
            }

        assertEquals(ErrorCode.OPERATION_FAILED, error.code)
        assertEquals("Operation POW failed: Exponent must not be negative", error.message)
    }

    @Test
    fun `does not know an operator added to another transformer`() {
        val error =
            assertThrows<SpecValidationException> { JsonTransformer().compile(mapping("UPPER")) }

        assertEquals(listOf(ErrorCode.UNKNOWN_OPERATOR), error.errors.map { it.code })
    }

    @Test
    fun `refuses an operator named like a built-in one`() {
        val add = Operator.binary("ADD", ValueType.NUMBER) { a, _ -> a }

        assertThrows<IllegalArgumentException> { JsonTransformer.builder().operator(add).build() }
    }

    @Test
    fun `reports an added rule's errors after the built-in ones`() {
        val noConstants = SpecRule { spec ->
            spec.mappings
                .filter { it.source == null }
                .map { ValidationError(ErrorCode.RULE_FAILED, "Constant at ${it.target}") }
        }
        val strict = JsonTransformer.builder().rule(noConstants).build()
        val spec =
            MappingSpec(
                mappings =
                    listOf(
                        Mapping(source = "$.a", target = "$.b", lookup = "missing"),
                        Mapping(
                            target = "$.c",
                            constant = 1,
                        ),
                    ),
            )

        val error = assertThrows<SpecValidationException> { strict.compile(spec) }

        assertEquals(
            listOf(ErrorCode.UNKNOWN_LOOKUP, ErrorCode.RULE_FAILED),
            error.errors.map { it.code },
        )
        assertEquals("Constant at $.c", error.errors.last().description)
    }

    @Test
    fun `compiles a spec an added rule accepts`() {
        val strict = JsonTransformer.builder().rule { emptyList() }.build()
        val spec = MappingSpec(mappings = listOf(Mapping("$.a", "$.b")))

        assertEquals(mapOf("b" to 1), strict.compile(spec).transform(mapOf("a" to 1)))
    }

    @Test
    fun `lists the library's operators, then the added ones, with their types`() {
        val operators = transformer.operators.associate { it.name to (it.type to it.unary) }

        assertEquals(ValueType.TEXT to false, operators["CONCAT"])
        assertEquals(ValueType.BOOLEAN to true, operators["NOT"])
        assertEquals(
            listOf("UPPER", "POW", "POWER_OF"),
            transformer.operators.takeLast(3).map { it.name },
        )
    }

    @Test
    fun `lists the library's processors, then the added ones`() {
        val stamp = Processor.of("STAMP") { document, _ -> document }
        val names = JsonTransformer.builder().processor(stamp).build().processors.map { it.name }

        assertEquals(listOf("UNWRAP", "REMOVE", "REMOVE_NULLS", "STAMP"), names)
    }
}
