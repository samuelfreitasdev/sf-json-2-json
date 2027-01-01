package br.com.sf.json2json.benchmarks;

import br.com.sf.json2json.transformer.CompiledSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Setup;

/** Two items with {@code fields} fields, one wildcard mapping per field. */
public class ManyMappingsBenchmark extends BenchmarkSettings {
    @Param({"10", "40", "150", "300", "600"})
    public int fields;

    private CompiledSpec spec;
    private Map<String, Object> input;

    @Setup
    public void setUp() {
        Map<String, Object> item = new LinkedHashMap<>();
        List<String> mappings = new ArrayList<>();
        for (int f = 0; f < fields; f++) {
            item.put("f" + f, f);
            mappings.add(Specs.mapping("$.items[*].f" + f, "$.out[*].f" + f));
        }
        input = Map.of("items", List.of(item, item));
        spec = Specs.compile(mappings);
    }

    @Benchmark
    public Object transform() {
        return spec.transform(input);
    }
}
