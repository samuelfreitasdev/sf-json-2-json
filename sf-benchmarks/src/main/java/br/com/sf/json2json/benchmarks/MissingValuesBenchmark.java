package br.com.sf.json2json.benchmarks;

import br.com.sf.json2json.transformer.CompiledSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Setup;

/** A wildcard over 1000 elements whose field is present, {@code null} or missing in half of them. */
public class MissingValuesBenchmark extends BenchmarkSettings {
    @Param({"present", "null", "half-missing"})
    public String field;

    private CompiledSpec spec;
    private Map<String, Object> input;

    @Setup
    public void setUp() {
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", i);
            if (field.equals("present")) item.put("v", i);
            else if (field.equals("null")) item.put("v", null);
            else if (i % 2 == 0) item.put("v", i);
            items.add(item);
        }
        input = Map.of("items", items);
        spec = Specs.compile(List.of(Specs.mapping("$.items[*].v", "$.out[*].v")));
    }

    @Benchmark
    public Object transform() {
        return spec.transform(input);
    }
}
