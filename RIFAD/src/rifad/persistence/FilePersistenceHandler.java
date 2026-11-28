package rifad.persistence;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Option "File": one CSV file per table inside a folder (default rifad_data/files). */
public class FilePersistenceHandler extends RowStoreHandler {
    private final File folder;
    private final Map<String, Map<String, Map<String, Object>>> data = new HashMap<String, Map<String, Map<String, Object>>>();

    public FilePersistenceHandler(File folder) {
        this.folder = folder;
        if (!folder.exists() && !folder.mkdirs()) {
            throw new PersistenceException("Cannot create folder " + folder);
        }
        for (Schema.Table t : Schema.tables()) {
            data.put(t.name, readFile(t));
        }
    }

    @Override public String getName()        { return "File (CSV)"; }
    @Override public String getDescription() { return "CSV files in " + folder.getAbsolutePath(); }

    @Override
    protected List<Map<String, Object>> readAll(String table) {
        return new ArrayList<Map<String, Object>>(data.get(table).values());
    }

    @Override
    protected void write(String table, Map<String, Object> row) {
        Schema.Table def = Schema.table(table);
        data.get(table).put(String.valueOf(row.get(def.key)), row);
        flush(def);
    }

    @Override
    protected void deleteWhere(String table, String column, String value) {
        boolean removed = false;
        Iterator<Map<String, Object>> it = data.get(table).values().iterator();
        while (it.hasNext()) {
            if (value.equals(String.valueOf(it.next().get(column)))) { it.remove(); removed = true; }
        }
        if (removed) flush(Schema.table(table));
    }

    // ---------- CSV reading and writing

    private File fileOf(Schema.Table t) { return new File(folder, t.name + ".csv"); }

    private void flush(Schema.Table t) {
        StringBuilder sb = new StringBuilder();
        List<String> header = new ArrayList<String>();
        for (Schema.Column c : t.columns) header.add(c.name);
        sb.append(String.join(",", header)).append('\n');
        for (Map<String, Object> row : data.get(t.name).values()) {
            List<String> cells = new ArrayList<String>();
            for (Schema.Column c : t.columns) cells.add(escape(row.get(c.name)));
            sb.append(String.join(",", cells)).append('\n');
        }
        try {
            File tmp = new File(fileOf(t).getPath() + ".tmp");
            Files.write(tmp.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), fileOf(t).toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new PersistenceException("Could not write " + fileOf(t) + ": " + e.getMessage(), e);
        }
    }

    private Map<String, Map<String, Object>> readFile(Schema.Table t) {
        Map<String, Map<String, Object>> rows = new LinkedHashMap<String, Map<String, Object>>();
        File f = fileOf(t);
        if (!f.exists()) return rows;
        try {
            String content = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            List<List<String>> lines = parse(content);
            for (int i = 1; i < lines.size(); i++) {               // line 0 is the header
                List<String> cells = lines.get(i);
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                for (int k = 0; k < t.columns.size(); k++) {
                    String v = k < cells.size() ? cells.get(k) : "";
                    row.put(t.columns.get(k).name, v.isEmpty() ? null : v);
                }
                rows.put(String.valueOf(row.get(t.key)), row);
            }
        } catch (IOException e) {
            throw new PersistenceException("Could not read " + f + ": " + e.getMessage(), e);
        }
        return rows;
    }

    private static String escape(Object value) {
        if (value == null) return "";
        String s = ResultTable.format(value instanceof Number ? value : value.toString());
        if (value instanceof Number) return s;
        s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static List<List<String>> parse(String text) {
        List<List<String>> lines = new ArrayList<List<String>>();
        List<String> cells = new ArrayList<String>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') { cell.append('"'); i++; }
                    else quoted = false;
                } else cell.append(c);
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                cells.add(cell.toString()); cell = new StringBuilder();
            } else if (c == '\n') {
                cells.add(cell.toString()); cell = new StringBuilder();
                lines.add(cells); cells = new ArrayList<String>();
            } else if (c != '\r') {
                cell.append(c);
            }
        }
        if (cell.length() > 0 || !cells.isEmpty()) { cells.add(cell.toString()); lines.add(cells); }
        return lines;
    }
}
