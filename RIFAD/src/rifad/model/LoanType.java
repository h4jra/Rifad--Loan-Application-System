package rifad.model;

public class LoanType {
    private String name;       // "Auto", "Personal" or "Home"

    public LoanType(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof LoanType)) return false;
        return name.equals(((LoanType) o).name);
    }

    @Override
    public int hashCode() { return name.hashCode(); }

    @Override
    public String toString() { return name; }
}
