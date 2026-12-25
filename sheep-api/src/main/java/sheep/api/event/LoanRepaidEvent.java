package sheep.api.event;

/** Fired after Civilization.repayLoan succeeds. */
public final class LoanRepaidEvent {
    private final int civId;
    private final int loanIndex;

    public LoanRepaidEvent(int civId, int loanIndex) {
        this.civId = civId;
        this.loanIndex = loanIndex;
    }

    public int civId() { return civId; }
    public int loanIndex() { return loanIndex; }
}
