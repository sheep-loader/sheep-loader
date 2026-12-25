package sheep.api.event;

/** Fired around {@code Game.getIncomeFromEconomy(civId)}; listeners may modify the value. */
public final class EconomyIncomeEvent {
    private final int civId;
    private float income;

    public EconomyIncomeEvent(int civId, float income) {
        this.civId = civId;
        this.income = income;
    }

    public int civId() {
        return civId;
    }

    public float income() {
        return income;
    }

    public void setIncome(float income) {
        this.income = income;
    }

    public void multiply(float factor) {
        this.income *= factor;
    }
}
