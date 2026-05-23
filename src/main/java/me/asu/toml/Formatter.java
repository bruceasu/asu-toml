package me.asu.toml;

import java.io.IOException;
import java.io.Writer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class Formatter {
    public void format(Section root, Writer writer) throws IOException {
        formatSection(root, writer, "");
    }

    private void formatSection(Section section, Writer writer, String prefix) throws IOException {
        // First pass: non-table values
        for (Map.Entry<String, Object> entry : section.entrySet()) {
            Object value = entry.getValue();
            if (!(value instanceof Section) && !(isListOfSections(value))) {
                writer.write(formatKey(entry.getKey()) + " = " + formatValue(value) + "\n");
            }
        }

        // Second pass: tables and arrays of tables
        for (Map.Entry<String, Object> entry : section.entrySet()) {
            Object value = entry.getValue();
            String key = entry.getKey();
            String nextPrefix = prefix.isEmpty() ? key : prefix + "." + key;

            if (value instanceof Section) {
                writer.write("\n[" + nextPrefix + "]\n");
                formatSection((Section) value, writer, nextPrefix);
            } else if (isListOfSections(value)) {
                List<Section> list = (List<Section>) value;
                for (Section s : list) {
                    writer.write("\n[[" + nextPrefix + "]]\n");
                    formatSection(s, writer, nextPrefix);
                }
            }
        }
    }

    private boolean isListOfSections(Object value) {
        if (!(value instanceof List)) return false;
        List<?> list = (List<?>) value;
        return !list.isEmpty() && list.get(0) instanceof Section;
    }

    private String formatKey(String key) {
        if (key.matches("^[a-zA-Z0-9_-]+$")) return key;
        return "\"" + escapeString(key) + "\"";
    }

    private String formatValue(Object value) {
        if (value == null) return "null"; // TOML doesn't support null, but we'll handle it
        if (value instanceof String) return "\"" + escapeString((String) value) + "\"";
        if (value instanceof Boolean) return value.toString();
        if (value instanceof Long || value instanceof Integer) return value.toString();
        if (value instanceof Double || value instanceof Float) {
            double d = ((Number) value).doubleValue();
            if (Double.isNaN(d)) return "nan";
            if (Double.isInfinite(d)) return d > 0 ? "inf" : "-inf";
            return value.toString();
        }
        if (value instanceof OffsetDateTime) return ((OffsetDateTime) value).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        if (value instanceof LocalDateTime) return ((LocalDateTime) value).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        if (value instanceof LocalDate) return ((LocalDate) value).format(DateTimeFormatter.ISO_LOCAL_DATE);
        if (value instanceof LocalTime) return ((LocalTime) value).format(DateTimeFormatter.ISO_LOCAL_TIME);
        if (value instanceof List) {
            StringBuilder sb = new StringBuilder("[");
            List<?> list = (List<?>) value;
            for (int i = 0; i < list.size(); i++) {
                sb.append(formatValue(list.get(i)));
                if (i < list.size() - 1) sb.append(", ");
            }
            sb.append("]");
            return sb.toString();
        }
        if (value instanceof Map) {
            // Inline table
            StringBuilder sb = new StringBuilder("{ ");
            Map<String, Object> map = (Map<String, Object>) value;
            int i = 0;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                sb.append(formatKey(entry.getKey())).append(" = ").append(formatValue(entry.getValue()));
                if (++i < map.size()) sb.append(", ");
            }
            sb.append(" }");
            return sb.toString();
        }
        return "\"" + escapeString(value.toString()) + "\"";
    }

    private String escapeString(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20 || c == 0x7f) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
