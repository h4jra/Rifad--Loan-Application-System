package rifad.persistence;

import java.sql.SQLException;

/** A session with a database (the role of java.sql.Connection + Statement in the slides). */
public interface DbConnection extends AutoCloseable {

    /** Runs any one SQL statement (like Statement.execute). */
    SqlResult execute(String sql) throws SQLException;

    /** SELECT (like Statement.executeQuery). */
    default ResultTable executeQuery(String sql) throws SQLException {
        SqlResult r = execute(sql);
        if (r.getTable() == null) {
            throw new SQLException("Statement did not return a result set");
        }
        return r.getTable();
    }

    /** INSERT / UPDATE / DELETE / DDL / DCL (like Statement.executeUpdate): returns the rows affected. */
    default int executeUpdate(String sql) throws SQLException {
        SqlResult r = execute(sql);
        if (r.getTable() != null) {
            throw new SQLException("Statement returned a result set, use executeQuery");
        }
        return r.getUpdateCount();
    }

    @Override
    void close();
}
