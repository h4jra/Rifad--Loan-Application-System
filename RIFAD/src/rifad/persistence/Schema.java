package rifad.persistence;

import java.util.ArrayList;
import java.util.List;

/**
 * The relational schema of RIFAD in one place (it follows the Domain Model of Deliverable 4).
 * The File handler uses it for CSV headers, the SQL handlers turn it into CREATE TABLE statements.
 */
public final class Schema {
    public static final String USERS = "users";
    public static final String APPLICATIONS = "applications";
    public static final String STATE_HISTORY = "state_history";
    public static final String CHECK_RESULTS = "check_results";
    public static final String DISBURSEMENTS = "disbursements";
    public static final String RULES = "eligibility_rules";

    public enum Type { TEXT, INT, DECIMAL }

    public static final class Column {
        public final String name;
        public final Type type;
        public final int length;
        public final boolean nullable;
        public final String refTable;     // foreign key target, or null
        public final String refColumn;

        Column(String name, Type type, int length, boolean nullable, String refTable, String refColumn) {
            this.name = name; this.type = type; this.length = length; this.nullable = nullable;
            this.refTable = refTable; this.refColumn = refColumn;
        }
    }

    public static final class Table {
        public final String name;
        public final String key;                       // primary key column
        public final List<Column> columns = new ArrayList<Column>();

        Table(String name, String key) { this.name = name; this.key = key; }

        Table text(String col, int len, boolean nullable) {
            columns.add(new Column(col, Type.TEXT, len, nullable, null, null)); return this;
        }
        Table ref(String col, int len, String refTable, String refColumn) {
            columns.add(new Column(col, Type.TEXT, len, false, refTable, refColumn)); return this;
        }
        Table integer(String col, boolean nullable) {
            columns.add(new Column(col, Type.INT, 0, nullable, null, null)); return this;
        }
        Table decimal(String col, boolean nullable) {
            columns.add(new Column(col, Type.DECIMAL, 0, nullable, null, null)); return this;
        }
    }

    private static final List<Table> TABLES = new ArrayList<Table>();

    static {   // parents first, so foreign keys can be created in this order
        TABLES.add(new Table(USERS, "user_id")
                .text("user_id", 20, false).text("role", 20, false).text("full_name", 100, false)
                .text("email", 100, false).text("password_hash", 100, false)
                .text("cnic", 20, true).text("phone", 20, true)
                .decimal("monthly_income", true).integer("credit_score", true));
        TABLES.add(new Table(APPLICATIONS, "application_id")
                .text("application_id", 20, false).ref("customer_id", 20, USERS, "user_id")
                .text("loan_type", 20, false).decimal("requested_amount", false)
                .text("submission_date", 20, false).decimal("income_snapshot", false)
                .integer("score_snapshot", false).text("state", 30, false).text("note", 200, true)
                .integer("approved", true).text("decision_date", 20, true).decimal("approved_amount", true)
                .integer("min_score_used", true).decimal("multiplier_used", true)
                .text("reason", 500, true));
        TABLES.add(new Table(STATE_HISTORY, "entry_id")
                .text("entry_id", 40, false).ref("application_id", 20, APPLICATIONS, "application_id")
                .integer("seq", false).text("state", 30, false).text("changed_at", 40, false));
        TABLES.add(new Table(CHECK_RESULTS, "check_id")
                .text("check_id", 40, false).ref("application_id", 20, APPLICATIONS, "application_id")
                .integer("seq", false).text("check_name", 100, false).decimal("required_value", false)
                .decimal("customer_value", false).integer("passed", false).text("message", 300, true));
        TABLES.add(new Table(DISBURSEMENTS, "record_id")
                .text("record_id", 20, false).ref("application_id", 20, APPLICATIONS, "application_id")
                .decimal("amount", false).text("approval_date", 20, false).text("scheduled_date", 20, false));
        TABLES.add(new Table(RULES, "loan_type")
                .text("loan_type", 20, false).integer("min_credit_score", false).decimal("multiplier", false));
    }

    private Schema() { }

    public static List<Table> tables() { return TABLES; }

    public static Table table(String name) {
        for (Table t : TABLES) {
            if (t.name.equals(name)) return t;
        }
        throw new IllegalArgumentException("Unknown table " + name);
    }
}
