package com.travel.platform.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight JSON utility for parsing and building JSON strings.
 * No external library dependency. Handles the JSON structures needed by this application.
 *
 * <p>Supports:
 * <ul>
 *   <li>Objects (Map), Arrays (List), Strings, Numbers (Integer/Double), Booleans, null</li>
 *   <li>Nested structures</li>
 *   <li>String escaping</li>
 * </ul>
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    // ==================== JSON Parsing ====================

    /**
     * Parse a JSON string into a Java object (Map, List, String, Number, Boolean, or null).
     *
     * @param json the JSON string
     * @return parsed object
     * @throws IllegalArgumentException if JSON is invalid
     */
    public static Object parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("JSON string is null or empty");
        }
        JsonParser parser = new JsonParser(json.trim());
        Object result = parser.parseValue();
        parser.skipWhitespace();
        if (parser.hasNext()) {
            throw new IllegalArgumentException(
                    "Unexpected trailing characters in JSON at position " + parser.pos);
        }
        return result;
    }

    /**
     * Parse a JSON string into a Map.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object result = parse(json);
        if (!(result instanceof Map)) {
            throw new IllegalArgumentException("JSON is not an object: " + json);
        }
        return (Map<String, Object>) result;
    }

    /**
     * Parse a JSON string into a List.
     */
    @SuppressWarnings("unchecked")
    public static List<Object> parseArray(String json) {
        Object result = parse(json);
        if (!(result instanceof List)) {
            throw new IllegalArgumentException("JSON is not an array: " + json);
        }
        return (List<Object>) result;
    }

    /**
     * Check if a string is valid JSON.
     */
    public static boolean isValidJson(String json) {
        try {
            parse(json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== JSON Serialization ====================

    /**
     * Convert a Java object to JSON string.
     * Supports: Map, List, String, Number, Boolean, null.
     */
    public static String toJson(Object obj) {
        StringBuilder sb = new StringBuilder();
        writeValue(sb, obj);
        return sb.toString();
    }

    // ==================== Convenience Methods for API Responses ====================

    /**
     * Build a standard API response JSON: {"code": 200, "msg": "...", "data": ...}
     */
    public static String buildApiResponse(int code, String msg, Object data) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"code\":").append(code);
        sb.append(",\"msg\":").append(escapeString(msg));
        sb.append(",\"data\":");
        writeValue(sb, data);
        sb.append("}");
        return sb.toString();
    }

    /**
     * Build a success response (code=200).
     */
    public static String successResponse(String msg, Object data) {
        return buildApiResponse(200, msg, data);
    }

    /**
     * Build an error response.
     */
    public static String errorResponse(int code, String msg) {
        return buildApiResponse(code, msg, null);
    }

    // ==================== Internal Helpers ====================

    @SuppressWarnings("unchecked")
    private static void writeValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String) {
            sb.append(escapeString((String) value));
        } else if (value instanceof Number) {
            sb.append(value.toString());
        } else if (value instanceof Boolean) {
            sb.append(value.toString());
        } else if (value instanceof Map) {
            writeObject(sb, (Map<String, Object>) value);
        } else if (value instanceof List) {
            writeArray(sb, (List<?>) value);
        } else {
            // Fallback: treat as string
            sb.append(escapeString(value.toString()));
        }
    }

    private static void writeObject(StringBuilder sb, Map<String, Object> map) {
        sb.append("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            sb.append(escapeString(entry.getKey()));
            sb.append(":");
            writeValue(sb, entry.getValue());
        }
        sb.append("}");
    }

    private static void writeArray(StringBuilder sb, List<?> list) {
        sb.append("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            writeValue(sb, list.get(i));
        }
        sb.append("]");
    }

    /**
     * Escape a string for JSON output, wrapping with quotes.
     */
    private static String escapeString(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    // ==================== JSON Parser (Recursive Descent) ====================

    private static final class JsonParser {
        private final String json;
        private int pos;

        JsonParser(String json) {
            this.json = json;
            this.pos = 0;
        }

        boolean hasNext() {
            return pos < json.length();
        }

        void skipWhitespace() {
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) {
                pos++;
            }
        }

        char peek() {
            skipWhitespace();
            if (pos >= json.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON at position " + pos);
            }
            return json.charAt(pos);
        }

        char next() {
            skipWhitespace();
            if (pos >= json.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON at position " + pos);
            }
            return json.charAt(pos++);
        }

        Object parseValue() {
            skipWhitespace();
            if (pos >= json.length()) {
                throw new IllegalArgumentException("Unexpected end of JSON");
            }
            char c = json.charAt(pos);
            if (c == '{') {
                return parseObject();
            } else if (c == '[') {
                return parseArray();
            } else if (c == '"') {
                return parseString();
            } else if (c == 't' || c == 'f') {
                return parseBoolean();
            } else if (c == 'n') {
                return parseNull();
            } else {
                return parseNumber();
            }
        }

        Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            expect('{');
            skipWhitespace();
            if (peek() == '}') {
                pos++;
                return map;
            }
            while (true) {
                skipWhitespace();
                String key = parseString();
                skipWhitespace();
                expect(':');
                Object value = parseValue();
                map.put(key, value);
                skipWhitespace();
                if (peek() == '}') {
                    pos++;
                    return map;
                }
                expect(',');
            }
        }

        List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            expect('[');
            skipWhitespace();
            if (peek() == ']') {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWhitespace();
                if (peek() == ']') {
                    pos++;
                    return list;
                }
                expect(',');
            }
        }

        String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < json.length()) {
                char c = json.charAt(pos++);
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    if (pos >= json.length()) {
                        throw new IllegalArgumentException("Unexpected end of JSON in string escape");
                    }
                    char escape = json.charAt(pos++);
                    switch (escape) {
                        case '"':  sb.append('"');  break;
                        case '\\': sb.append('\\'); break;
                        case '/':  sb.append('/');  break;
                        case 'b':  sb.append('\b'); break;
                        case 'f':  sb.append('\f'); break;
                        case 'n':  sb.append('\n'); break;
                        case 'r':  sb.append('\r'); break;
                        case 't':  sb.append('\t'); break;
                        case 'u':
                            if (pos + 4 > json.length()) {
                                throw new IllegalArgumentException(
                                        "Unexpected end of JSON in unicode escape");
                            }
                            String hex = json.substring(pos, pos + 4);
                            pos += 4;
                            sb.append((char) Integer.parseInt(hex, 16));
                            break;
                        default:
                            sb.append(escape);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        Number parseNumber() {
            int start = pos;
            boolean isDouble = false;
            if (pos < json.length() && json.charAt(pos) == '-') {
                pos++;
            }
            while (pos < json.length() && Character.isDigit(json.charAt(pos))) {
                pos++;
            }
            if (pos < json.length() && json.charAt(pos) == '.') {
                isDouble = true;
                pos++;
                while (pos < json.length() && Character.isDigit(json.charAt(pos))) {
                    pos++;
                }
            }
            if (pos < json.length() && (json.charAt(pos) == 'e' || json.charAt(pos) == 'E')) {
                isDouble = true;
                pos++;
                if (pos < json.length() && (json.charAt(pos) == '+' || json.charAt(pos) == '-')) {
                    pos++;
                }
                while (pos < json.length() && Character.isDigit(json.charAt(pos))) {
                    pos++;
                }
            }
            String numStr = json.substring(start, pos);
            try {
                if (isDouble) {
                    return Double.parseDouble(numStr);
                } else {
                    long longVal = Long.parseLong(numStr);
                    if (longVal >= Integer.MIN_VALUE && longVal <= Integer.MAX_VALUE) {
                        return (int) longVal;
                    }
                    return longVal;
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid number: " + numStr, e);
            }
        }

        Boolean parseBoolean() {
            if (json.startsWith("true", pos)) {
                pos += 4;
                return Boolean.TRUE;
            } else if (json.startsWith("false", pos)) {
                pos += 5;
                return Boolean.FALSE;
            }
            throw new IllegalArgumentException("Unexpected token at position " + pos
                    + ", expected boolean");
        }

        Object parseNull() {
            if (json.startsWith("null", pos)) {
                pos += 4;
                return null;
            }
            throw new IllegalArgumentException("Unexpected token at position " + pos
                    + ", expected null");
        }

        void expect(char expected) {
            skipWhitespace();
            if (pos >= json.length() || json.charAt(pos) != expected) {
                throw new IllegalArgumentException(
                        "Expected '" + expected + "' at position " + pos
                                + " but found '" + (pos < json.length() ? json.charAt(pos) : "EOF") + "'");
            }
            pos++;
        }
    }
}
