package rifad.persistence;

/** Outcome of one statement: either a table of rows (SELECT) or a count of affected rows. */
public class SqlResult {
    private final ResultTable table;
    private final int updateCount;
    private final String message;

    private SqlResult(ResultTable table, int updateCount, String message) {
        this.table = table;
        this.updateCount = updateCount;
        this.message = message;
    }

    public static SqlResult ofTable(ResultTable table)       { return new SqlResult(table, 0, null); }
    public static SqlResult ofCount(int count)               { return new SqlResult(null, count, null); }
    public static SqlResult ofMessage(String message)        { return new SqlResult(null, 0, message); }

    public ResultTable getTable() { return table; }
    public int getUpdateCount()   { return updateCount; }

    /** Text shown in the console, similar to what MySQL / SQL*Plus print. */
    public String toText() {
        if (table != null) return table.toText();
        if (message != null) return message;
        return "OK, " + updateCount + (updateCount == 1 ? " row" : " rows") + " affected";
    }
}
