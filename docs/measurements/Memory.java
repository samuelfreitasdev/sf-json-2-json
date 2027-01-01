import br.com.sf.json2json.transformer.JsonTransformer;
import br.com.sf.json2json.transformer.DefaultJsonPathConfiguration;

/**
 * Transforms a list of about the given number of MB, from JSON text to the output's bytes, and
 * prints the sizes and the time. An OutOfMemoryError means the heap is too small for it.
 */
public class Memory {
    public static void main(String[] args) throws Exception {
        int megabytes = Integer.parseInt(args[0]);
        StringBuilder json = new StringBuilder("{\"orders\":[");
        for (int i = 0; json.length() < megabytes * 1_000_000; i++) {
            if (i > 0) json.append(',');
            json.append("{\"id\":\"ORD-").append(i).append("\",\"status\":\"P\",\"customer\":{\"name\":\"Ana Souza\",\"city\":\"Recife\"},\"total\":129.90,\"items\":3,\"note\":\"leave at the front desk\"}");
        }
        String input = json.append("]}").toString();
        json = null;
        var spec = new JsonTransformer().compile("{\"mappings\":["
                + "{\"source\":\"$.orders[*].id\",\"target\":\"$.invoices[*].number\"},"
                + "{\"source\":\"$.orders[*].status\",\"target\":\"$.invoices[*].status\"},"
                + "{\"source\":\"$.orders[*].customer.name\",\"target\":\"$.invoices[*].buyer\"},"
                + "{\"source\":\"$.orders[*].total\",\"target\":\"$.invoices[*].total\"},"
                + "{\"source\":\"$.orders[*].note\",\"target\":\"$.invoices[*].note\"}]}");
        long start = System.nanoTime();
        var output = spec.transform(input);
        byte[] bytes = DefaultJsonPathConfiguration.INSTANCE.objectMapperDefault().writeValueAsBytes(output);
        System.out.printf("ok in=%d out=%d ms=%d%n", input.length(), bytes.length, (System.nanoTime() - start) / 1_000_000);
    }
}
