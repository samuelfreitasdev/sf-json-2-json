import br.com.sf.json2json.transformer.JsonTransformer;
import br.com.sf.json2json.transformer.SpecValidationException;

/** Behaviour the measurements page states: lists, constants, numbers, null and errors. */
public class Claims {
    static final JsonTransformer TRANSFORMER = new JsonTransformer();

    /** Prints the output, or the failure, of a spec and an input written with ' for ". */
    static void run(String label, String spec, String input) {
        try {
            Object output = TRANSFORMER.compile(spec.replace('\'', '"')).transform(input.replace('\'', '"'));
            System.out.println(label + ": " + output);
        } catch (SpecValidationException e) {
            System.out.println(label + ": " + e.getErrors());
        } catch (Exception e) {
            System.out.println(label + ": " + e.getMessage());
        }
    }

    static String map(String source, String target) {
        return "{'source':'" + source + "','target':'" + target + "'}";
    }

    static String op(String source, String operator, String operand) {
        return "{'source':'" + source + "','target':'" + source + "','operation':{'operator':'" + operator
                + "','operand':" + operand + "}}";
    }

    static String spec(String... mappings) {
        return "{'mappings':[" + String.join(",", mappings) + "]}";
    }

    public static void main(String[] args) {
        String orders = "{'orders':[{'items':[{'sku':'a'},{'sku':'b'}]},{'items':[{'sku':'c'}]}]}";
        run("same wildcards", spec(map("$.orders[*].items[*].sku", "$.lines[*].skus[*]")), orders);
        run("flattened", spec(map("$.orders[*].items[*].sku", "$.allSkus[*]")), orders);
        run("gap", spec(map("$.i[*].sku", "$.l[*].sku"), map("$.i[*].p", "$.l[*].p")),
                "{'i':[{'sku':'a','p':1},{'p':2},{'sku':'c','p':3}]}");
        run("constant listed first", spec("{'target':'$.l[*].unit','constant':'UN'}", map("$.i[*].p", "$.l[*].p")),
                "{'i':[{'p':1},{'p':2}]}");
        run("decimals", spec(op("$.a", "ADD", "0.2"), op("$.b", "MULTIPLY", "0.1"), op("$.c", "DIVIDE", "4")),
                "{'a':0.1,'b':24,'c':30}");
        run("null and missing", spec(map("$.a", "$.a"), map("$.missing", "$.b")), "{'a':null}");
        for (String v : new String[] {"1234567.89", "12345678901234567.89", "1.00000000000000000001",
                "123456789012345678901234567890", "1e400"}) {
            run("copy " + v, spec(map("$.v", "$.v")), "{'v':" + v + "}");
        }
        run("add to 1e400", spec(op("$.v", "ADD", "0.01")), "{'v':1e400}");
        run("two spec errors", spec("{'source':'$.a','target':'$.b','lookup':'no'}",
                "{'source':'$.a','target':'$.c','operation':{'operator':'NOPE'}}"), "{}");
        run("misspelled field", spec("{'source':'$.a','target':'$.b','lokup':'x'}",
                "{'source':'$.a','target':'$.c','operation':{'operator':'NOPE'}}"), "{}");
    }
}
