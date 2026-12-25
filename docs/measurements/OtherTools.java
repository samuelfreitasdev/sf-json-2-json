import com.bazaarvoice.jolt.Chainr;
import com.bazaarvoice.jolt.JsonUtils;
import com.schibsted.spt.data.jslt.Parser;
import tools.jackson.databind.json.JsonMapper;

/** The JOLT and JSLT snippets of the article, on the input of the README's example. */
public class OtherTools {
    public static void main(String[] args) {
        String input = "{\"order\":{\"id\":\"ORD-1\",\"items\":[{\"sku\":\"A-1\"},{\"sku\":\"B-2\"}]}}";
        String jolt = "[{\"operation\":\"shift\",\"spec\":{\"order\":{\"items\":{\"*\":{\"sku\":\"invoice.lines[&1].sku\"}}}}}]";
        System.out.println("JOLT: " + JsonUtils.toJsonString(
                Chainr.fromSpec(JsonUtils.jsonToList(jolt)).transform(JsonUtils.jsonToObject(input))));
        System.out.println("JSLT: " + Parser.compileString("{ \"number\": .order.id }")
                .apply(new JsonMapper().readTree(input)));
    }
}
