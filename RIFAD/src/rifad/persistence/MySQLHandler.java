package rifad.persistence;

import java.io.File;

import rifad.persistence.mockdb.MockConnection;
import rifad.persistence.mockdb.MockDatabase;

/** Option "MySQL". By default it talks to the mock MySQL server; the second constructor uses real JDBC. */
public class MySQLHandler extends SqlPersistenceHandler {
    public static final String URL = "jdbc:mysql://localhost:3306/rifad";
    private final String description;

    /** Mock server: data kept in rifad_data/mysql_mock.db */
    public MySQLHandler(File folder) {
        this(mockFactory(new File(folder, "mysql_mock.db")), "Mock MySQL server (" + URL + ")");
    }

    /** Real server (needs MySQL Connector/J on the build path). */
    public MySQLHandler(String url, String username, String password) {
        this(realFactory(url, username, password), "MySQL server " + url);
    }

    private MySQLHandler(ConnectionFactory factory, String description) {
        super(factory);
        this.description = description;
    }

    private static ConnectionFactory mockFactory(File file) {
        final MockDatabase db = MockDatabase.openOrCreate(file);
        return user -> new MockConnection(db, user);
    }

    private static ConnectionFactory realFactory(String url, String username, String password) {
        return user -> new JdbcConnection("com.mysql.cj.jdbc.Driver", url, username, password);
    }

    @Override public String getName()        { return "MySQL"; }
    @Override public String getDescription() { return description; }

    @Override
    protected String sqlType(Schema.Column c) {
        switch (c.type) {
            case TEXT: return "VARCHAR(" + c.length + ")";
            case INT:  return "INT";
            default:   return "DOUBLE";
        }
    }
}
