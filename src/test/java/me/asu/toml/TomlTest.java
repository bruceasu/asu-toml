package me.asu.toml;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.StringReader;
import java.io.StringWriter;

public class TomlTest {

    @Test
    public void testBasicParsing() throws Exception {
        String input = "[owner]\nname = \"John Doe\"\nage = 30\n\n[database]\nserver = \"192.168.1.1\"\nport = 5432\nenabled = true\n\n[database.connection]\ntimeout = 5000";
        Toml toml = new Toml();
        toml.load(new StringReader(input));

        assertEquals("John Doe", toml.fetchSection("owner").fetch("name"));
        assertEquals(Long.valueOf(30), toml.fetchSection("owner").get("age"));
        assertTrue(toml.fetchSection("database").fetchBoolean("enabled"));
        assertEquals(Long.valueOf(5000), toml.fetchSection("database").fetchSection("connection").get("timeout"));
    }

    @Test
    public void testStoreAndReload() throws Exception {
        Toml toml = new Toml();
        toml.fetchSection("user").put("id", 123L);
        toml.fetchSection("user").put("active", true);
        toml.fetchSection("user").put("name", "Alice");

        StringWriter writer = new StringWriter();
        toml.store(writer);

        Toml reloaded = new Toml();
        reloaded.load(new StringReader(writer.toString()));

        assertEquals(Long.valueOf(123), reloaded.fetchSection("user").get("id"));
        assertTrue(reloaded.fetchSection("user").fetchBoolean("active"));
        assertEquals("Alice", reloaded.fetchSection("user").fetch("name"));
    }
}
