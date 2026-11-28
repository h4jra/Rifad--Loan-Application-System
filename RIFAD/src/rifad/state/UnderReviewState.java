package rifad.state;

import rifad.model.Decision;
import rifad.model.LoanApplication;

public class UnderReviewState extends AbstractApplicationState {

    @Override
    public String getName() { return "Under Review"; }

    @Override
    public void approve(LoanApplication app, Decision decision) {
        app.setDecision(decision);
        app.changeState(new ApprovedState());
    }

    @Override
    public void reject(LoanApplication app, Decision decision) {
        app.setDecision(decision);
        app.changeState(new RejectedState());
    }
}
