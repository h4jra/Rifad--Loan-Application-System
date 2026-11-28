package rifad.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * A real JDBC connection, written exactly as on lecture slides 11-12: load the driver, DriverManager.getConnection,
 * Statement, execute, close. Needs the vendor driver jar (Oracle ojdbc / MySQL Connector/J) on the classpath.
 */
public class JdbcConnection implements DbConnection {
    private final Connection con;

    public JdbcConnection(String driverClassName, String url, String username, String password) throws SQLException {
        try {
            Class.forName(driverClassName);                                    // load the driver
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC driver not found: " + driverClassName + " (add the driver jar to the build path)");
        }
        this.con = DriverManager.getConnection(url, username, password);       // establish the connection
    }

    @Override
    public SqlResult execute(String sql) throws SQLException {
        try (Statement st = con.createStatement()) {
            if (st.execute(sql)) {
                try (ResultSet rs = st.getResultSet()) {
                    ResultSetMetaData md = rs.getMetaData();
                    List<String> names = new ArrayList<String>();
                    for (int i = 1; i <= md.getColumnCount(); i++) names.add(md.getColumnLabel(i));
                    ResultTable table = new ResultTable(names);
                    while (rs.next()) {
                        List<Object> row = new ArrayList<Object>();
                        for (int i = 1; i <= names.size(); i++) row.add(rs.getObject(i));
                        table.addRow(row);
                    }
                    return SqlResult.ofTable(table);
                }
            }
            return SqlResult.ofCount(st.getUpdateCount());
        }
    }

    @Override
    public void close() {
        try { con.close(); } catch (SQLException e) { /* nothing more to do */ }
    }
}
