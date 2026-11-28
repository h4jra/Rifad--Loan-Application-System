package rifad.persistence;

import java.io.File;

import rifad.persistence.mockdb.MockConnection;
import rifad.persistence.mockdb.MockDatabase;

/** Option "Oracle". By default it talks to the mock Oracle XE server; the second constructor uses real JDBC. */
public class OracleHandler extends SqlPersistenceHandler {
    public static final String URL = "jdbc:oracle:thin:@localhost:1521:XE";      // as on slide 11
    private final String description;

    /** Mock server: data kept in rifad_data/oracle_mock.db */
    public OracleHandler(File folder) {
        this(mockFactory(new File(folder, "oracle_mock.db")), "Mock Oracle XE server (" + URL + ")");
    }

    /** Real server (needs the Oracle JDBC driver ojdbc.jar on the build path). */
    public OracleHandler(String url, String username, String password) {
        this(realFactory(url, username, password), "Oracle server " + url);
    }

    private OracleHandler(ConnectionFactory factory, String description) {
        super(factory);
        this.description = description;
    }

    private static ConnectionFactory mockFactory(File file) {
        final MockDatabase db = MockDatabase.openOrCreate(file);
        return user -> new MockConnection(db, user);
    }

    private static ConnectionFactory realFactory(String url, String username, String password) {
        return user -> new JdbcConnection("oracle.jdbc.driver.OracleDriver", url, username, password);
    }

    @Override public String getName()        { return "Oracle"; }
    @Override public String getDescription() { return description; }

    @Override
    protected String sqlType(Schema.Column c) {
        switch (c.type) {
            case TEXT: return "VARCHAR2(" + c.length + ")";
            case INT:  return "NUMBER(10)";
            default:   return "NUMBER(18,2)";
        }
    }
}
