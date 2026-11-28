package rifad.persistence.mockdb;

import java.sql.SQLException;

import rifad.persistence.DbConnection;
import rifad.persistence.SqlResult;

/** A connection to the mock database, opened for one database user. */
public class MockConnection implements DbConnection {
    private final MockDatabase database;
    private final String user;

    public MockConnection(MockDatabase database, String user) {
        this.database = database;
        this.user = user;
    }

    @Override
    public SqlResult execute(String sql) throws SQLException {
        return database.execute(sql, user);
    }

    @Override
    public void close() { }
}
