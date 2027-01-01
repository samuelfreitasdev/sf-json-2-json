package br.com.sf.json2json.benchmarks;

import br.com.sf.json2json.transformer.CompiledSpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Setup;

/** 50 orders x 20 items x 5 parts, two mappings with three wildcards each. */
public class LargeDocumentBenchmark extends BenchmarkSettings {
    private CompiledSpec spec;
    private Map<String, Object> input;

    @Setup
    public void setUp() {
        List<Object> orders = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            List<Object> items = new ArrayList<>();
            for (int j = 0; j < 20; j++) {
                List<Object> parts = new ArrayList<>();
                for (int k = 0; k < 5; k++) parts.add(Map.of("sku", "s" + k, "qty", k));
                items.add(Map.of("parts", parts));
            }
            orders.add(Map.of("items", items));
        }
        input = Map.of("orders", orders);
        spec = Specs.compile(List.of(
                Specs.mapping("$.orders[*].items[*].parts[*].sku", "$.o[*].i[*].p[*].s"),
                Specs.mapping("$.orders[*].items[*].parts[*].qty", "$.o[*].i[*].p[*].q")));
    }

    @Benchmark
    public Object transform() {
        return spec.transform(input);
    }
}
