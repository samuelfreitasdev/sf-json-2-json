package br.com.sf.json2json.benchmarks;

import br.com.sf.json2json.transformer.CompiledSpec;
import br.com.sf.json2json.transformer.JsonTransformer;

/** Builds the specs the benchmarks run. */
final class Specs {
    static final JsonTransformer TRANSFORMER = new JsonTransformer();

    static String mapping(String source, String target) {
        return "{\"source\":\"" + source + "\",\"target\":\"" + target + "\"}";
    }

    static CompiledSpec compile(Iterable<String> mappings) {
        return TRANSFORMER.compile("{\"mappings\":[" + String.join(",", mappings) + "]}");
    }

    private Specs() {}
}
