package rifad.controller;

import rifad.model.Customer;
import rifad.model.User;
import rifad.repository.UserRepository;

public class AuthController {
    private UserRepository userRepository;
    private User currentUser;

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // UC1
    public Customer submitRegistration(String fullName, String cnic, String email, String phone,
                                       String password, double monthlyIncome, int creditScore) {
        if (Validator.isBlank(fullName) || Validator.isBlank(cnic) || Validator.isBlank(email)
                || Validator.isBlank(phone) || Validator.isBlank(password)
                || !Validator.isValidCnic(cnic) || !Validator.isValidEmail(email)
                || !Validator.isValidPhone(phone) || !Validator.isValidIncome(monthlyIncome)
                || !Validator.isValidCreditScore(creditScore)) {
            throw new IllegalArgumentException("Please fill all fields correctly");
        }
        if (!Validator.isValidPassword(password)) {
            throw new IllegalArgumentException(
                    "Password must be at least 8 characters and include a letter and a digit");
        }
        String cleanCnic = cnic.trim().replace("-", "");
        if (userRepository.emailExists(email.trim()) || userRepository.cnicExists(cleanCnic)) {
            throw new IllegalArgumentException("An account with these details already exists");
        }

        String id = userRepository.generateCustomerId();
        Customer customer = new Customer(id, fullName.trim(), email.trim(), password,
                                         cleanCnic, phone.trim(), monthlyIncome, creditScore);
        userRepository.addUser(customer);
        return customer;
    }

    // UC2
    public User verifyUser(String email, String password) {
        if (Validator.isBlank(email) || Validator.isBlank(password)) {
            throw new IllegalArgumentException("Please fill in both email and password");
        }
        User user = userRepository.findByEmail(email.trim());
        if (user == null) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        if (user.isLocked()) {
            throw new IllegalStateException("Too many attempts. Login is locked for 5 minutes");
        }
        if (!user.passwordMatches(password)) {
            user.recordFailedAttempt();
            if (user.isLocked()) {
                throw new IllegalStateException("Too many attempts. Login is locked for 5 minutes");
            }
            throw new IllegalArgumentException("Invalid email or password");
        }
        user.resetFailedAttempts();
        currentUser = user;
        return user;
    }

    public User getCurrentUser() { return currentUser; }

    public void logout() { currentUser = null; }
}
