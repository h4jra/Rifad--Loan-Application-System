package rifad.persistence;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The rows returned by a SELECT (the role of java.sql.ResultSet, already read into memory). */
public class ResultTable {
    private final List<String> columns;
    private final List<List<Object>> rows = new ArrayList<List<Object>>();

    public ResultTable(List<String> columns) { this.columns = columns; }

    public void addRow(List<Object> row)        { rows.add(row); }
    public List<String> getColumns()            { return columns; }
    public List<List<Object>> getRows()         { return rows; }
    public int size()                           { return rows.size(); }

    /** Each row as column-name (lower case) -> value; this is what the persistence handlers read. */
    public List<Map<String, Object>> asMaps() {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (List<Object> row : rows) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            for (int i = 0; i < columns.size(); i++) {
                m.put(columns.get(i).toLowerCase(), row.get(i));
            }
            result.add(m);
        }
        return result;
    }

    public static String format(Object value) {
        if (value == null) return "NULL";
        if (value instanceof Double || value instanceof Float || value instanceof BigDecimal) {
            return new BigDecimal(value.toString()).stripTrailingZeros().toPlainString();
        }
        return value.toString();
    }

    public String toText() {
        int[] width = new int[columns.size()];
        for (int i = 0; i < width.length; i++) width[i] = columns.get(i).length();
        for (List<Object> row : rows) {
            for (int i = 0; i < width.length; i++) width[i] = Math.max(width[i], format(row.get(i)).length());
        }
        StringBuilder line = new StringBuilder("+");
        for (int w : width) line.append(repeat('-', w + 2)).append('+');
        StringBuilder sb = new StringBuilder();
        sb.append(line).append('\n').append(rowText(columns, width)).append('\n').append(line).append('\n');
        for (List<Object> row : rows) {
            List<String> cells = new ArrayList<String>();
            for (Object o : row) cells.add(format(o));
            sb.append(rowText(cells, width)).append('\n');
        }
        sb.append(line).append('\n');
        sb.append(rows.size()).append(rows.size() == 1 ? " row in set" : " rows in set");
        return sb.toString();
    }

    private static String rowText(List<String> cells, int[] width) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < width.length; i++) {
            String c = cells.get(i);
            sb.append(' ').append(c).append(repeat(' ', width[i] - c.length())).append(" |");
        }
        return sb.toString();
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(c);
        return sb.toString();
    }
}
