package com.grocerygo.util;

import java.util.*;

// Minimal JSON encoder/decoder — enough for the REST endpoints in this demo.
// Supports: null, boolean, number, string, list (ArrayList), map (LinkedHashMap).
public final class Json {
    private Json() {}

    public static String encode(Object o) {
        StringBuilder sb = new StringBuilder();
        write(sb, o);
        return sb.toString();
    }
    private static void write(StringBuilder sb, Object o) {
        if (o == null)                  { sb.append("null"); return; }
        if (o instanceof Boolean b)     { sb.append(b); return; }
        if (o instanceof Number n)      { sb.append(n); return; }
        if (o instanceof String s)      { writeString(sb, s); return; }
        if (o instanceof Map<?,?> m) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?,?> e : m.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                writeString(sb, String.valueOf(e.getKey()));
                sb.append(':');
                write(sb, e.getValue());
            }
            sb.append('}');
            return;
        }
        if (o instanceof Iterable<?> it) {
            sb.append('[');
            boolean first = true;
            for (Object v : it) {
                if (!first) sb.append(',');
                first = false;
                write(sb, v);
            }
            sb.append(']');
            return;
        }
        // fallback: treat as string
        writeString(sb, String.valueOf(o));
    }
    private static void writeString(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }

    // ---- parser ----
    public static Object parse(String input) {
        Parser p = new Parser(input);
        Object v = p.value();
        p.skipWs();
        if (p.pos != p.src.length()) throw new IllegalArgumentException("extra input at " + p.pos);
        return v;
    }

    @SuppressWarnings("unchecked")
    public static Map<String,Object> parseObject(String input) {
        Object o = parse(input);
        if (o instanceof Map) return (Map<String,Object>) o;
        throw new IllegalArgumentException("not an object");
    }

    private static class Parser {
        final String src; int pos;
        Parser(String s) { this.src = s; }

        void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }
        Object value() {
            skipWs();
            if (pos >= src.length()) throw new IllegalArgumentException("unexpected eof");
            char c = src.charAt(pos);
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (c == 't' || c == 'f') return bool();
            if (c == 'n') return nullLit();
            return number();
        }
        Map<String,Object> object() {
            expect('{');
            Map<String,Object> m = new LinkedHashMap<>();
            skipWs();
            if (peek() == '}') { pos++; return m; }
            while (true) {
                skipWs();
                String key = string();
                skipWs();
                expect(':');
                Object v = value();
                m.put(key, v);
                skipWs();
                char c = src.charAt(pos++);
                if (c == '}') return m;
                if (c != ',') throw new IllegalArgumentException("expected , or }");
            }
        }
        List<Object> array() {
            expect('[');
            List<Object> a = new ArrayList<>();
            skipWs();
            if (peek() == ']') { pos++; return a; }
            while (true) {
                a.add(value());
                skipWs();
                char c = src.charAt(pos++);
                if (c == ']') return a;
                if (c != ',') throw new IllegalArgumentException("expected , or ]");
            }
        }
        String string() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    char n = src.charAt(pos++);
                    switch (n) {
                        case '"':  sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/':  sb.append('/'); break;
                        case 'b':  sb.append('\b'); break;
                        case 'f':  sb.append('\f'); break;
                        case 'n':  sb.append('\n'); break;
                        case 'r':  sb.append('\r'); break;
                        case 't':  sb.append('\t'); break;
                        case 'u':
                            sb.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16));
                            pos += 4;
                            break;
                        default: throw new IllegalArgumentException("bad escape");
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("unterminated string");
        }
        Object number() {
            int s = pos;
            if (peek() == '-') pos++;
            while (pos < src.length() && "0123456789.eE+-".indexOf(src.charAt(pos)) >= 0) pos++;
            String n = src.substring(s, pos);
            if (n.contains(".") || n.contains("e") || n.contains("E")) return Double.parseDouble(n);
            try { return Long.parseLong(n); } catch (NumberFormatException ignore) { return Double.parseDouble(n); }
        }
        Boolean bool() {
            if (src.startsWith("true", pos))  { pos += 4; return Boolean.TRUE; }
            if (src.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            throw new IllegalArgumentException("bad literal");
        }
        Object nullLit() {
            if (src.startsWith("null", pos)) { pos += 4; return null; }
            throw new IllegalArgumentException("bad literal");
        }
        char peek() { return src.charAt(pos); }
        void expect(char c) {
            if (src.charAt(pos) != c) throw new IllegalArgumentException("expected '" + c + "' at " + pos);
            pos++;
        }
    }
}
