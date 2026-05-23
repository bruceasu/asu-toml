package me.asu.toml;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Parser {
    private Lexer lexer;
    private Lexer.Token lookahead;

    public void parse(Reader reader, Section root) throws IOException {
        lexer = new Lexer(reader);
        lookahead = lexer.nextToken();
        Section currentSection = root;

        while (lookahead.type != Lexer.Type.EOF) {
            if (lookahead.type == Lexer.Type.NEWLINE) {
                nextToken();
                continue;
            }

            if (lookahead.type == Lexer.Type.LBRACKET) {
                nextToken();
                List<String> key = parseKey();
                expect(Lexer.Type.RBRACKET);
                currentSection = navigateToSection(root, key, false);
            } else if (lookahead.type == Lexer.Type.DOUBLE_LBRACKET) {
                nextToken();
                List<String> key = parseKey();
                expect(Lexer.Type.DOUBLE_RBRACKET);
                currentSection = navigateToSection(root, key, true);
            } else {
                parseKeyVal(currentSection);
            }
        }
    }

    private void parseKeyVal(Section section) throws IOException {
        List<String> key = parseKey();
        expect(Lexer.Type.EQUALS);
        Object value = parseValue();

        // Handle dotted keys
        Section current = section;
        for (int i = 0; i < key.size() - 1; i++) {
            current = current.fetchSection(key.get(i));
        }
        current.put(key.get(key.size() - 1), value);
    }

    private List<String> parseKey() throws IOException {
        List<String> keys = new ArrayList<>();
        keys.add(parseSingleKey());
        while (lookahead.type == Lexer.Type.DOT) {
            nextToken();
            keys.add(parseSingleKey());
        }
        return keys;
    }

    private String parseSingleKey() throws IOException {
        if (lookahead.type == Lexer.Type.BARE_KEY || lookahead.type == Lexer.Type.STRING || lookahead.type == Lexer.Type.NUMBER) {
            String val = lookahead.value.toString();
            nextToken();
            return val;
        }
        throw new IOException("Expected key at line " + lookahead.line + ", but got " + lookahead.type);
    }

    private Object parseValue() throws IOException {
        Lexer.Token t = lookahead;
        switch (t.type) {
            case STRING:
            case NUMBER:
            case BOOLEAN:
            case DATE_TIME:
                nextToken();
                return t.value;
            case BARE_KEY:
                String s = t.value.toString();
                nextToken();
                if (s.equals("true")) return true;
                if (s.equals("false")) return false;
                if (s.equals("inf")) return Double.POSITIVE_INFINITY;
                if (s.equals("nan")) return Double.NaN;
                throw new IOException("Unexpected bare key as value: " + s + " at line " + t.line);
            case LBRACKET:
                return parseArray();
            case LBRACE:
                return parseInlineTable();
            default:
                throw new IOException("Unexpected token for value: " + t.type + " at line " + t.line);
        }
    }

    private List<Object> parseArray() throws IOException {
        nextToken(); // [
        List<Object> array = new ArrayList<>();
        while (lookahead.type != Lexer.Type.RBRACKET && lookahead.type != Lexer.Type.EOF) {
            if (lookahead.type == Lexer.Type.NEWLINE) {
                nextToken();
                continue;
            }
            array.add(parseValue());
            if (lookahead.type == Lexer.Type.COMMA) {
                nextToken();
            } else if (lookahead.type != Lexer.Type.RBRACKET) {
                // optional comma
            }
        }
        expect(Lexer.Type.RBRACKET);
        return array;
    }

    private Section parseInlineTable() throws IOException {
        nextToken(); // {
        Section section = new Section();
        while (lookahead.type != Lexer.Type.RBRACE && lookahead.type != Lexer.Type.EOF) {
            parseKeyVal(section);
            if (lookahead.type == Lexer.Type.COMMA) {
                nextToken();
            }
        }
        expect(Lexer.Type.RBRACE);
        return section;
    }

    private Section navigateToSection(Section root, List<String> key, boolean isArrayOfTables) {
        Section current = root;
        for (int i = 0; i < key.size(); i++) {
            String part = key.get(i);
            if (i == key.size() - 1 && isArrayOfTables) {
                Object val = current.get(part);
                List<Section> list;
                if (val instanceof List) {
                    list = (List<Section>) val;
                } else {
                    list = new ArrayList<>();
                    current.put(part, list);
                }
                Section newTable = new Section();
                list.add(newTable);
                return newTable;
            } else {
                current = current.fetchSection(part);
            }
        }
        return current;
    }

    private void nextToken() throws IOException {
        lookahead = lexer.nextToken();
    }

    private void expect(Lexer.Type type) throws IOException {
        if (lookahead.type == type) {
            nextToken();
        } else {
            throw new IOException("Expected " + type + " but got " + lookahead.type + " at line " + lookahead.line);
        }
    }
}
