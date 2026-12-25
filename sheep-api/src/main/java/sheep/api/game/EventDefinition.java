package sheep.api.game;

/** Typed view of a game Event definition. */
public final class EventDefinition extends ContentObject {
    EventDefinition(Object raw) {
        super(raw);
    }

    public String id() { return stringField("id", ""); }

    public String title() { return stringField("title", ""); }

    public String description() { return stringField("desc", ""); }

    public String missionDescription() { return stringField("mission_desc", ""); }

    public boolean popUp() { return booleanField("popUp", false); }

    public boolean onceOnly() { return booleanField("only_once", false); }

    public boolean showInMissions() { return booleanField("show_in_missions", false); }

    public Object options() { return field("options"); }
}
