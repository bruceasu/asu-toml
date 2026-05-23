package me.asu.toml;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Section extends LinkedHashMap<String, Object> {
    private static final long serialVersionUID = 1L;

    public String fetch(String key) {
        Object val = get(key);
        return val == null ? null : val.toString();
    }

    public String fetch(String key, String defaultValue) {
        String val = fetch(key);
        return val == null ? defaultValue : val;
    }

    public Long fetchLong(String key) {
        Object val = get(key);
        if (val instanceof Number) return ((Number) val).longValue();
        if (val instanceof String) {
            try {
                return Long.parseLong((String) val);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    public Integer fetchInt(String key) {
        Long l = fetchLong(key);
        return l == null ? null : l.intValue();
    }

    public Double fetchDouble(String key) {
        Object val = get(key);
        if (val instanceof Number) return ((Number) val).doubleValue();
        if (val instanceof String) {
            try {
                return Double.parseDouble((String) val);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    public Boolean fetchBoolean(String key) {
        Object val = get(key);
        if (val instanceof Boolean) return (Boolean) val;
        if (val instanceof String) return Boolean.parseBoolean((String) val);
        return null;
    }

    public OffsetDateTime fetchOffsetDateTime(String key) {
        Object val = get(key);
        if (val instanceof OffsetDateTime) return (OffsetDateTime) val;
        return null;
    }

    public LocalDateTime fetchLocalDateTime(String key) {
        Object val = get(key);
        if (val instanceof LocalDateTime) return (LocalDateTime) val;
        return null;
    }

    public LocalDate fetchLocalDate(String key) {
        Object val = get(key);
        if (val instanceof LocalDate) return (LocalDate) val;
        return null;
    }

    public LocalTime fetchLocalTime(String key) {
        Object val = get(key);
        if (val instanceof LocalTime) return (LocalTime) val;
        return null;
    }

    @SuppressWarnings("unchecked")
    public List<Object> fetchArray(String key) {
        Object val = get(key);
        if (val instanceof List) return (List<Object>) val;
        return null;
    }

    @SuppressWarnings("unchecked")
    public Section fetchSection(String name) {
        Object val = get(name);
        if (val instanceof Section) return (Section) val;
        if (val instanceof Map) {
            Section s = new Section();
            s.putAll((Map<String, Object>) val);
            put(name, s);
            return s;
        }
        Section s = new Section();
        put(name, s);
        return s;
    }
}
