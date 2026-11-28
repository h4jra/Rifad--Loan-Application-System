package rifad.model;

import java.time.LocalDateTime;

public class StateHistoryEntry {
    private String state;
    private LocalDateTime changedAt;

    public StateHistoryEntry(String state) {
        this.state = state;
        this.changedAt = LocalDateTime.now();
    }

    public StateHistoryEntry(String state, LocalDateTime changedAt) {   // re-creates a stored entry
        this.state = state;
        this.changedAt = changedAt;
    }

    public String getState()            { return state; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
