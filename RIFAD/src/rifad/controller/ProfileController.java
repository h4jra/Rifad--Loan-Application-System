package rifad.controller;

import java.util.List;

import rifad.model.Customer;
import rifad.model.User;
import rifad.repository.UserRepository;

public class ProfileController {
    private UserRepository userRepository;

    public ProfileController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Customer openProfile(String customerId) {
        return (Customer) userRepository.findById(customerId);
    }

    public Customer updateProfile(String customerId, String email, String phone,
                                  double monthlyIncome, int creditScore) {
        if (!Validator.isValidEmail(email) || !Validator.isValidPhone(phone)
                || !Validator.isValidIncome(monthlyIncome)
                || !Validator.isValidCreditScore(creditScore)) {
            throw new IllegalArgumentException("Please enter valid values in all fields");
        }
        Customer customer = (Customer) userRepository.findById(customerId);
        User other = userRepository.findByEmail(email.trim());
        if (other != null && !other.getUserId().equals(customerId)) {
            throw new IllegalArgumentException("This email is already in use");
        }
        customer.updateProfile(email.trim(), phone.trim(), monthlyIncome, creditScore);
        userRepository.update(customer);
        return customer;
    }

    // Admin: list of all registered customers
    public List<Customer> openAllCustomers() {
        return userRepository.findAllCustomers();
    }
}
