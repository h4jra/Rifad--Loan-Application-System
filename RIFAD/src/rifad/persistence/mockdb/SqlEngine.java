package rifad.persistence.mockdb;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import rifad.persistence.ResultTable;
import rifad.persistence.SqlResult;
import rifad.persistence.mockdb.MockDatabase.Column;
import rifad.persistence.mockdb.MockDatabase.ForeignKey;
import rifad.persistence.mockdb.MockDatabase.Table;

/** Reads one SQL statement and runs it on a MockDatabase. */
final class SqlEngine {

    static class SqlError extends RuntimeException {
        private static final long serialVersionUID = 1L;
        SqlError(String message) { super(message); }
    }

    private interface Expr { Object eval(Map<String, Object> row); }

    private static final int WORD = 0, NUM = 1, STR = 2, SYM = 3, EOF = 4;

    private static final class Tok {
        final int type; final String text; final int start, end;
        Tok(int type, String text, int start, int end) { this.type = type; this.text = text; this.start = start; this.end = end; }
    }

    private static final Map<String, Object> NO_ROW = new HashMap<String, Object>();

    private final MockDatabase db;
    private final String sql;
    private final String user;
    private final List<Tok> toks = new ArrayList<Tok>();
    private int p = 0;
    boolean changed = false;

    SqlEngine(MockDatabase db, String sql, String user) {
        this.db = db;
        this.sql = sql;
        this.user = user;
        tokenize();
    }

    // ---------------------------------------------------------------- tokens

    private void tokenize() {
        int i = 0, n = sql.length();
        while (i < n) {
            char c = sql.charAt(i);
            int start = i;
            if (Character.isWhitespace(c)) { i++; continue; }
            if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {          // -- comment
                while (i < n && sql.charAt(i) != '\n') i++;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                while (i < n && (Character.isLetterOrDigit(sql.charAt(i)) || "_$#".indexOf(sql.charAt(i)) >= 0)) i++;
                toks.add(new Tok(WORD, sql.substring(start, i), start, i));
            } else if (Character.isDigit(c)) {
                while (i < n && (Character.isDigit(sql.charAt(i)) || sql.charAt(i) == '.')) i++;
                toks.add(new Tok(NUM, sql.substring(start, i), start, i));
            } else if (c == '\'') {
                StringBuilder sb = new StringBuilder();
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = sql.charAt(i);
                    if (d == '\'') {
                        if (i + 1 < n && sql.charAt(i + 1) == '\'') { sb.append('\''); i += 2; continue; }
                        i++; closed = true; break;
                    }
                    sb.append(d); i++;
                }
                if (!closed) throw new SqlError("Syntax error: string is not closed");
                toks.add(new Tok(STR, sb.toString(), start, i));
            } else {
                String two = i + 1 < n ? sql.substring(i, i + 2) : "";
                if (two.equals("<=") || two.equals(">=") || two.equals("<>") || two.equals("!=")) {
                    toks.add(new Tok(SYM, two, start, i + 2)); i += 2;
                } else if ("(),;*=<>+-/.".indexOf(c) >= 0) {
                    toks.add(new Tok(SYM, String.valueOf(c), start, i + 1)); i++;
                } else {
                    throw new SqlError("Syntax error: unexpected character '" + c + "'");
                }
            }
        }
        toks.add(new Tok(EOF, "", n, n));
    }

    private Tok peek()            { return toks.get(p); }
    private Tok prev()            { return toks.get(p - 1); }
    private Tok next()            { Tok t = toks.get(p); if (t.type != EOF) p++; return t; }

    private boolean isWord(String w) {
        Tok t = peek();
        return t.type == WORD && t.text.equalsIgnoreCase(w);
    }

    private boolean isSym(String s) {
        Tok t = peek();
        return t.type == SYM && t.text.equals(s);
    }

    private boolean accept(String s) {
        if (isWord(s) || isSym(s)) { p++; return true; }
        return false;
    }

    private void expect(String s) {
        if (!accept(s)) throw new SqlError("Syntax error: expected " + s + " but found '" + shown() + "'");
    }

    private String shown() { return peek().type == EOF ? "end of statement" : peek().text; }

    private String ident() {
        Tok t = peek();
        if (t.type != WORD) throw new SqlError("Syntax error: expected a name but found '" + shown() + "'");
        p++;
        return t.text;
    }

    private List<String> identList() {
        List<String> list = new ArrayList<String>();
        expect("(");
        do { list.add(ident().toLowerCase()); } while (accept(","));
        expect(")");
        return list;
    }

    private void finish() {
        accept(";");
        if (peek().type != EOF) throw new SqlError("Syntax error near '" + shown() + "'");
    }

    // ---------------------------------------------------------------- statements

    SqlResult run() {
        if (peek().type == EOF) throw new SqlError("Empty statement");
        String cmd = next().text.toUpperCase();
        switch (cmd) {
            case "SELECT":   return select();
            case "INSERT":   return insert();
            case "UPDATE":   return update();
            case "DELETE":   return delete();
            case "CREATE":   requireAdmin(cmd); return create();
            case "ALTER":    requireAdmin(cmd); return alter();
            case "DROP":     requireAdmin(cmd); return drop();
            case "TRUNCATE": requireAdmin(cmd); return truncate();
            case "GRANT":    requireAdmin(cmd); return grantOrRevoke(true);
            case "REVOKE":   requireAdmin(cmd); return grantOrRevoke(false);
            case "SHOW":     return showTables();
            case "DESCRIBE":
            case "DESC":     return describe();
            case "COMMIT":
            case "ROLLBACK": finish(); return SqlResult.ofMessage("OK (every statement is saved immediately)");
            default: throw new SqlError("Syntax error: unknown command " + cmd);
        }
    }

    // ---------- SELECT

    private static final class Item {
        String header; Expr expr; String agg; Expr aggArg; boolean aggStar;
    }

    private SqlResult select() {
        boolean star = false;
        List<Item> items = new ArrayList<Item>();
        if (accept("*")) {
            star = true;
        } else {
            do { items.add(selectItem()); } while (accept(","));
        }
        expect("FROM");
        Table t = table(ident());
        if (peek().type == WORD && !isWord("WHERE") && !isWord("ORDER") && !isWord("LIMIT")) next();   // table alias
        Expr where = null;
        if (accept("WHERE")) where = parseOr();
        List<Expr> orderBy = new ArrayList<Expr>();
        List<Boolean> desc = new ArrayList<Boolean>();
        if (accept("ORDER")) {
            expect("BY");
            do {
                orderBy.add(parseAdd());
                boolean d = accept("DESC");
                if (!d) accept("ASC");
                desc.add(d);
            } while (accept(","));
        }
        int limit = -1;
        if (accept("LIMIT")) limit = (int) number(next());
        finish();
        requirePriv(t, "SELECT");

        List<Map<String, Object>> matches = new ArrayList<Map<String, Object>>();
        for (Object[] r : t.rows) {
            Map<String, Object> m = rowMap(t, r);
            if (where == null || Boolean.TRUE.equals(where.eval(m))) matches.add(m);
        }
        if (!orderBy.isEmpty()) sortRows(matches, orderBy, desc);

        ResultTable result;
        boolean anyAgg = false, allAgg = true;
        for (Item it : items) { if (it.agg != null) anyAgg = true; else allAgg = false; }
        if (anyAgg && !allAgg) {
            throw new SqlError("Cannot mix aggregate and normal columns (GROUP BY is not supported)");
        }
        if (star) {
            List<String> names = new ArrayList<String>();
            for (Column c : t.cols) names.add(c.name);
            result = new ResultTable(names);
            for (Map<String, Object> m : matches) {
                List<Object> row = new ArrayList<Object>();
                for (Column c : t.cols) row.add(m.get(c.key()));
                result.addRow(row);
            }
        } else if (anyAgg) {
            List<String> names = new ArrayList<String>();
            List<Object> row = new ArrayList<Object>();
            for (Item it : items) { names.add(it.header); row.add(aggregate(it, matches)); }
            result = new ResultTable(names);
            result.addRow(row);
        } else {
            List<String> names = new ArrayList<String>();
            for (Item it : items) names.add(it.header);
            result = new ResultTable(names);
            for (Map<String, Object> m : matches) {
                List<Object> row = new ArrayList<Object>();
                for (Item it : items) row.add(it.expr.eval(m));
                result.addRow(row);
            }
        }
        if (limit >= 0) {
            while (result.getRows().size() > limit) result.getRows().remove(result.getRows().size() - 1);
        }
        return SqlResult.ofTable(result);
    }

    private Item selectItem() {
        Item it = new Item();
        Tok first = peek();
        String w = first.text.toUpperCase();
        if (first.type == WORD && toks.get(p + 1).text.equals("(")
                && (w.equals("COUNT") || w.equals("SUM") || w.equals("AVG") || w.equals("MIN") || w.equals("MAX"))) {
            next(); expect("(");
            it.agg = w;
            if (accept("*")) it.aggStar = true; else it.aggArg = parseOr();
            expect(")");
        } else {
            it.expr = parseOr();
        }
        it.header = sql.substring(first.start, prev().end);
        if (accept("AS")) it.header = ident();
        return it;
    }

    private Object aggregate(Item it, List<Map<String, Object>> rows) {
        if (it.aggStar) return (long) rows.size();
        List<Object> values = new ArrayList<Object>();
        for (Map<String, Object> m : rows) {
            Object v = it.aggArg.eval(m);
            if (v != null) values.add(v);
        }
        if (it.agg.equals("COUNT")) return (long) values.size();
        if (values.isEmpty()) return null;
        if (it.agg.equals("MIN") || it.agg.equals("MAX")) {
            Object best = values.get(0);
            for (Object v : values) {
                int c = compare(v, best);
                if ((it.agg.equals("MIN") && c < 0) || (it.agg.equals("MAX") && c > 0)) best = v;
            }
            return best;
        }
        double sum = 0;
        boolean allLong = true;
        for (Object v : values) {
            sum += num(v);
            if (!(v instanceof Long)) allLong = false;
        }
        if (it.agg.equals("AVG")) return sum / values.size();
        return allLong ? (Object) Long.valueOf((long) sum) : (Object) Double.valueOf(sum);
    }

    private void sortRows(List<Map<String, Object>> rows, final List<Expr> keys, final List<Boolean> desc) {
        Collections.sort(rows, new Comparator<Map<String, Object>>() {
            @Override public int compare(Map<String, Object> a, Map<String, Object> b) {
                for (int i = 0; i < keys.size(); i++) {
                    Object x = keys.get(i).eval(a), y = keys.get(i).eval(b);
                    int c = (x == null || y == null) ? (x == null ? (y == null ? 0 : -1) : 1) : SqlEngine.compare(x, y);
                    if (c != 0) return desc.get(i) ? -c : c;
                }
                return 0;
            }
        });
    }

    // ---------- INSERT / UPDATE / DELETE

    private SqlResult insert() {
        expect("INTO");
        Table t = table(ident());
        List<String> cols = null;
        if (isSym("(")) cols = identList();
        expect("VALUES");
        List<List<Expr>> tuples = new ArrayList<List<Expr>>();
        do {
            expect("(");
            List<Expr> values = new ArrayList<Expr>();
            do { values.add(parseOr()); } while (accept(","));
            expect(")");
            tuples.add(values);
        } while (accept(","));
        finish();
        requirePriv(t, "INSERT");

        List<Object[]> added = new ArrayList<Object[]>();
        for (List<Expr> values : tuples) {
            int expected = cols == null ? t.cols.size() : cols.size();
            if (values.size() != expected) throw new SqlError("Column count does not match value count");
            Object[] row = new Object[t.cols.size()];
            for (int i = 0; i < row.length; i++) row[i] = t.cols.get(i).defaultValue;
            for (int k = 0; k < values.size(); k++) {
                int idx = cols == null ? k : t.indexOf(cols.get(k));
                if (idx < 0) throw new SqlError("Unknown column '" + cols.get(k) + "' in " + t.name);
                row[idx] = coerce(t.cols.get(idx), values.get(k).eval(NO_ROW));
            }
            validateRow(t, row);
            added.add(row);
        }
        List<Object[]> all = new ArrayList<Object[]>(t.rows);
        all.addAll(added);
        checkUnique(t, all);
        t.rows.addAll(added);
        changed = true;
        return SqlResult.ofCount(added.size());
    }

    private SqlResult update() {
        Table t = table(ident());
        expect("SET");
        List<String> names = new ArrayList<String>();
        List<Expr> values = new ArrayList<Expr>();
        do {
            names.add(ident().toLowerCase());
            expect("=");
            values.add(parseOr());
        } while (accept(","));
        Expr where = null;
        if (accept("WHERE")) where = parseOr();
        finish();
        requirePriv(t, "UPDATE");

        List<Object[]> result = new ArrayList<Object[]>();
        int count = 0;
        for (Object[] r : t.rows) {
            Map<String, Object> m = rowMap(t, r);
            if (where == null || Boolean.TRUE.equals(where.eval(m))) {
                Object[] nr = r.clone();
                for (int i = 0; i < names.size(); i++) {
                    int idx = t.indexOf(names.get(i));
                    if (idx < 0) throw new SqlError("Unknown column '" + names.get(i) + "' in " + t.name);
                    nr[idx] = coerce(t.cols.get(idx), values.get(i).eval(m));
                }
                validateRow(t, nr);
                result.add(nr);
                count++;
            } else {
                result.add(r);
            }
        }
        checkUnique(t, result);
        checkNoOrphans(t, result);
        t.rows.clear();
        t.rows.addAll(result);
        changed = true;
        return SqlResult.ofCount(count);
    }

    private SqlResult delete() {
        expect("FROM");
        Table t = table(ident());
        Expr where = null;
        if (accept("WHERE")) where = parseOr();
        finish();
        requirePriv(t, "DELETE");

        List<Object[]> kept = new ArrayList<Object[]>();
        int count = 0;
        for (Object[] r : t.rows) {
            if (where == null || Boolean.TRUE.equals(where.eval(rowMap(t, r)))) count++; else kept.add(r);
        }
        checkNoOrphans(t, kept);
        t.rows.clear();
        t.rows.addAll(kept);
        changed = true;
        return SqlResult.ofCount(count);
    }

    // ---------- DDL

    private SqlResult create() {
        if (accept("USER")) {
            String name = ident().toLowerCase();
            finish();
            if (!db.users.add(name)) throw new SqlError("User '" + name + "' already exists");
            changed = true;
            return SqlResult.ofMessage("User " + name + " created");
        }
        expect("TABLE");
        String name = ident();
        if (db.tables.containsKey(name.toLowerCase())) throw new SqlError("Table '" + name + "' already exists");
        Table t = new Table(name, user);
        expect("(");
        do {
            if (isSym(")")) break;                       // tolerates a comma before ")" (as on slide 58)
            if (accept("PRIMARY")) {
                expect("KEY");
                t.pk = identList();
            } else if (accept("FOREIGN")) {
                expect("KEY");
                String col = identList().get(0);
                expect("REFERENCES");
                addForeignKey(t, col);
            } else {
                columnDefinition(t);
            }
        } while (accept(","));
        expect(")");
        finish();
        if (t.cols.isEmpty()) throw new SqlError("A table needs at least one column");
        for (String k : t.pk) {
            int idx = t.indexOf(k);
            if (idx < 0) throw new SqlError("Unknown column '" + k + "' in PRIMARY KEY");
            t.cols.get(idx).notNull = true;
        }
        db.tables.put(name.toLowerCase(), t);
        changed = true;
        return SqlResult.ofMessage("Table " + name + " created");
    }

    private void addForeignKey(Table t, String column) {
        String refTable = ident().toLowerCase();
        String refCol = identList().get(0);
        Table parent = db.tables.get(refTable);
        if (parent == null) throw new SqlError("Table '" + refTable + "' doesn't exist (needed by FOREIGN KEY)");
        if (parent.indexOf(refCol) < 0) throw new SqlError("Unknown column '" + refCol + "' in " + parent.name);
        ForeignKey fk = new ForeignKey();
        fk.column = column; fk.refTable = refTable; fk.refColumn = refCol;
        t.fks.add(fk);
    }

    private void columnDefinition(Table t) {
        Column c = new Column();
        c.name = ident();
        if (t.indexOf(c.key()) >= 0) throw new SqlError("Duplicate column name '" + c.name + "'");
        String type = ident().toUpperCase();
        if (type.equals("DOUBLE") && isWord("PRECISION")) next();
        int a = -1, b = -1;
        if (accept("(")) {
            a = (int) number(next());
            if (accept(",")) b = (int) number(next());
            expect(")");
        }
        c.typeText = type + (a >= 0 ? "(" + a + (b >= 0 ? "," + b : "") + ")" : "");
        switch (type) {
            case "INT": case "INTEGER": case "SMALLINT": case "BIGINT": case "TINYINT":
                c.kind = MockDatabase.INT; break;
            case "NUMBER":
                c.kind = (a >= 0 && b <= 0) ? MockDatabase.INT : MockDatabase.DEC; break;
            case "DOUBLE": case "FLOAT": case "REAL": case "DECIMAL": case "NUMERIC":
                c.kind = MockDatabase.DEC; break;
            case "VARCHAR": case "VARCHAR2": case "NVARCHAR": case "NVARCHAR2": case "CHAR": case "TEXT":
                c.kind = MockDatabase.TEXT; c.length = a >= 0 ? a : 255; break;
            case "DATE":
                c.kind = MockDatabase.DATE; break;
            default:
                throw new SqlError("Unknown data type '" + type + "'");
        }
        t.cols.add(c);
        while (peek().type == WORD) {                        // column options
            if (accept("NOT")) { expect("NULL"); c.notNull = true; }
            else if (accept("NULL")) { c.notNull = false; }
            else if (accept("PRIMARY")) { expect("KEY"); t.pk.add(c.key()); }
            else if (accept("UNIQUE")) { t.unique.add(c.key()); }
            else if (accept("AUTO_INCREMENT")) { /* accepted, not simulated */ }
            else if (accept("DEFAULT")) { c.defaultValue = coerce(c, parseAdd().eval(NO_ROW)); }
            else if (accept("FOREIGN")) { accept("KEY"); }
            else if (accept("REFERENCES")) { addForeignKey(t, c.key()); }
            else break;
        }
    }

    private SqlResult alter() {
        expect("TABLE");
        Table original = table(ident());
        Table t = original.copy();                        // changes are made on a copy, so an error leaves the table intact
        if (accept("ADD")) {
            accept("COLUMN");
            int before = t.cols.size();
            columnDefinition(t);
            finish();
            Column c = t.cols.get(t.cols.size() - 1);
            if (c.notNull && c.defaultValue == null && !t.rows.isEmpty()) {
                throw new SqlError("Cannot add NOT NULL column '" + c.name + "': the table already has rows");
            }
            List<Object[]> widened = new ArrayList<Object[]>();
            for (Object[] r : t.rows) {
                Object[] nr = Arrays.copyOf(r, before + 1);
                nr[before] = c.defaultValue;
                widened.add(nr);
            }
            t.rows = widened;
        } else if (accept("DROP")) {
            accept("COLUMN");
            String col = ident().toLowerCase();
            finish();
            int idx = t.indexOf(col);
            if (idx < 0) throw new SqlError("Unknown column '" + col + "' in " + t.name);
            if (t.cols.size() == 1) throw new SqlError("You can't delete all columns with ALTER TABLE");
            if (t.pk.contains(col) || t.unique.contains(col)) throw new SqlError("Cannot drop key column '" + col + "'");
            for (ForeignKey fk : t.fks) if (fk.column.equals(col)) throw new SqlError("Cannot drop foreign key column '" + col + "'");
            for (Table other : db.tables.values()) {
                for (ForeignKey fk : other.fks) {
                    if (fk.refTable.equals(t.name.toLowerCase()) && fk.refColumn.equals(col)) {
                        throw new SqlError("Column '" + col + "' is referenced by table " + other.name);
                    }
                }
            }
            t.cols.remove(idx);
            List<Object[]> narrowed = new ArrayList<Object[]>();
            for (Object[] r : t.rows) {
                Object[] nr = new Object[r.length - 1];
                for (int i = 0, k = 0; i < r.length; i++) if (i != idx) nr[k++] = r[i];
                narrowed.add(nr);
            }
            t.rows = narrowed;
        } else {
            throw new SqlError("Syntax error: ALTER TABLE supports ADD and DROP COLUMN");
        }
        checkUnique(t, t.rows);
        db.tables.put(t.name.toLowerCase(), t);
        changed = true;
        return SqlResult.ofMessage("Table " + t.name + " altered");
    }

    private SqlResult drop() {
        expect("TABLE");
        Table t = table(ident());
        finish();
        for (Table other : db.tables.values()) {
            for (ForeignKey fk : other.fks) {
                if (fk.refTable.equals(t.name.toLowerCase()) && other != t) {
                    throw new SqlError("Cannot drop " + t.name + ": table " + other.name + " has a FOREIGN KEY to it");
                }
            }
        }
        db.tables.remove(t.name.toLowerCase());
        db.grants.values().forEach(m -> m.remove(t.name.toLowerCase()));
        changed = true;
        return SqlResult.ofMessage("Table " + t.name + " dropped");
    }

    private SqlResult truncate() {
        accept("TABLE");
        Table t = table(ident());
        finish();
        checkNoOrphans(t, new ArrayList<Object[]>());
        int n = t.rows.size();
        t.rows.clear();
        changed = true;
        return SqlResult.ofMessage("Table " + t.name + " truncated (" + n + " rows removed)");
    }

    // ---------- DCL

    private SqlResult grantOrRevoke(boolean grant) {
        Set<String> privs = new LinkedHashSet<String>();
        do {
            String w = ident().toUpperCase();
            if (w.equals("ALL")) { accept("PRIVILEGES"); privs.addAll(Arrays.asList("SELECT", "INSERT", "UPDATE", "DELETE")); }
            else if (w.equals("SELECT") || w.equals("INSERT") || w.equals("UPDATE") || w.equals("DELETE")) privs.add(w);
            else throw new SqlError("Unknown privilege " + w);
        } while (accept(","));
        expect("ON");
        accept("TABLE");
        Table t = table(ident());
        expect(grant ? "TO" : "FROM");
        String target = ident().toLowerCase();
        finish();
        if (!db.users.contains(target)) throw new SqlError("User '" + target + "' does not exist");
        Map<String, Set<String>> perTable = db.grants.get(target);
        if (perTable == null) { perTable = new HashMap<String, Set<String>>(); db.grants.put(target, perTable); }
        Set<String> current = perTable.get(t.name.toLowerCase());
        if (current == null) { current = new HashSet<String>(); perTable.put(t.name.toLowerCase(), current); }
        if (grant) current.addAll(privs); else current.removeAll(privs);
        changed = true;
        return SqlResult.ofMessage((grant ? "Granted " : "Revoked ") + privs + " on " + t.name
                + (grant ? " to " : " from ") + target);
    }

    // ---------- SHOW / DESCRIBE

    private SqlResult showTables() {
        expect("TABLES");
        finish();
        ResultTable r = new ResultTable(Arrays.asList("Tables"));
        for (Table t : db.tables.values()) r.addRow(new ArrayList<Object>(Arrays.asList((Object) t.name)));
        return SqlResult.ofTable(r);
    }

    private SqlResult describe() {
        Table t = table(ident());
        finish();
        ResultTable r = new ResultTable(Arrays.asList("Field", "Type", "Null", "Key"));
        for (Column c : t.cols) {
            String key = t.pk.contains(c.key()) ? "PRI" : (t.unique.contains(c.key()) ? "UNI" : "");
            for (ForeignKey fk : t.fks) if (fk.column.equals(c.key())) key = "FOR";
            r.addRow(new ArrayList<Object>(Arrays.asList((Object) c.name, c.typeText, c.notNull ? "NO" : "YES", key)));
        }
        return SqlResult.ofTable(r);
    }

    // ---------------------------------------------------------------- rules: privileges, constraints

    private void requireAdmin(String cmd) {
        if (!user.equalsIgnoreCase(MockDatabase.ADMIN)) {
            throw new SqlError("Access denied: user '" + user + "' may not run " + cmd + " (admin only)");
        }
    }

    private void requirePriv(Table t, String priv) {
        if (user.equalsIgnoreCase(MockDatabase.ADMIN) || user.equalsIgnoreCase(t.owner)) return;
        Map<String, Set<String>> perTable = db.grants.get(user.toLowerCase());
        Set<String> set = perTable == null ? null : perTable.get(t.name.toLowerCase());
        if (set == null || !set.contains(priv)) {
            throw new SqlError(priv + " command denied to user '" + user + "' for table '" + t.name + "'");
        }
    }

    private Table table(String name) {
        Table t = db.tables.get(name.toLowerCase());
        if (t == null) throw new SqlError("Table '" + name + "' doesn't exist");
        return t;
    }

    private void validateRow(Table t, Object[] row) {
        for (int i = 0; i < row.length; i++) {
            if (row[i] == null && t.cols.get(i).notNull) {
                throw new SqlError("Column '" + t.cols.get(i).name + "' cannot be null");
            }
        }
        for (ForeignKey fk : t.fks) {
            Object v = row[t.indexOf(fk.column)];
            if (v == null) continue;
            Table parent = db.tables.get(fk.refTable);
            int pi = parent.indexOf(fk.refColumn);
            boolean found = false;
            for (Object[] pr : parent.rows) {
                if (pr[pi] != null && compare(pr[pi], v) == 0) { found = true; break; }
            }
            if (!found) {
                throw new SqlError("Foreign key fails: " + v + " does not exist in " + parent.name + "(" + fk.refColumn + ")");
            }
        }
    }

    private void checkUnique(Table t, List<Object[]> rows) {
        if (!t.pk.isEmpty()) checkKey(t, rows, t.pk, true);
        for (String u : t.unique) checkKey(t, rows, Arrays.asList(u), false);
    }

    private void checkKey(Table t, List<Object[]> rows, List<String> cols, boolean primary) {
        Set<String> seen = new HashSet<String>();
        for (Object[] r : rows) {
            StringBuilder key = new StringBuilder();
            boolean hasNull = false;
            for (String c : cols) {
                Object v = r[t.indexOf(c)];
                if (v == null) hasNull = true;
                key.append(text(v)).append('\u0001');
            }
            if (hasNull && !primary) continue;
            if (!seen.add(key.toString())) {
                throw new SqlError("Duplicate entry '" + key.toString().replace('\u0001', ' ').trim()
                        + "' for " + (primary ? "PRIMARY KEY" : "UNIQUE column") + " of " + t.name);
            }
        }
    }

    /** No row in another table may point to a row of parent that is no longer there (FOREIGN KEY rule). */
    private void checkNoOrphans(Table parent, List<Object[]> remaining) {
        for (Table child : db.tables.values()) {
            for (ForeignKey fk : child.fks) {
                if (!fk.refTable.equals(parent.name.toLowerCase())) continue;
                int pi = parent.indexOf(fk.refColumn), ci = child.indexOf(fk.column);
                for (Object[] cr : child.rows) {
                    if (cr[ci] == null) continue;
                    boolean found = false;
                    for (Object[] pr : remaining) {
                        if (pr[pi] != null && compare(pr[pi], cr[ci]) == 0) { found = true; break; }
                    }
                    if (!found) {
                        throw new SqlError("Cannot change " + parent.name + ": row " + cr[ci] + " is used by "
                                + child.name + "(" + fk.column + ")");
                    }
                }
            }
        }
    }

    private Object coerce(Column c, Object v) {
        if (v == null) return null;
        switch (c.kind) {
            case MockDatabase.INT: {
                double d;
                try { d = num(v); } catch (NumberFormatException e) { throw badValue(c, v); }
                if (d != Math.rint(d)) throw badValue(c, v);
                return Long.valueOf((long) d);
            }
            case MockDatabase.DEC: {
                try { return Double.valueOf(num(v)); } catch (NumberFormatException e) { throw badValue(c, v); }
            }
            case MockDatabase.DATE: {
                try { LocalDate.parse(v.toString()); } catch (Exception e) { throw badValue(c, v); }
                return v.toString();
            }
            default: {
                String s = text(v);
                if (c.length > 0 && s.length() > c.length) {
                    throw new SqlError("Data too long for column '" + c.name + "' (max " + c.length + ")");
                }
                return s;
            }
        }
    }

    private SqlError badValue(Column c, Object v) {
        return new SqlError("Incorrect value '" + v + "' for column '" + c.name + "' (" + c.typeText + ")");
    }

    private Map<String, Object> rowMap(Table t, Object[] r) {
        Map<String, Object> m = new HashMap<String, Object>();
        for (int i = 0; i < t.cols.size(); i++) m.put(t.cols.get(i).key(), r[i]);
        return m;
    }

    // ---------------------------------------------------------------- values

    private static double num(Object o) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        return Double.parseDouble(o.toString().trim());
    }

    private static String text(Object o) {
        if (o == null) return "NULL";
        if (o instanceof Number) return new BigDecimal(o.toString()).stripTrailingZeros().toPlainString();
        return o.toString();
    }

    private static double number(Tok t) {
        try { return Double.parseDouble(t.text); } catch (NumberFormatException e) { throw new SqlError("Syntax error: number expected"); }
    }

    static int compare(Object a, Object b) {
        if (a instanceof Number || b instanceof Number) {
            try { return Double.compare(num(a), num(b)); }
            catch (NumberFormatException e) { throw new SqlError("Cannot compare '" + a + "' with '" + b + "'"); }
        }
        return a.toString().compareTo(b.toString());
    }

    // ---------------------------------------------------------------- expressions

    private Expr parseOr() {
        Expr left = parseAnd();
        while (accept("OR")) {
            final Expr l = left, r = parseAnd();
            left = row -> Boolean.TRUE.equals(l.eval(row)) || Boolean.TRUE.equals(r.eval(row));
        }
        return left;
    }

    private Expr parseAnd() {
        Expr left = parseNot();
        while (accept("AND")) {
            final Expr l = left, r = parseNot();
            left = row -> Boolean.TRUE.equals(l.eval(row)) && Boolean.TRUE.equals(r.eval(row));
        }
        return left;
    }

    private Expr parseNot() {
        if (accept("NOT")) {
            final Expr e = parseNot();
            return row -> !Boolean.TRUE.equals(e.eval(row));
        }
        return parseComparison();
    }

    private Expr parseComparison() {
        final Expr left = parseAdd();
        if (accept("IS")) {
            final boolean negate = accept("NOT");
            expect("NULL");
            return row -> (left.eval(row) == null) != negate;
        }
        boolean negate = false;
        if (isWord("NOT") && (isWordAt(1, "LIKE") || isWordAt(1, "IN") || isWordAt(1, "BETWEEN"))) { next(); negate = true; }
        final boolean neg = negate;
        if (accept("LIKE")) {
            final Expr pattern = parseAdd();
            return row -> {
                Object v = left.eval(row), pt = pattern.eval(row);
                if (v == null || pt == null) return false;
                return like(v.toString(), pt.toString()) != neg;
            };
        }
        if (accept("IN")) {
            expect("(");
            final List<Expr> list = new ArrayList<Expr>();
            do { list.add(parseAdd()); } while (accept(","));
            expect(")");
            return row -> {
                Object v = left.eval(row);
                if (v == null) return false;
                boolean found = false;
                for (Expr e : list) {
                    Object x = e.eval(row);
                    if (x != null && compare(v, x) == 0) { found = true; break; }
                }
                return found != neg;
            };
        }
        if (accept("BETWEEN")) {
            final Expr lo = parseAdd();
            expect("AND");
            final Expr hi = parseAdd();
            return row -> {
                Object v = left.eval(row), a = lo.eval(row), b = hi.eval(row);
                if (v == null || a == null || b == null) return false;
                return (compare(v, a) >= 0 && compare(v, b) <= 0) != neg;
            };
        }
        String[] ops = {"=", "<>", "!=", "<=", ">=", "<", ">"};
        for (final String op : ops) {
            if (isSym(op)) {
                next();
                final Expr right = parseAdd();
                return row -> {
                    Object a = left.eval(row), b = right.eval(row);
                    if (a == null || b == null) return false;
                    int c = compare(a, b);
                    switch (op) {
                        case "=":  return c == 0;
                        case "<>":
                        case "!=": return c != 0;
                        case "<":  return c < 0;
                        case ">":  return c > 0;
                        case "<=": return c <= 0;
                        default:   return c >= 0;
                    }
                };
            }
        }
        return left;
    }

    private boolean isWordAt(int offset, String w) {
        Tok t = toks.get(Math.min(p + offset, toks.size() - 1));
        return t.type == WORD && t.text.equalsIgnoreCase(w);
    }

    private static boolean like(String value, String pattern) {
        StringBuilder regex = new StringBuilder();
        for (char c : pattern.toCharArray()) {
            if (c == '%') regex.append(".*");
            else if (c == '_') regex.append('.');
            else regex.append(Pattern.quote(String.valueOf(c)));
        }
        return Pattern.compile(regex.toString(), Pattern.DOTALL).matcher(value).matches();
    }

    private Expr parseAdd() {
        Expr left = parseMul();
        while (isSym("+") || isSym("-")) {
            final char op = next().text.charAt(0);
            final Expr l = left, r = parseMul();
            left = row -> arithmetic(op, l.eval(row), r.eval(row));
        }
        return left;
    }

    private Expr parseMul() {
        Expr left = parseUnary();
        while (isSym("*") || isSym("/")) {
            final char op = next().text.charAt(0);
            final Expr l = left, r = parseUnary();
            left = row -> arithmetic(op, l.eval(row), r.eval(row));
        }
        return left;
    }

    private static Object arithmetic(char op, Object a, Object b) {
        if (a == null || b == null) return null;
        if (!(a instanceof Number) || !(b instanceof Number)) throw new SqlError("Arithmetic needs numbers");
        double x = ((Number) a).doubleValue(), y = ((Number) b).doubleValue();
        boolean ints = a instanceof Long && b instanceof Long;
        switch (op) {
            case '+': return ints ? (Object) Long.valueOf((long) (x + y)) : (Object) Double.valueOf(x + y);
            case '-': return ints ? (Object) Long.valueOf((long) (x - y)) : (Object) Double.valueOf(x - y);
            case '*': return ints ? (Object) Long.valueOf((long) (x * y)) : (Object) Double.valueOf(x * y);
            default:
                if (y == 0) throw new SqlError("Division by zero");
                return x / y;
        }
    }

    private Expr parseUnary() {
        if (accept("-")) {
            final Expr e = parseUnary();
            return row -> arithmetic('-', Long.valueOf(0), e.eval(row));
        }
        return parsePrimary();
    }

    private Expr parsePrimary() {
        Tok t = next();
        if (t.type == NUM) {
            final Object value = t.text.contains(".") ? (Object) Double.valueOf(t.text) : (Object) Long.valueOf(t.text);
            return row -> value;
        }
        if (t.type == STR) {
            final String s = t.text;
            return row -> s;
        }
        if (t.type == SYM && t.text.equals("(")) {
            Expr e = parseOr();
            expect(")");
            return e;
        }
        if (t.type == WORD) {
            if (t.text.equalsIgnoreCase("NULL")) return row -> null;
            String name = t.text;
            if (isSym(".")) { next(); name = ident(); }      // table.column: the table part is not needed
            final String key = name.toLowerCase();
            return row -> {
                if (!row.containsKey(key)) throw new SqlError("Unknown column '" + key + "'");
                return row.get(key);
            };
        }
        throw new SqlError("Syntax error near '" + (t.type == EOF ? "end of statement" : t.text) + "'");
    }
}
