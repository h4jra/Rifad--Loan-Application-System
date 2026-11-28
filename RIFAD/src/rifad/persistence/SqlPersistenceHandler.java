package rifad.persistence;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Stores the data in a SQL database. The SQL is the same for every vendor except the column types, which each
 * subclass supplies (MySQL: VARCHAR/INT/DOUBLE, Oracle: VARCHAR2/NUMBER).
 */
public abstract class SqlPersistenceHandler extends RowStoreHandler {
    private final ConnectionFactory factory;
    private final DbConnection connection;

    protected SqlPersistenceHandler(ConnectionFactory factory) {
        this.factory = factory;
        try {
            this.connection = factory.open("admin");
            createMissingTables();
        } catch (SQLException e) {
            throw new PersistenceException("Could not connect to " + getName() + ": " + e.getMessage(), e);
        }
    }

    /** Column type text for this vendor, e.g. VARCHAR(20) or VARCHAR2(20). */
    protected abstract String sqlType(Schema.Column column);

    @Override
    public boolean supportsSqlConsole() { return true; }

    @Override
    public DbConnection openSqlConsole(String dbUser) throws SQLException { return factory.open(dbUser); }

    // ---------- DDL: create the tables that do not exist yet

    private void createMissingTables() throws SQLException {
        for (Schema.Table t : Schema.tables()) {
            if (!tableExists(t.name)) connection.executeUpdate(createStatement(t));
        }
    }

    private boolean tableExists(String name) {
        try {
            connection.executeQuery("SELECT COUNT(*) FROM " + name);
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private String createStatement(Schema.Table t) {
        List<String> parts = new ArrayList<String>();
        for (Schema.Column c : t.columns) {
            parts.add(c.name + " " + sqlType(c) + (c.nullable ? "" : " NOT NULL"));
        }
        parts.add("PRIMARY KEY (" + t.key + ")");
        for (Schema.Column c : t.columns) {
            if (c.refTable != null) {
                parts.add("FOREIGN KEY (" + c.name + ") REFERENCES " + c.refTable + " (" + c.refColumn + ")");
            }
        }
        return "CREATE TABLE " + t.name + " (" + String.join(", ", parts) + ")";
    }

    // ---------- DML: the three row operations

    @Override
    protected List<Map<String, Object>> readAll(String table) {
        try {
            return connection.executeQuery("SELECT * FROM " + table).asMaps();
        } catch (SQLException e) {
            throw new PersistenceException("Could not read " + table + ": " + e.getMessage(), e);
        }
    }

    @Override
    protected void write(String table, Map<String, Object> row) {
        Schema.Table def = Schema.table(table);
        try {
            List<String> sets = new ArrayList<String>();
            for (Schema.Column c : def.columns) {
                if (!c.name.equals(def.key)) sets.add(c.name + " = " + SqlScript.literal(row.get(c.name)));
            }
            int updated = connection.executeUpdate("UPDATE " + table + " SET " + String.join(", ", sets)
                    + " WHERE " + def.key + " = " + SqlScript.literal(row.get(def.key)));
            if (updated == 0) {
                List<String> names = new ArrayList<String>();
                List<String> values = new ArrayList<String>();
                for (Schema.Column c : def.columns) {
                    names.add(c.name);
                    values.add(SqlScript.literal(row.get(c.name)));
                }
                connection.executeUpdate("INSERT INTO " + table + " (" + String.join(", ", names)
                        + ") VALUES (" + String.join(", ", values) + ")");
            }
        } catch (SQLException e) {
            throw new PersistenceException("Could not save to " + table + ": " + e.getMessage(), e);
        }
    }

    @Override
    protected void deleteWhere(String table, String column, String value) {
        try {
            connection.executeUpdate("DELETE FROM " + table + " WHERE " + column + " = " + SqlScript.literal(value));
        } catch (SQLException e) {
            throw new PersistenceException("Could not delete from " + table + ": " + e.getMessage(), e);
        }
    }
}
