package rifad.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import rifad.model.Customer;
import rifad.model.LoanApplication;
import rifad.model.User;

/**
 * The steps of saving and loading (which tables, which rows, in which order) are written once
 * here. A subclass only says HOW one row is read, written or deleted: in a CSV file or with SQL.
 */
public abstract class RowStoreHandler implements PersistenceHandler {

    protected abstract List<Map<String, Object>> readAll(String table);
    protected abstract void write(String table, Map<String, Object> row);          // insert, or update when the key exists
    protected abstract void deleteWhere(String table, String column, String value);

    @Override
    public void saveUser(User user) {
        write(Schema.USERS, RecordMapper.userRow(user));
    }

    @Override
    public void saveApplication(LoanApplication a) {
        String id = a.getApplicationId();
        write(Schema.APPLICATIONS, RecordMapper.applicationRow(a));
        deleteWhere(Schema.STATE_HISTORY, "application_id", id);
        for (Map<String, Object> row : RecordMapper.historyRows(a)) write(Schema.STATE_HISTORY, row);
        deleteWhere(Schema.CHECK_RESULTS, "application_id", id);
        for (Map<String, Object> row : RecordMapper.checkRows(a)) write(Schema.CHECK_RESULTS, row);
        Map<String, Object> disb = RecordMapper.disbursementRow(a);
        if (disb != null) write(Schema.DISBURSEMENTS, disb);
    }

    @Override
    public void saveRule(String loanType, int minCreditScore, double multiplier) {
        Map<String, Object> row = new java.util.LinkedHashMap<String, Object>();
        row.put("loan_type", loanType);
        row.put("min_credit_score", minCreditScore);
        row.put("multiplier", multiplier);
        write(Schema.RULES, row);
    }

    @Override
    public Map<String, double[]> loadRules() {
        Map<String, double[]> rules = new java.util.LinkedHashMap<String, double[]>();
        for (Map<String, Object> row : readAll(Schema.RULES)) {
            rules.put(RecordMapper.str(row.get("loan_type")),
                    new double[] { RecordMapper.integer(row.get("min_credit_score")), RecordMapper.dbl(row.get("multiplier")) });
        }
        return rules;
    }

    @Override
    public List<User> loadUsers() {
        List<User> users = new ArrayList<User>();
        for (Map<String, Object> row : readAll(Schema.USERS)) users.add(RecordMapper.userFromRow(row));
        return users;
    }

    @Override
    public List<LoanApplication> loadApplications(Function<String, Customer> customerLookup) {
        Map<String, List<Map<String, Object>>> history = RecordMapper.groupByApplication(readAll(Schema.STATE_HISTORY));
        Map<String, List<Map<String, Object>>> checks = RecordMapper.groupByApplication(readAll(Schema.CHECK_RESULTS));
        Map<String, List<Map<String, Object>>> disb = RecordMapper.groupByApplication(readAll(Schema.DISBURSEMENTS));
        List<LoanApplication> apps = new ArrayList<LoanApplication>();
        for (Map<String, Object> row : readAll(Schema.APPLICATIONS)) {
            Customer customer = customerLookup.apply(RecordMapper.str(row.get("customer_id")));
            if (customer == null) continue;                       // its owner is missing, skip the orphan
            String id = RecordMapper.str(row.get("application_id"));
            List<Map<String, Object>> d = disb.get(id);
            apps.add(RecordMapper.applicationFromRows(row, customer,
                    history.containsKey(id) ? history.get(id) : Collections.<Map<String, Object>>emptyList(),
                    checks.containsKey(id) ? checks.get(id) : Collections.<Map<String, Object>>emptyList(),
                    d == null ? null : d.get(0)));
        }
        return apps;
    }
}
