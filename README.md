# asu-toml

A lightweight, robust, and fully compliant TOML 1.0.0 parser and formatter for Java 8+.

## Features

- **TOML 1.0.0 Compliant**: Full support for the complete specification.
- **Java 8 Date/Time**: Native support for `OffsetDateTime`, `LocalDateTime`, `LocalDate`, and `LocalTime`.
- **Complex Structures**: Handles nested tables, dotted keys, inline tables, and arrays of tables.
- **Ordered Preservation**: Uses `LinkedHashMap` internally to preserve the order of keys as they appear in the file.
- **Flexible API**: Easy-to-use `fetch` methods for type-safe value retrieval.

## Installation

Add this to your `pom.xml`:

```xml
<dependency>
    <groupId>me.asu</groupId>
    <artifactId>toml</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

## Usage

### Loading and Reading TOML

```java
import me.asu.toml.Toml;
import me.asu.toml.Section;
import java.io.File;
import java.time.OffsetDateTime;

public class Example {
    public static void main(String[] args) throws Exception {
        Toml toml = new Toml();
        toml.load(new File("example.toml"));

        // Basic values
        String title = toml.fetch("title");
        Long hex = toml.fetchLong("hex");
        
        // Nested tables
        Section owner = toml.fetchSection("owner");
        String name = owner.fetch("name");
        OffsetDateTime dob = owner.fetchOffsetDateTime("dob");

        // Dotted key navigation
        String server = toml.fetchSection("database").fetchSection("connection").fetch("server");

        // Arrays of Tables
        List<Section> products = (List<Section>) toml.get("products");
        for (Section product : products) {
            System.out.println("Product: " + product.get("name"));
        }
    }
}
```

### Writing TOML

```java
import me.asu.toml.Toml;
import java.io.File;

public class WriteExample {
    public static void main(String[] args) throws Exception {
        Toml toml = new Toml();
        
        toml.put("title", "New Config");
        
        Section user = toml.fetchSection("user");
        user.put("name", "Alice");
        user.put("id", 1001L);
        
        toml.store(new File("output.toml"));
    }
}
```

## License

Apache License 2.0
