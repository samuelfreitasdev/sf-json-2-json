package br.com.sf.json2json.benchmarks;

import br.com.sf.json2json.core.transformer.model.MappingSpec;
import br.com.sf.json2json.transformer.CompiledSpec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Setup;

/** 20 definite mappings: compiling on every call, as {@code transform(input, spec)} does, or once. */
public class CompilationBenchmark extends BenchmarkSettings {
    private CompiledSpec compiled;
    private MappingSpec model;
    private Map<String, Object> input;

    @Setup
    public void setUp() {
        Map<String, Object> order = new LinkedHashMap<>();
        List<String> mappings = new ArrayList<>();
        for (int f = 0; f < 20; f++) {
            order.put("f" + f, f);
            mappings.add(Specs.mapping("$.order.f" + f, "$.invoice.f" + f));
        }
        input = Map.of("order", order);
        compiled = Specs.compile(mappings);
        model = compiled.getModel();
    }

    @Benchmark
    public Object compiledOnce() {
        return compiled.transform(input);
    }

    @Benchmark
    public Object compiledPerCall() {
        return Specs.TRANSFORMER.transform(input, model);
    }
}
