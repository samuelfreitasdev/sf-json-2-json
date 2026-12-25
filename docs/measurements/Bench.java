import br.com.sf.json2json.transformer.CompiledSpec;
import br.com.sf.json2json.transformer.JsonTransformer;
import java.util.*;

/** Median time of one transform: 60 warm-up runs, then 41 timed runs. */
public class Bench {
    static final JsonTransformer TRANSFORMER = new JsonTransformer();

    static String mapping(String source, String target) {
        return "{\"source\":\"" + source + "\",\"target\":\"" + target + "\"}";
    }

    static double median(CompiledSpec spec, Object input) {
        for (int i = 0; i < 60; i++) spec.transform(input);
        double[] millis = new double[41];
        for (int i = 0; i < millis.length; i++) {
            long start = System.nanoTime();
            spec.transform(input);
            millis[i] = (System.nanoTime() - start) / 1e6;
        }
        Arrays.sort(millis);
        return millis[millis.length / 2];
    }

    /** 50 orders x 20 items x 5 parts, two mappings with three wildcards each. */
    static double largeDeep() {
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
        String mappings = mapping("$.orders[*].items[*].parts[*].sku", "$.o[*].i[*].p[*].s") + ","
                + mapping("$.orders[*].items[*].parts[*].qty", "$.o[*].i[*].p[*].q");
        return median(TRANSFORMER.compile("{\"mappings\":[" + mappings + "]}"), Map.of("orders", orders));
    }

    /** Two items with `count` fields, one wildcard mapping per field. */
    static double smallMany(int count) {
        Map<String, Object> item = new LinkedHashMap<>();
        StringJoiner mappings = new StringJoiner(",");
        for (int f = 0; f < count; f++) {
            item.put("f" + f, f);
            mappings.add(mapping("$.items[*].f" + f, "$.out[*].f" + f));
        }
        return median(TRANSFORMER.compile("{\"mappings\":[" + mappings + "]}"), Map.of("items", List.of(item, item)));
    }

    public static void main(String[] args) {
        System.out.printf(Locale.ROOT, "large-deep %.3f", largeDeep());
        for (int n : new int[] {10, 40, 150, 300, 600}) {
            System.out.printf(Locale.ROOT, " | small-%d %.3f", n, smallMany(n));
        }
        System.out.println(" (ms)");
    }
}
