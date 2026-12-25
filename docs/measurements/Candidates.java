import br.com.sf.json2json.core.transformer.model.MappingSpec;
import br.com.sf.json2json.transformer.CompiledSpec;
import br.com.sf.json2json.transformer.DefaultJsonPathConfiguration;
import br.com.sf.json2json.transformer.JsonTransformer;
import com.jayway.jsonpath.JsonPath;
import java.util.*;
import java.util.function.Supplier;

/** Costs behind the optimisation ideas of docs/improvements.md. Medians, after a warm-up. */
public class Candidates {
    static final JsonTransformer TRANSFORMER = new JsonTransformer();
    static volatile Object sink;

    static double micros(Supplier<Object> work) {
        for (int i = 0; i < 3000; i++) sink = work.get();
        double[] times = new double[301];
        for (int i = 0; i < times.length; i++) {
            long start = System.nanoTime();
            sink = work.get();
            times[i] = (System.nanoTime() - start) / 1e3;
        }
        Arrays.sort(times);
        return times[times.length / 2];
    }

    static String mapping(String source, String target) {
        return "{\"source\":\"" + source + "\",\"target\":\"" + target + "\"}";
    }

    static CompiledSpec compile(String mappings) {
        return TRANSFORMER.compile("{\"mappings\":[" + mappings + "]}");
    }

    public static void main(String[] args) {
        // 1. Compiling on every call, as transform(input, spec) does, against a compiled spec.
        Map<String, Object> order = new LinkedHashMap<>();
        StringJoiner twenty = new StringJoiner(",");
        for (int f = 0; f < 20; f++) {
            order.put("f" + f, f);
            twenty.add(mapping("$.order.f" + f, "$.invoice.f" + f));
        }
        Map<String, Object> input = Map.of("order", order);
        CompiledSpec compiled = compile(twenty.toString());
        MappingSpec model = compiled.getModel();
        System.out.printf(Locale.ROOT, "20 mappings, compiled once: %.1f us%n", micros(() -> compiled.transform(input)));
        System.out.printf(Locale.ROOT, "20 mappings, compiled per call: %.1f us%n",
                micros(() -> TRANSFORMER.transform(input, model)));

        // 2. Compiling the paths of those mappings, which a run still does for definite paths.
        System.out.printf(Locale.ROOT, "compiling their 40 paths: %.1f us%n", micros(() -> {
            Object last = null;
            for (int f = 0; f < 20; f++) {
                JsonPath.compile("$.order.f" + f);
                last = JsonPath.compile("$.invoice.f" + f);
            }
            return last;
        }));

        // 3. A wildcard where every element has the field, against one where the field is null or missing.
        CompiledSpec list = compile(mapping("$.items[*].v", "$.out[*].v"));
        for (String kind : new String[] {"present", "null", "half missing"}) {
            List<Object> items = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", i);
                if (kind.equals("present")) item.put("v", i);
                else if (kind.equals("null")) item.put("v", null);
                else if (i % 2 == 0) item.put("v", i);
                items.add(item);
            }
            Map<String, Object> data = Map.of("items", items);
            System.out.printf(Locale.ROOT, "1000 elements, %s: %.0f us%n", kind, micros(() -> list.transform(data)));
        }
    }
}
