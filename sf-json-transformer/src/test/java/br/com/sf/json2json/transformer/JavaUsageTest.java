package br.com.sf.json2json.transformer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.com.sf.json2json.core.transformer.model.Mapping;
import br.com.sf.json2json.core.transformer.model.Operation;
import br.com.sf.json2json.core.transformer.model.ProcessorStep;
import br.com.sf.json2json.core.transformer.model.MappingSpec;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The public API used from Java, as a Java project would: no Kotlin types to work around. */
@DisplayName("Java usage")
class JavaUsageTest {

    @Test
    void transformsWithASpecReadFromJsonText() {
        CompiledSpec spec =
                new JsonTransformer()
                        .compile(
                                "{\"mappings\":[{\"source\":\"$.order.id\",\"target\":\"$.invoice.number\"}]}");

        Map<String, Object> output = spec.transform("{\"order\":{\"id\":\"ORD-1\"}}");

        assertEquals(Map.of("invoice", Map.of("number", "ORD-1")), output);
    }

    @Test
    void buildsTheSpecModelWithoutItsOptionalFields() {
        MappingSpec model =
                new MappingSpec(
                        Map.of(),
                        List.of(
                                new Mapping("$.a", "$.b"),
                                new Mapping(null, "$.c", null, null, "fixed")));

        Map<String, Object> output = new JsonTransformer().compile(model).transform(Map.of("a", 1));

        assertEquals(Map.of("b", 1, "c", "fixed"), output);
    }

    @Test
    void addsAnOperatorAndARuleWithLambdas() {
        JsonTransformer transformer =
                JsonTransformer.builder()
                        .nullValuePolicy(NullValuePolicy.OMIT)
                        .operator(
                                Operator.unary(
                                        "UPPER", ValueType.TEXT, value -> ((String) value).toUpperCase()))
                        .rule(
                                spec ->
                                        spec.getLookups().isEmpty()
                                                ? List.of()
                                                : List.of(
                                                        new ValidationError(
                                                                ErrorCode.RULE_FAILED, "No lookups")))
                        .build();
        MappingSpec model =
                new MappingSpec(
                        Map.of(),
                        List.of(new Mapping("$.name", "$.name", null, new Operation("UPPER"))));

        assertEquals(
                Map.of("name", "ANA"), transformer.compile(model).transform(Map.of("name", "ana")));
    }

    @Test
    void reportsErrorsThroughTheirCodes() {
        MappingSpec invalid =
                new MappingSpec(
                        Map.of(),
                        List.of(new Mapping("$.a", "$.b", null, new Operation("FOO"))));

        SpecValidationException error =
                assertThrows(
                        SpecValidationException.class, () -> new JsonTransformer().compile(invalid));

        assertEquals(ErrorCode.UNKNOWN_OPERATOR, error.getErrors().get(0).getCode());
    }

    @Test
    void addsAProcessorWithALambdaAndNamesItInTheSpec() {
        JsonTransformer transformer =
                JsonTransformer.builder()
                        .processor(
                                Processor.of(
                                        "WRAP",
                                        args -> args.containsKey("key") ? null : "needs a key",
                                        (document, args) -> Map.of((String) args.get("key"), document)))
                        .build();
        MappingSpec model =
                new MappingSpec(
                        Map.of(),
                        List.of(new Mapping("$.body.id", "$.id")),
                        List.of(new ProcessorStep("WRAP", Map.of("key", "body"))),
                        List.of(new ProcessorStep("REMOVE_NULLS")));

        assertEquals(Map.of("id", 7), transformer.compile(model).transform(Map.of("id", 7)));
    }
}
