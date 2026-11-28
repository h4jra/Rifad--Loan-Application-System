package rifad.model;

import java.util.Map;

public class Customer extends User {
    private String cnic;
    private String phone;
    private double monthlyIncome;
    private int creditScore;

    public Customer(String userId, String fullName, String email, String plainPassword,
                    String cnic, String phone, double monthlyIncome, int creditScore) {
        super(userId, fullName, email, plainPassword);
        this.cnic = cnic;
        this.phone = phone;
        this.monthlyIncome = monthlyIncome;
        this.creditScore = creditScore;
    }

    /** Re-creates a stored customer (passwordHash is the stored hash). */
    public Customer(String userId, String fullName, String email, String passwordHash,
                    String cnic, String phone, double monthlyIncome, int creditScore, boolean alreadyHashed) {
        super(userId, fullName, email, passwordHash, alreadyHashed);
        this.cnic = cnic;
        this.phone = phone;
        this.monthlyIncome = monthlyIncome;
        this.creditScore = creditScore;
    }

    @Override
    public Map<String, Object> toRecord() {
        Map<String, Object> record = super.toRecord();
        record.put("cnic", cnic);
        record.put("phone", phone);
        record.put("monthly_income", monthlyIncome);
        record.put("credit_score", creditScore);
        return record;
    }

    public void updateProfile(String email, String phone, double monthlyIncome, int creditScore) {
        setEmail(email);
        this.phone = phone;
        this.monthlyIncome = monthlyIncome;
        this.creditScore = creditScore;
    }

    @Override
    public String getRole() {
        return "Customer";
    }

    public String getCnic()          { return cnic; }
    public String getPhone()         { return phone; }
    public double getMonthlyIncome() { return monthlyIncome; }
    public int getCreditScore()      { return creditScore; }
}
