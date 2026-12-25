package sheep.api.game;

/** Typed view of TechnologyTree$Technology. */
public final class TechnologyType extends ContentObject {
    private final int index;

    TechnologyType(int index, Object raw) {
        super(raw);
        this.index = index;
    }

    /** Index in TechnologyTree.lTechnology (use for API calls); {@link #gameId()} is the game's ID field. */
    public int index() { return index; }

    public int gameId() { return intField("ID", index); }

    public String name() { return stringField("Name", ""); }

    public int researchCost() {
        Object v = callSafe("getResearchCost", null, new Object[0]);
        if (v instanceof Number) return ((Number) v).intValue();
        return intField("ResearchCost", 0);
    }

    public int requiredTech() { return intField("RequiredTech", -1); }

    public int requiredTech2() { return intField("RequiredTech2", -1); }

    public boolean repeatable() { return booleanField("Repeatable", false); }

    public boolean unlocksNukes() { return booleanField("UnlocksNukes", false); }
}
