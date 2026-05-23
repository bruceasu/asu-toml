package me.asu.toml;

import java.io.*;
import java.nio.charset.StandardCharsets;

public class Toml extends Section {
    private static final long serialVersionUID = 1L;

    public void load(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            load(in);
        }
    }

    public void load(InputStream input) throws IOException {
        load(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    public void load(Reader reader) throws IOException {
        new Parser().parse(reader, this);
    }

    public void store(File file) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            store(out);
        }
    }

    public void store(OutputStream output) throws IOException {
        store(new OutputStreamWriter(output, StandardCharsets.UTF_8));
    }

    public void store(Writer writer) throws IOException {
        new Formatter().format(this, writer);
    }
}
