package ru.up.pustobaev.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Минимальный сериализатор/парсер JSON для REST API (без внешних библиотек).
 * Поддерживает объекты, массивы, строки, числа, true/false/null.
 */
public final class JsonUtil {

    private JsonUtil() { }
    private static final int SPACE_ASCII_CODE = 0x20;
    public static String toJson(Object o) {
        StringBuilder sb = new StringBuilder();
        write(sb, o);
        return sb.toString();
    }

    private static void write(StringBuilder sb, Object o) {
        if (o == null) {
            sb.append("null");
        } else if (o instanceof String s) {
            sb.append('"').append(escape(s)).append('"');
        } else if (o instanceof Number || o instanceof Boolean) {
            sb.append(o);
        } else if (o instanceof Map<?, ?> m) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append('"').append(escape(String.valueOf(e.getKey()))).append("\":");
                write(sb, e.getValue());
            }
            sb.append('}');
        } else if (o instanceof List<?> l) {
            sb.append('[');
            for (int i = 0; i < l.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                write(sb, l.get(i));
            }
            sb.append(']');
        } else {
            sb.append('"').append(escape(o.toString())).append('"');
        }
    }

    static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < SPACE_ASCII_CODE) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    /** Разбор JSON-объекта верхнего уровня в Map (значения: String, Long/Double, Boolean, null, Map, List). */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object v = new Parser(json).parseValue();
        if (!(v instanceof Map)) {
            throw new IllegalArgumentException("Ожидался JSON-объект");
        }
        return (Map<String, Object>) v;
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s == null ? "" : s;
        }

        Object parseValue() {
            skipWs();
            if (pos >= s.length()) {
                throw new IllegalArgumentException("Пустой JSON");
            }
            char c = s.charAt(pos);
            Object result;
            if (c == '{') {
                result = parseMap();
            } else if (c == '[') {
                result = parseList();
            } else if (c == '"') {
                result = parseString();
            } else if (s.startsWith("true", pos)) {
                pos += 4;
                result = Boolean.TRUE;
            } else if (s.startsWith("false", pos)) {
                pos += 5;
                result = Boolean.FALSE;
            } else if (s.startsWith("null", pos)) {
                pos += 4;
                result = null;
            } else {
                result = parseNumber();
            }
            return result;
        }

        private Map<String, Object> parseMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            pos++;
            skipWs();
            if (peek() == '}') {
                pos++;
                return m;
            }
            while (true) {
                skipWs();
                String key = parseString();
                skipWs();
                expect(':');
                m.put(key, parseValue());
                skipWs();
                char c = next();
                if (c == '}') {
                    return m;
                }
                if (c != ',') {
                    throw new IllegalArgumentException("Ожидалась ',' или '}' в позиции " + pos);
                }
            }
        }

        private List<Object> parseList() {
            List<Object> l = new java.util.ArrayList<>();
            pos++;
            skipWs();
            if (peek() == ']') {
                pos++;
                return l;
            }
            while (true) {
                l.add(parseValue());
                skipWs();
                char c = next();
                if (c == ']') {
                    return l;
                }
                if (c != ',') {
                    throw new IllegalArgumentException("Ожидалась ',' или ']' в позиции " + pos);
                }
            }
        }

        private String parseString() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') {
                    return sb.toString();
                }
                if (c == '\\') {
                    char e = next();
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                            pos += 4;
                        }
                        default -> sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
        }

        private Number parseNumber() {
            int start = pos;
            while (pos < s.length() && "+-0123456789.eE".indexOf(s.charAt(pos)) >= 0) {
                pos++;
            }
            String num = s.substring(start, pos);
            if (num.isEmpty()) {
                throw new IllegalArgumentException("Некорректный JSON в позиции " + start);
            }
            if (num.contains(".") || num.contains("e") || num.contains("E")) {
                return Double.parseDouble(num);
            }
            return Long.parseLong(num);
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
        }

        private char peek() {
            return pos < s.length() ? s.charAt(pos) : '\0';
        }

        private char next() {
            if (pos >= s.length()) {
                throw new IllegalArgumentException("Неожиданный конец JSON");
            }
            return s.charAt(pos++);
        }

        private void expect(char c) {
            if (next() != c) {
                throw new IllegalArgumentException("Ожидался символ '" + c + "' в позиции " + (pos - 1));
            }
        }
    }
}
