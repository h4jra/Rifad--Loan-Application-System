package rifad.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rifad.model.Customer;
import rifad.model.User;
import rifad.persistence.NoPersistenceHandler;
import rifad.persistence.PersistenceHandler;

public class UserRepository {
    private Map<String, User> users = new HashMap<String, User>();   // key = userId

    private PersistenceHandler persistence;

    public UserRepository() {
        this(new NoPersistenceHandler());
    }

    public UserRepository(PersistenceHandler persistence) {
        this.persistence = persistence;
    }

    public void addUser(User user) {
        users.put(user.getUserId(), user);
        persistence.saveUser(user);
    }

    /** Call after a stored user was changed (e.g. profile update). */
    public void update(User user) {
        persistence.saveUser(user);
    }

    /** Puts users loaded from storage into memory (does not save them again). */
    public void restore(List<User> stored) {
        for (User u : stored) {
            users.put(u.getUserId(), u);
        }
    }

    /** Next free customer id: "CUS-0001", "CUS-0002", ... (continues after the stored ones). */
    public String generateCustomerId() {
        int max = 0;
        for (String id : users.keySet()) {
            if (id.startsWith("CUS-")) {
                max = Math.max(max, Integer.parseInt(id.substring(4)));
            }
        }
        return String.format("CUS-%04d", max + 1);
    }

    public User findById(String userId) {
        return users.get(userId);
    }

    public User findByEmail(String email) {
        for (User u : users.values()) {
            if (u.getEmail().equalsIgnoreCase(email)) {
                return u;
            }
        }
        return null;
    }

    public boolean emailExists(String email) {
        return findByEmail(email) != null;
    }

    public boolean cnicExists(String cnic) {
        for (User u : users.values()) {
            if (u instanceof Customer && ((Customer) u).getCnic().equals(cnic)) {
                return true;
            }
        }
        return false;
    }

    public int count() {
        return users.size();
    }

    public List<Customer> findAllCustomers() {
        List<Customer> result = new ArrayList<Customer>();
        for (User user : users.values()) {
            if (user instanceof Customer) {
                result.add((Customer) user);
            }
        }
        // insertion sort by user id
        for (int i = 1; i < result.size(); i++) {
            Customer key = result.get(i);
            int j = i - 1;
            while (j >= 0 && result.get(j).getUserId().compareTo(key.getUserId()) > 0) {
                result.set(j + 1, result.get(j));
                j--;
            }
            result.set(j + 1, key);
        }
        return result;
    }
}
