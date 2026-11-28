package rifad.persistence;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import rifad.model.Customer;
import rifad.model.LoanApplication;
import rifad.model.User;

/**
 * The stable interface (lecture slide 41, "Write to Interfaces"). The repositories talk only to this type, so
 * File, MySQL or Oracle storage can be swapped without touching any other class.
 */
public interface PersistenceHandler {

    String getName();                       // e.g. "MySQL (mock)"
    String getDescription();                // where the data lives, shown to the user

    void saveUser(User user);               // insert or update
    void saveApplication(LoanApplication application);   // also saves its history, checks and disbursement

    void saveRule(String loanType, int minCreditScore, double multiplier);   // UC10: admin's rule changes

    List<User> loadUsers();
    Map<String, double[]> loadRules();      // loan type -> {minimum credit score, amount multiplier}
    List<LoanApplication> loadApplications(Function<String, Customer> customerLookup);

    // The SQL console (admin screen) only exists for the database handlers
    default boolean supportsSqlConsole() { return false; }

    default DbConnection openSqlConsole(String dbUser) throws SQLException {
        throw new UnsupportedOperationException(getName() + " has no SQL console");
    }
}
