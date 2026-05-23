package me.asu.toml;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.StringReader;
import java.time.*;
import java.util.List;

public class TomlSpecTest {

    @Test
    public void testStrings() throws Exception {
        String input = "str = \"basic string\"\n" +
                       "literal = 'literal string'\n" +
                       "multi = \"\"\"multi-line\nbasic\"\"\"\n" +
                       "multi_lit = '''multi-line\nliteral'''\n" +
                       "escaped = \"\\u2665\"\n" +
                       "path = 'C:\\Users\\node.js'\n";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        assertEquals("basic string", toml.get("str"));
        assertEquals("literal string", toml.get("literal"));
        assertEquals("multi-line\nbasic", toml.get("multi"));
        assertEquals("multi-line\nliteral", toml.get("multi_lit"));
        assertEquals("♥", toml.get("escaped"));
        assertEquals("C:\\Users\\node.js", toml.get("path"));
    }

    @Test
    public void testNumbers() throws Exception {
        String input = "int = 42\n" +
                       "hex = 0xDEADBEEF\n" +
                       "oct = 0o755\n" +
                       "bin = 0b1101\n" +
                       "float = 3.1415\n" +
                       "exp = 5e+22\n" +
                       "underscore = 1_000_000\n" +
                       "nan = nan\n" +
                       "inf = inf\n";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        assertEquals(Long.valueOf(42), toml.get("int"));
        assertEquals(Long.valueOf(0xDEADBEEFL), toml.get("hex"));
        assertEquals(Long.valueOf(0755), toml.get("oct"));
        assertEquals(Long.valueOf(13), toml.get("bin"));
        assertEquals(Double.valueOf(3.1415), toml.get("float"));
        assertEquals(Double.valueOf(5e22), toml.get("exp"));
        assertEquals(Long.valueOf(1000000), toml.get("underscore"));
        assertTrue(Double.isNaN((Double) toml.get("nan")));
        assertEquals(Double.valueOf(Double.POSITIVE_INFINITY), toml.get("inf"));
    }

    @Test
    public void testDateTime() throws Exception {
        String input = "odt = 1979-05-27T07:32:00Z\n" +
                       "ldt = 1979-05-27T07:32:00\n" +
                       "ld = 1979-05-27\n" +
                       "lt = 07:32:00\n";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        assertEquals(OffsetDateTime.parse("1979-05-27T07:32:00Z"), toml.get("odt"));
        assertEquals(LocalDateTime.parse("1979-05-27T07:32:00"), toml.get("ldt"));
        assertEquals(LocalDate.parse("1979-05-27"), toml.get("ld"));
        assertEquals(LocalTime.parse("07:32:00"), toml.get("lt"));
    }

    @Test
    public void testComplexStructures() throws Exception {
        String input = "[table]\n" +
                       "key = \"value\"\n" +
                       "array = [ 1, 2, 3 ]\n" +
                       "inline = { a = 1, b = 2 }\n" +
                       "\n" +
                       "[[products]]\n" +
                       "name = \"Hammer\"\n" +
                       "sku = 738594937\n" +
                       "\n" +
                       "[[products]]\n" +
                       "name = \"Nail\"\n" +
                       "sku = 284758393\n" +
                       "color = \"gray\"\n";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        Section table = toml.fetchSection("table");
        assertEquals("value", table.get("key"));
        assertEquals(3, ((List) table.get("array")).size());
        assertEquals(Long.valueOf(1), ((Section) table.get("inline")).get("a"));

        List<Section> products = (List<Section>) toml.get("products");
        assertEquals(2, products.size());
        assertEquals("Hammer", products.get(0).get("name"));
        assertEquals("Nail", products.get(1).get("name"));
        assertEquals("gray", products.get(1).get("color"));
    }

    @Test
    public void testDottedKeys() throws Exception {
        String input = "a.b.c = 1\n" +
                       "[d.e.f]\n" +
                       "g = 2\n";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        assertEquals(Long.valueOf(1), toml.fetchSection("a").fetchSection("b").get("c"));
        assertEquals(Long.valueOf(2), toml.fetchSection("d").fetchSection("e").fetchSection("f").get("g"));
    }
}
