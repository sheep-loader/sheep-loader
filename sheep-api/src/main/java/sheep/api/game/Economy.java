package sheep.api.game;

import sheep.api.core.GameReflect;

/** Convenience view over one civilization's budget fields. Main thread only. */
public final class Economy {
    private final Civilization civ;

    private Economy(Civilization civ) {
        this.civ = civ;
    }

    public static Economy of(int civId) {
        Civilization c = Civilization.find(civId);
        return c == null ? null : new Economy(c);
    }

    public Civilization civilization() {
        return civ;
    }

    public float income() {
        return civ.monthlyIncome();
    }

    public float expenses() {
        return civ.monthlyExpenses();
    }

    public float balance() {
        return civ.monthlyIncome() - civ.monthlyExpenses();
    }

    public float treasury() {
        return civ.gold();
    }

    public float armyMaintenance() {
        return civ.armyMaintenance();
    }

    public float loansCost() {
        return GameReflect.floatField(civ.unwrap(), "fLoansCost", 0F);
    }

    public int loansCount() {
        return civ.loanCount();
    }

    public java.util.List<LoanInfo> loans() {
        return civ.loans();
    }
}
