package rifad.persistence.mockdb;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rifad.persistence.SqlResult;

/**
 * A mock database server: tables with rows that live in memory and are saved to one file, so the data is
 * still there the next time the program runs. It understands the SQL from the lecture (CREATE, ALTER, DROP,
 * TRUNCATE, INSERT, SELECT, UPDATE, DELETE, GRANT, REVOKE). A new database starts with a Student table of 10 rows.
 */
public class MockDatabase implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String ADMIN = "admin";

    public static final int TEXT = 0, INT = 1, DEC = 2, DATE = 3;

    public static class Column implements Serializable {
        private static final long serialVersionUID = 1L;
        String name;            // as typed in CREATE TABLE
        String typeText;        // e.g. VARCHAR(50)
        int kind;
        int length;             // maximum length of TEXT columns, 0 = unlimited
        boolean notNull;
        Object defaultValue;
        String key() { return name.toLowerCase(); }
    }

    public static class ForeignKey implements Serializable {
        private static final long serialVersionUID = 1L;
        String column, refTable, refColumn;      // all lower case
    }

    public static class Table implements Serializable {
        private static final long serialVersionUID = 1L;
        String name;
        String owner;
        List<Column> cols = new ArrayList<Column>();
        List<Object[]> rows = new ArrayList<Object[]>();
        List<String> pk = new ArrayList<String>();
        List<String> unique = new ArrayList<String>();
        List<ForeignKey> fks = new ArrayList<ForeignKey>();

        Table(String name, String owner) { this.name = name; this.owner = owner; }

        int indexOf(String lowerName) {
            for (int i = 0; i < cols.size(); i++) {
                if (cols.get(i).key().equals(lowerName)) return i;
            }
            return -1;
        }

        Table copy() {
            Table t = new Table(name, owner);
            for (Column c : cols) t.cols.add(c);
            for (Object[] r : rows) t.rows.add(r.clone());
            t.pk.addAll(pk);
            t.unique.addAll(unique);
            t.fks.addAll(fks);
            return t;
        }
    }

    final Map<String, Table> tables = new LinkedHashMap<String, Table>();                   // key = lower case name
    final Map<String, Map<String, Set<String>>> grants = new HashMap<String, Map<String, Set<String>>>();
    final Set<String> users = new LinkedHashSet<String>();
    private transient File file;

    private MockDatabase() {
        users.add(ADMIN);
        users.add("user1");
    }

    /** Loads the database file, or creates a new database (with the sample table) when there is none. */
    public static MockDatabase openOrCreate(File file) {
        MockDatabase db = null;
        if (file.exists()) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
                db = (MockDatabase) in.readObject();
            } catch (Exception e) {
                System.out.println("[LOG] Could not read " + file + ", starting a new mock database");
            }
        }
        boolean fresh = (db == null);
        if (fresh) db = new MockDatabase();
        db.file = file;
        if (fresh) db.seedSampleData();
        return db;
    }

    private void seedSampleData() {
        String[] sql = {
            "CREATE TABLE Student (StudentID INT PRIMARY KEY, Name VARCHAR(50) NOT NULL, Age INT)",
            "INSERT INTO Student (StudentID, Name, Age) VALUES "
                + "(1, 'Ali', 20), (2, 'Sara', 19), (3, 'Ahmed', 22), (4, 'Fatima', 21), (5, 'Usman', 18), "
                + "(6, 'Ayesha', 23), (7, 'Hassan', 20), (8, 'Zainab', 19), (9, 'Bilal', 24), (10, 'Hira', 21)"
        };
        try {
            for (String s : sql) execute(s, ADMIN);
        } catch (SQLException e) {
            throw new IllegalStateException("Sample data failed: " + e.getMessage());
        }
    }

    public synchronized SqlResult execute(String sql, String user) throws SQLException {
        try {
            SqlEngine engine = new SqlEngine(this, sql, user);
            SqlResult result = engine.run();
            if (engine.changed) save();
            return result;
        } catch (SqlEngine.SqlError e) {
            throw new SQLException(e.getMessage());
        }
    }

    public synchronized List<String> userNames() { return new ArrayList<String>(users); }

    private void save() {
        if (file == null) return;
        try {
            File parent = file.getAbsoluteFile().getParentFile();
            if (parent != null) parent.mkdirs();
            File tmp = new File(file.getPath() + ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(tmp))) {
                out.writeObject(this);
            }
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot save the mock database: " + e.getMessage());
        }
    }
}
