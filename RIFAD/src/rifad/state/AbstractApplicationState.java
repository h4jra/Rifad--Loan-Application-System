package rifad.state;

import rifad.model.Decision;
import rifad.model.DisbursementRecord;
import rifad.model.LoanApplication;

/**
 * Abstract parent of the five states. Every action is refused (and logged) here. A concrete state
 * overrides only the moves it allows (inheritance + method overriding).
 */
public abstract class AbstractApplicationState implements ApplicationState {

    public void startReview(LoanApplication app) {
        refuse(app, "startReview", "Cannot start review");
    }

    public void approve(LoanApplication app, Decision decision) {
        refuse(app, "approve", "Cannot approve");
    }

    public void reject(LoanApplication app, Decision decision) {
        refuse(app, "reject", "Cannot reject");
    }

    public void disburse(LoanApplication app, DisbursementRecord record) {
        refuse(app, "disburse", "Cannot disburse");
    }

    private void refuse(LoanApplication app, String action, String message) {
        System.out.println("[LOG] Invalid transition: " + action + " on " + app.getApplicationId()
                + " while " + getName());
        throw new IllegalStateException(message + " when application is " + getName());
    }
}
