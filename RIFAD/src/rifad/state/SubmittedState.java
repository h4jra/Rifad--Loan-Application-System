package rifad.state;

import rifad.model.LoanApplication;

public class SubmittedState extends AbstractApplicationState {

    @Override
    public String getName() { return "Submitted"; }

    @Override
    public void startReview(LoanApplication app) {
        app.changeState(new UnderReviewState());
    }
}
