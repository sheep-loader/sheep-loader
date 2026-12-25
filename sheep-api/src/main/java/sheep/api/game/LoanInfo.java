package sheep.api.game;

import sheep.api.core.GameReflect;

/** Read-only view of one game loan. */
public final class LoanInfo {
    private final Object raw;

    LoanInfo(Object raw) {
        this.raw = raw;
    }

    public Object unwrap() {
        return raw;
    }

    public float remainingValue() {
        Object v = GameReflect.call(raw, "getLoanValueLeft", new Class<?>[0]);
        if (v instanceof Number) return ((Number) v).floatValue();
        return GameReflect.floatField(raw, "fLoanValue", 0F);
    }

    public float originalValue() {
        return GameReflect.floatField(raw, "fLoanValue", 0F);
    }

    public float interestPerMonth() {
        return GameReflect.floatField(raw, "fInterestPerMonth", 0F);
    }

    public int expiresTurn() {
        return GameReflect.intField(raw, "iExpires_TurnID", -1);
    }
}
