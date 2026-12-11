package config;

import java.math.BigInteger;
import java.util.List;
import java.util.StringJoiner;

/** Записывает числа, строки и последовательности в поточном стиле YAML. */
final class Yaml {
    private static final int BOM = 0xFEFF;
    private static final int NONCHARACTER_FFFE = 0xFFFE;
    private static final int NONCHARACTER_FFFF = 0xFFFF;

    private Yaml() {
    }

    static String render(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof BigInteger number) {
            return number.toString();
        }
        if (value instanceof String string) {
            var quoted = new StringBuilder("\"");
            string.codePoints().forEach(codePoint -> appendQuoted(quoted, codePoint));
            return quoted.append('"').toString();
        }
        if (value instanceof List<?> list) {
            var sequence = new StringJoiner(", ", "[", "]");
            list.forEach(element -> sequence.add(render(element)));
            return sequence.toString();
        }
        throw new IllegalArgumentException("Тип значения не поддерживается");
    }

    private static void appendQuoted(StringBuilder result, int codePoint) {
        switch (codePoint) {
            case '"' -> result.append("\\\"");
            case '\\' -> result.append("\\\\");
            case '\n' -> result.append("\\n");
            case '\r' -> result.append("\\r");
            case '\t' -> result.append("\\t");
            default -> appendCodePoint(result, codePoint);
        }
    }

    private static void appendCodePoint(StringBuilder result, int codePoint) {
        if (Character.isISOControl(codePoint) || codePoint == BOM || isSpecialSeparator(codePoint)
                || codePoint == NONCHARACTER_FFFE || codePoint == NONCHARACTER_FFFF) {
            result.append(String.format("\\u%04x", codePoint));
        } else {
            result.appendCodePoint(codePoint);
        }
    }

    private static boolean isSpecialSeparator(int codePoint) {
        int type = Character.getType(codePoint);
        return type == Character.LINE_SEPARATOR || type == Character.PARAGRAPH_SEPARATOR;
    }
}
