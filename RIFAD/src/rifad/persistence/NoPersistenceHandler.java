package rifad.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import rifad.model.Customer;
import rifad.model.LoanApplication;
import rifad.model.User;

/** Keeps data in memory only (used by BackendCheck and when nothing else is chosen). */
public class NoPersistenceHandler implements PersistenceHandler {
    @Override public String getName()        { return "Memory only"; }
    @Override public String getDescription() { return "Nothing is saved when the program closes"; }
    @Override public void saveUser(User user) { }
    @Override public void saveApplication(LoanApplication application) { }
    @Override public void saveRule(String loanType, int minCreditScore, double multiplier) { }
    @Override public java.util.Map<String, double[]> loadRules() { return new java.util.LinkedHashMap<String, double[]>(); }
    @Override public List<User> loadUsers() { return new ArrayList<User>(); }
    @Override public List<LoanApplication> loadApplications(Function<String, Customer> customerLookup) {
        return new ArrayList<LoanApplication>();
    }
}
