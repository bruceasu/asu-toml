package me.asu.toml;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Lexer {
    public enum Type {
        LBRACKET, RBRACKET, LBRACE, RBRACE, DOT, COMMA, EQUALS,
        DOUBLE_LBRACKET, DOUBLE_RBRACKET,
        STRING, NUMBER, BOOLEAN, DATE_TIME, BARE_KEY,
        NEWLINE, EOF
    }

    public static class Token {
        public final Type type;
        public final Object value;
        public final int line;

        public Token(Type type, Object value, int line) {
            this.type = type;
            this.value = value;
            this.line = line;
        }

        @Override
        public String toString() {
            return "Token{" + "type=" + type + ", value=" + value + ", line=" + line + '}';
        }
    }

    private final PushbackReader reader;
    private int line = 1;

    public Lexer(Reader reader) {
        this.reader = new PushbackReader(reader, 10);
    }

    private int read() throws IOException {
        return reader.read();
    }

    private void unread(int c) throws IOException {
        if (c != -1) reader.unread(c);
    }

    public Token nextToken() throws IOException {
        int c = read();
        while (c != -1 && (c == ' ' || c == '\t' || c == '\r' || c == '#')) {
            if (c == '#') {
                while (c != -1 && c != '\n') c = read();
                continue;
            }
            c = read();
        }

        if (c == -1) return new Token(Type.EOF, null, line);
        if (c == '\n') {
            int l = line++;
            return new Token(Type.NEWLINE, null, l);
        }

        switch (c) {
            case '[':
                int next = read();
                if (next == '[') return new Token(Type.DOUBLE_LBRACKET, "[[", line);
                unread(next);
                return new Token(Type.LBRACKET, "[", line);
            case ']':
                next = read();
                if (next == ']') return new Token(Type.DOUBLE_RBRACKET, "]]", line);
                unread(next);
                return new Token(Type.RBRACKET, "]", line);
            case '{': return new Token(Type.LBRACE, "{", line);
            case '}': return new Token(Type.RBRACE, "}", line);
            case '.': return new Token(Type.DOT, ".", line);
            case ',': return new Token(Type.COMMA, ",", line);
            case '=': return new Token(Type.EQUALS, "=", line);
            case '"': return scanString(c, false);
            case '\'': return scanString(c, true);
        }

        if (isDigit(c) || c == '-' || c == '+') return scanNumberOrDate(c);
        if (isKeyStart(c)) return scanKeyOrKeyword(c);

        throw new IOException("Unexpected character '" + (char) c + "' at line " + line);
    }

    private boolean isKeyStart(int c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
    }

    private boolean isDigit(int c) {
        return c >= '0' && c <= '9';
    }

    private Token scanString(int quote, boolean literal) throws IOException {
        StringBuilder sb = new StringBuilder();
        int q2 = read();
        int q3 = read();
        boolean multiline = (q2 == quote && q3 == quote);
        if (!multiline) {
            unread(q3);
            unread(q2);
        } else {
            // multiline, ignore first newline
            int first = read();
            if (first != '\n' && first != '\r') unread(first);
            else if (first == '\r') {
                int n = read();
                if (n != '\n') unread(n);
            }
        }

        while (true) {
            int c = read();
            if (c == -1) throw new IOException("Unterminated string at line " + line);
            if (c == '\n') line++;

            if (c == quote) {
                if (multiline) {
                    int c2 = read();
                    int c3 = read();
                    if (c2 == quote && c3 == quote) break;
                    unread(c3);
                    unread(c2);
                } else {
                    break;
                }
            }

            if (!literal && c == '\\') {
                int next = read();
                switch (next) {
                    case 'b': sb.append('\b'); break;
                    case 't': sb.append('\t'); break;
                    case 'n': sb.append('\n'); break;
                    case 'f': sb.append('\f'); break;
                    case 'r': sb.append('\r'); break;
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case 'u': sb.append(scanHex(4)); break;
                    case 'U': sb.append(scanHex(8)); break;
                    case '\n': // line continuation
                    case '\r':
                        if (next == '\r') {
                            int n = read();
                            if (n != '\n') unread(n);
                        }
                        line++;
                        while (true) {
                            int ws = read();
                            if (ws != ' ' && ws != '\t' && ws != '\n' && ws != '\r') {
                                unread(ws);
                                break;
                            }
                            if (ws == '\n') line++;
                            else if (ws == '\r') {
                                int n = read();
                                if (n != '\n') unread(n);
                                line++;
                            }
                        }
                        break;
                    default: throw new IOException("Invalid escape sequence \\" + (char) next + " at line " + line);
                }
            } else {
                sb.append((char) c);
            }
        }
        return new Token(Type.STRING, sb.toString(), line);
    }

    private char scanHex(int len) throws IOException {
        int val = 0;
        for (int i = 0; i < len; i++) {
            int c = read();
            val <<= 4;
            if (c >= '0' && c <= '9') val |= (c - '0');
            else if (c >= 'a' && c <= 'f') val |= (10 + c - 'a');
            else if (c >= 'A' && c <= 'F') val |= (10 + c - 'A');
            else throw new IOException("Invalid hex digit '" + (char) c + "' at line " + line);
        }
        return (char) val;
    }

    private Token scanKeyOrKeyword(int c) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append((char) c);
        while (true) {
            int next = read();
            if (isKeyStart(next)) {
                sb.append((char) next);
            } else {
                unread(next);
                break;
            }
        }
        return new Token(Type.BARE_KEY, sb.toString(), line);
    }

    private Token scanNumberOrDate(int first) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append((char) first);
        while (true) {
            int next = read();
            if (isDigit(next) || next == '-' || next == '+' || next == '.' || next == 'e' || next == 'E' || next == '_' || next == ':' || next == 'T' || next == 't' || next == 'Z' || next == 'z' || (next >= 'a' && next <= 'f') || (next >= 'A' && next <= 'F') || next == 'x' || next == 'o' || next == 'b') {
                sb.append((char) next);
            } else {
                unread(next);
                break;
            }
        }
        String s = sb.toString();
        if (s.contains("-") && (s.indexOf('-') > 0 || s.contains(":") || s.contains("T") || s.contains("t"))) {
            try {
                if (s.contains("T") || s.contains("t") || s.contains(":")) {
                    if (s.endsWith("Z") || s.endsWith("z") || (s.lastIndexOf('+') > 10) || (s.lastIndexOf('-') > 10)) {
                        return new Token(Type.DATE_TIME, OffsetDateTime.parse(s.replace(' ', 'T')), line);
                    } else {
                        return new Token(Type.DATE_TIME, LocalDateTime.parse(s.replace(' ', 'T')), line);
                    }
                } else {
                    return new Token(Type.DATE_TIME, LocalDate.parse(s), line);
                }
            } catch (Exception e) {
                // fall through to see if it's a number (like negative number)
            }
        }

        if (s.contains(":") && !s.contains("-")) {
            try {
                return new Token(Type.DATE_TIME, LocalTime.parse(s), line);
            } catch (Exception e) {}
        }

        try {
            String clean = s.replace("_", "");
            if (clean.startsWith("0x")) return new Token(Type.NUMBER, Long.parseLong(clean.substring(2), 16), line);
            if (clean.startsWith("0o")) return new Token(Type.NUMBER, Long.parseLong(clean.substring(2), 8), line);
            if (clean.startsWith("0b")) return new Token(Type.NUMBER, Long.parseLong(clean.substring(2), 2), line);
            if (clean.contains(".") || clean.contains("e") || clean.contains("E") || clean.equals("inf") || clean.equals("-inf") || clean.equals("+inf") || clean.equals("nan") || clean.equals("-nan") || clean.equals("+nan")) {
                if (clean.equals("+inf")) return new Token(Type.NUMBER, Double.POSITIVE_INFINITY, line);
                if (clean.equals("-inf")) return new Token(Type.NUMBER, Double.NEGATIVE_INFINITY, line);
                return new Token(Type.NUMBER, Double.parseDouble(clean), line);
            }
            return new Token(Type.NUMBER, Long.parseLong(clean), line);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid number or date format: " + s + " at line " + line);
        }
    }
}
