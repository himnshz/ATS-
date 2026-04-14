package server;

import java.util.*;

/**
 * Lightweight JSON parser and builder.
 * 
 * Handles the request/response JSON structures without external
 * dependencies. Supports strings, numbers, booleans, arrays, and
 * nested objects.
 */
public class SimpleJsonParser {

    // ═══════════════════════════════════════════════════════════
    //  JSON PARSING
    // ═══════════════════════════════════════════════════════════

    private String json;
    private int pos;

    /**
     * Parses a JSON string into a nested Map/List structure.
     *
     * @param jsonString The JSON input string.
     * @return A Map (for objects) or List (for arrays) or String/Number/Boolean.
     */
    public Object parse(String jsonString) {
        this.json = jsonString.trim();
        this.pos = 0;
        return parseValue();
    }

    private Object parseValue() {
        skipWhitespace();
        if (pos >= json.length()) return null;

        char ch = json.charAt(pos);

        if (ch == '{') return parseObject();
        if (ch == '[') return parseArray();
        if (ch == '"') return parseString();
        if (ch == 't' || ch == 'f') return parseBoolean();
        if (ch == 'n') return parseNull();
        if (ch == '-' || Character.isDigit(ch)) return parseNumber();

        throw new RuntimeException("Unexpected character '" + ch + "' at position " + pos);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseObject() {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++; // skip '{'
        skipWhitespace();

        if (pos < json.length() && json.charAt(pos) == '}') {
            pos++;
            return map;
        }

        while (pos < json.length()) {
            skipWhitespace();
            String key = parseString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            Object value = parseValue();
            map.put(key, value);
            skipWhitespace();

            if (pos < json.length() && json.charAt(pos) == ',') {
                pos++;
            } else {
                break;
            }
        }

        skipWhitespace();
        expect('}');
        return map;
    }

    @SuppressWarnings("unchecked")
    private List<Object> parseArray() {
        List<Object> list = new ArrayList<>();
        pos++; // skip '['
        skipWhitespace();

        if (pos < json.length() && json.charAt(pos) == ']') {
            pos++;
            return list;
        }

        while (pos < json.length()) {
            skipWhitespace();
            list.add(parseValue());
            skipWhitespace();

            if (pos < json.length() && json.charAt(pos) == ',') {
                pos++;
            } else {
                break;
            }
        }

        skipWhitespace();
        expect(']');
        return list;
    }

    private String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();

        while (pos < json.length()) {
            char ch = json.charAt(pos);
            if (ch == '\\') {
                pos++;
                if (pos < json.length()) {
                    char escaped = json.charAt(pos);
                    switch (escaped) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            String hex = json.substring(pos + 1, pos + 5);
                            sb.append((char) Integer.parseInt(hex, 16));
                            pos += 4;
                            break;
                        default: sb.append(escaped); break;
                    }
                }
            } else if (ch == '"') {
                pos++;
                return sb.toString();
            } else {
                sb.append(ch);
            }
            pos++;
        }

        throw new RuntimeException("Unterminated string");
    }

    private Number parseNumber() {
        int start = pos;
        if (json.charAt(pos) == '-') pos++;
        while (pos < json.length() && Character.isDigit(json.charAt(pos))) pos++;

        boolean isDouble = false;
        if (pos < json.length() && json.charAt(pos) == '.') {
            isDouble = true;
            pos++;
            while (pos < json.length() && Character.isDigit(json.charAt(pos))) pos++;
        }

        if (pos < json.length() && (json.charAt(pos) == 'e' || json.charAt(pos) == 'E')) {
            isDouble = true;
            pos++;
            if (pos < json.length() && (json.charAt(pos) == '+' || json.charAt(pos) == '-')) pos++;
            while (pos < json.length() && Character.isDigit(json.charAt(pos))) pos++;
        }

        String numStr = json.substring(start, pos);
        return isDouble ? Double.parseDouble(numStr) : Long.parseLong(numStr);
    }

    private Boolean parseBoolean() {
        if (json.startsWith("true", pos)) {
            pos += 4;
            return Boolean.TRUE;
        }
        if (json.startsWith("false", pos)) {
            pos += 5;
            return Boolean.FALSE;
        }
        throw new RuntimeException("Invalid boolean at position " + pos);
    }

    private Object parseNull() {
        if (json.startsWith("null", pos)) {
            pos += 4;
            return null;
        }
        throw new RuntimeException("Invalid null at position " + pos);
    }

    private void skipWhitespace() {
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
            pos++;
        }
    }

    private void expect(char ch) {
        if (pos >= json.length() || json.charAt(pos) != ch) {
            throw new RuntimeException("Expected '" + ch + "' at position " + pos 
                + " but got '" + (pos < json.length() ? json.charAt(pos) : "EOF") + "'");
        }
        pos++;
    }

    // ═══════════════════════════════════════════════════════════
    //  JSON BUILDING (Static Methods)
    // ═══════════════════════════════════════════════════════════

    /**
     * Converts a Map to a JSON string.
     */
    @SuppressWarnings("unchecked")
    public static String toJson(Object obj) {
        if (obj == null) return "null";

        if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append("\"").append(escapeString(entry.getKey())).append("\":");
                sb.append(toJson(entry.getValue()));
            }
            sb.append("}");
            return sb.toString();
        }

        if (obj instanceof List) {
            List<Object> list = (List<Object>) obj;
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : list) {
                if (!first) sb.append(",");
                first = false;
                sb.append(toJson(item));
            }
            sb.append("]");
            return sb.toString();
        }

        if (obj instanceof String) {
            return "\"" + escapeString((String) obj) + "\"";
        }

        if (obj instanceof Number || obj instanceof Boolean) {
            return obj.toString();
        }

        return "\"" + escapeString(obj.toString()) + "\"";
    }

    /**
     * Escapes special characters in a JSON string.
     */
    public static String escapeString(String str) {
        if (str == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char ch = str.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * Convenience: Creates a new ordered map builder.
     */
    public static MapBuilder object() {
        return new MapBuilder();
    }

    /**
     * Fluent builder for JSON objects.
     */
    public static class MapBuilder {
        private final Map<String, Object> map = new LinkedHashMap<>();

        public MapBuilder put(String key, Object value) {
            map.put(key, value);
            return this;
        }

        public Map<String, Object> build() {
            return map;
        }

        public String toJson() {
            return SimpleJsonParser.toJson(map);
        }
    }
}
