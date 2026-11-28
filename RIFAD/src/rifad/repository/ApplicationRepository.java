package rifad.repository;

import java.util.ArrayList;
import java.util.List;

import rifad.model.LoanApplication;
import rifad.persistence.NoPersistenceHandler;
import rifad.persistence.PersistenceHandler;

public class ApplicationRepository {
    // Newest application is kept first, so every list shown on screen is newest first (UC7, UC11)
    private List<LoanApplication> applications = new ArrayList<LoanApplication>();
    private int nextNumber = 1;
    private PersistenceHandler persistence;

    public ApplicationRepository() {
        this(new NoPersistenceHandler());
    }

    public ApplicationRepository(PersistenceHandler persistence) {
        this.persistence = persistence;
    }

    /** Call after an application changed (state, decision, disbursement). */
    public void update(LoanApplication application) {
        persistence.saveApplication(application);
    }

    /** Puts applications loaded from storage into memory (newest first) and continues the id numbering. */
    public void restore(List<LoanApplication> stored) {
        List<LoanApplication> sorted = new ArrayList<LoanApplication>(stored);
        // insertion sort by application id (oldest first)
        for (int i = 1; i < sorted.size(); i++) {
            LoanApplication key = sorted.get(i);
            int j = i - 1;
            while (j >= 0 && sorted.get(j).getApplicationId().compareTo(key.getApplicationId()) > 0) {
                sorted.set(j + 1, sorted.get(j));
                j--;
            }
            sorted.set(j + 1, key);
        }
        for (LoanApplication a : sorted) {
            applications.add(0, a);
            nextNumber = Math.max(nextNumber, Integer.parseInt(a.getApplicationId().substring(4)) + 1);
        }
    }

    public String generateId() {                    // "APP-0001", "APP-0002", ...
        String id = String.format("APP-%04d", nextNumber);
        nextNumber++;
        return id;
    }

    public void add(LoanApplication application) {
        applications.add(0, application);
        persistence.saveApplication(application);
    }

    public LoanApplication findById(String applicationId) {
        for (LoanApplication a : applications) {
            if (a.getApplicationId().equals(applicationId)) {
                return a;
            }
        }
        return null;
    }

    public List<LoanApplication> findByCustomer(String customerId) {
        List<LoanApplication> result = new ArrayList<LoanApplication>();
        for (LoanApplication a : applications) {
            if (a.getCustomer().getUserId().equals(customerId)) {
                result.add(a);
            }
        }
        return result;
    }

    public List<LoanApplication> findAll() {
        return new ArrayList<LoanApplication>(applications);
    }
}
