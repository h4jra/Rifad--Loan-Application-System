package rifad.model;

public class Admin extends User {

    public Admin(String userId, String fullName, String email, String plainPassword) {
        super(userId, fullName, email, plainPassword);
    }

    public Admin(String userId, String fullName, String email, String passwordHash, boolean alreadyHashed) {
        super(userId, fullName, email, passwordHash, alreadyHashed);
    }

    @Override
    public String getRole() {
        return "Admin";
    }
}
