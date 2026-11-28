package rifad.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rifad.model.Decision;
import rifad.model.LoanApplication;
import rifad.model.LoanType;
import rifad.persistence.NoPersistenceHandler;
import rifad.persistence.PersistenceHandler;
import rifad.strategy.AutoLoanRule;
import rifad.strategy.EligibilityStrategy;
import rifad.strategy.EligibilityRule;
import rifad.strategy.HomeLoanRule;
import rifad.strategy.PersonalLoanRule;

/** Context of the Strategy pattern: the strategy is chosen by loan type, set with setStrategy, then executed. */
public class EligibilityService {
    private EligibilityStrategy strategy;
    private Map<String, EligibilityRule> rules = new LinkedHashMap<String, EligibilityRule>();

    private PersistenceHandler persistence;

    public EligibilityService() {
        this(new NoPersistenceHandler());
    }

    public EligibilityService(PersistenceHandler persistence) {
        this.persistence = persistence;
        rules.put("Auto", new AutoLoanRule());
        rules.put("Personal", new PersonalLoanRule());
        rules.put("Home", new HomeLoanRule());
        // rule values the admin saved earlier replace the defaults
        for (Map.Entry<String, double[]> saved : persistence.loadRules().entrySet()) {
            EligibilityRule rule = rules.get(saved.getKey());
            if (rule != null) {
                rule.updateParameters((int) saved.getValue()[0], saved.getValue()[1]);
            }
        }
    }

    // Returns null when no rule exists for the loan type (UC5 1a: stays Under Review)
    public Decision evaluate(LoanApplication application) {
        EligibilityRule rule = rules.get(application.getLoanType().getName());
        if (rule == null) {
            return null;
        }
        setStrategy(rule);
        return strategy.evaluate(application);
    }

    // The client (this service) sets the strategy before using it (SDA Lec 15)
    public void setStrategy(EligibilityStrategy strategy) {
        this.strategy = strategy;
    }

    public List<EligibilityRule> getAllRules() {
        return new ArrayList<EligibilityRule>(rules.values());
    }

    public void updateRule(LoanType loanType, int minCreditScore, double maxAmountMultiplier) {
        EligibilityRule rule = rules.get(loanType.getName());
        if (rule != null) {
            rule.updateParameters(minCreditScore, maxAmountMultiplier);
            persistence.saveRule(loanType.getName(), minCreditScore, maxAmountMultiplier);
        }
    }
}
