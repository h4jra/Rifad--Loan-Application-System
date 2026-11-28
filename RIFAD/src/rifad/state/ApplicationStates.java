package rifad.state;

/** Factory: turns a stored state name back into its State object (used when loading from storage). */
public final class ApplicationStates {

    private ApplicationStates() { }

    public static ApplicationState fromName(String name) {
        if (name.equals("Submitted")) {
            return new SubmittedState();
        } else if (name.equals("Under Review")) {
            return new UnderReviewState();
        } else if (name.equals("Approved")) {
            return new ApprovedState();
        } else if (name.equals("Rejected")) {
            return new RejectedState();
        } else if (name.equals("Disbursed")) {
            return new DisbursedState();
        }
        throw new IllegalArgumentException("Unknown application state: " + name);
    }
}
