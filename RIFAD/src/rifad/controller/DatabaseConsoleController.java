package rifad.controller;

import java.sql.SQLException;

import rifad.persistence.DbConnection;
import rifad.persistence.PersistenceHandler;
import rifad.persistence.SqlResult;

/** Admin tool: runs SQL commands on the database. The GUI talks to this controller, never to the handler. */
public class DatabaseConsoleController {
    private PersistenceHandler persistence;

    public DatabaseConsoleController(PersistenceHandler persistence) {
        this.persistence = persistence;
    }

    public String storageName() {
        return persistence.getName();
    }

    public String storageDescription() {
        return persistence.getDescription();
    }

    public boolean isAvailable() {
        return persistence.supportsSqlConsole();
    }

    /** Runs one command as the given database user; throws SQLException (e.g. "command denied") on failure. */
    public SqlResult run(String dbUser, String sql) throws SQLException {
        try (DbConnection connection = persistence.openSqlConsole(dbUser)) {
            return connection.execute(sql);
        }
    }
}
