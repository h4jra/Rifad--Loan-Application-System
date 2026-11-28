package rifad.persistence;

import java.util.ArrayList;
import java.util.List;

public final class SqlScript {
    private SqlScript() { }

    /** Splits text into statements at ';' (a ';' inside quotes does not count). */
    public static List<String> split(String script) {
        List<String> result = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            if (c == '\'') inQuote = !inQuote;
            if (c == ';' && !inQuote) {
                addIfNotBlank(result, current);
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        addIfNotBlank(result, current);
        return result;
    }

    private static void addIfNotBlank(List<String> list, StringBuilder sb) {
        String s = sb.toString().trim();
        if (!s.isEmpty()) list.add(s);
    }

    /** Puts a value into SQL text: strings are quoted (and ' doubled), numbers and NULL are not. */
    public static String literal(Object value) {
        if (value == null) return "NULL";
        if (value instanceof Number) return ResultTable.format(value);
        return "'" + value.toString().replace("'", "''") + "'";
    }
}
