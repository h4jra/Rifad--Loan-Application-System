package rifad.controller;

import java.util.ArrayList;
import java.util.List;

import rifad.model.Customer;
import rifad.model.Decision;
import rifad.model.DisbursementLog;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;
import rifad.model.LoanType;
import rifad.repository.ApplicationRepository;
import rifad.repository.UserRepository;
import rifad.service.EligibilityService;

public class LoanApplicationController {
    private ApplicationRepository applicationRepository;
    private UserRepository userRepository;
    private EligibilityService eligibilityService;
    private DisbursementLog disbursementLog;

    // the application being filled in (between startApplication and confirmApplication)
    private Customer pendingCustomer;
    private LoanType pendingLoanType;
    private double pendingAmount;

    public LoanApplicationController(ApplicationRepository applicationRepository,
                                     UserRepository userRepository,
                                     EligibilityService eligibilityService,
                                     DisbursementLog disbursementLog) {
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.eligibilityService = eligibilityService;
        this.disbursementLog = disbursementLog;
    }

    // UC4 step 1: returns the customer so the form can prefill income and score
    public Customer startApplication(String customerId) {
        Customer customer = (Customer) userRepository.findById(customerId);
        if (customer.getMonthlyIncome() <= 0 || customer.getCreditScore() <= 0) {
            throw new IllegalStateException("Please complete your profile first");
        }
        pendingCustomer = customer;
        return customer;
    }

    // UC4 step 2: keeps the values until the customer confirms
    public void submitApplication(LoanType loanType, double requestedAmount) {
        if (requestedAmount <= 0 || Double.isNaN(requestedAmount) || Double.isInfinite(requestedAmount)) {
            throw new IllegalArgumentException("Please enter a valid loan amount");
        }
        this.pendingLoanType = loanType;
        this.pendingAmount = requestedAmount;
    }

    // UC4 step 3: creates the application, then runs UC5 (and UC6 if approved)
    public LoanApplication confirmApplication() {
        LoanApplication app = new LoanApplication(applicationRepository.generateId(),
                pendingCustomer, pendingLoanType, pendingAmount);   // Creator
        applicationRepository.add(app);
        evaluateEligibility(app.getApplicationId());
        return app;
    }

    // UC5: returns null when the evaluation could not be completed
    public Decision evaluateEligibility(String applicationId) {
        LoanApplication app = applicationRepository.findById(applicationId);
        if (app.getCurrentState().equals("Submitted")) {
            app.startReview();                          // Submitted -> Under Review
        }
        Decision decision = eligibilityService.evaluate(app);
        if (decision == null) {
            app.setNote("No rule configured");          // UC5 1a: stays Under Review
            applicationRepository.update(app);
            return null;
        }
        if (decision.isApproved()) {
            app.approve(decision);                      // Under Review -> Approved
            DisbursementRecord record = disbursementLog.schedule(app);   // UC6
            if (record != null) {
                app.disburse(record);                   // Approved -> Disbursed
            }
        } else {
            app.reject(decision);                       // Under Review -> Rejected
        }
        applicationRepository.update(app);              // save the new state, decision and disbursement
        return decision;
    }

    // UC7 (newest first)
    public List<LoanApplication> openMyApplications(String customerId) {
        return applicationRepository.findByCustomer(customerId);
    }

    // UC11 (newest first)
    public List<LoanApplication> openAllApplications() {
        return applicationRepository.findAll();
    }

    // UC11: use null or "All" for no filter on that field
    public List<LoanApplication> filterApplications(String state, String loanType) {
        List<LoanApplication> result = new ArrayList<LoanApplication>();
        for (LoanApplication a : applicationRepository.findAll()) {
            boolean stateOk = state == null || state.equals("All")
                              || a.getCurrentState().equals(state);
            boolean typeOk = loanType == null || loanType.equals("All")
                             || a.getLoanType().getName().equals(loanType);
            if (stateOk && typeOk) {
                result.add(a);
            }
        }
        return result;
    }

    public LoanApplication selectApplication(String applicationId) {
        return applicationRepository.findById(applicationId);
    }

    // UC8
    public Decision viewDecision(String applicationId) {
        LoanApplication app = applicationRepository.findById(applicationId);
        if (app.getDecision() == null) {
            throw new IllegalStateException("A decision is not available yet");
        }
        return app.getDecision();
    }
}
