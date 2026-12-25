package sheep.loader.adapter;

import sheep.loader.json.Json;
import sheep.loader.util.Hashes;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Generates an adapter descriptor for an arbitrary Age of History 3 executable
 * by verifying the target classes and method descriptors used by the core
 * hooks. This lets the loader adapt to newer game builds as long as the
 * hooked classes/methods still exist with compatible signatures.
 */
public final class AdapterGenerator {
    private static final String[] TARGET_CLASSES = {
            "aoc/kingdoms/lukasz/jakowski/AA_Game",
            "aoc/kingdoms/lukasz/jakowski/FileManager",
            "aoc/kingdoms/lukasz/jakowski/Game_Calendar",
            "aoc/kingdoms/lukasz/jakowski/GameThreads/GameThread",
            "aoc/kingdoms/lukasz/jakowski/SaveLoad/SaveGameManager",
            "aoc/kingdoms/lukasz/menus/LoadSave/Menu_LoadSavedGame",
            "aoc/kingdoms/lukasz/menu/MenuManager",
            "aoc/kingdoms/lukasz/menu/Menu",
            "aoc/kingdoms/lukasz/map/diplomacy/DiplomacyManager",
            "aoc/kingdoms/lukasz/map/province/Province",
            "aoc/kingdoms/lukasz/map/civilization/Civilization",
            "aoc/kingdoms/lukasz/map/map/MapScenarios",
            "aoc/kingdoms/lukasz/menus/NewGame/NewGame",
            "aoc/kingdoms/lukasz/map/province/data/ProvinceData4",
            "aoc/kingdoms/lukasz/map/LawsManager",
            "aoc/kingdoms/lukasz/events/EventsManager",
            "aoc/kingdoms/lukasz/jakowski/AI/AI_Manager",
            "aoc/kingdoms/lukasz/map/battles/BattleManager",
            "aoc/kingdoms/lukasz/map/battles/Battle",
            "aoc/kingdoms/lukasz/map/PeaceTreaty",
            "aoc/kingdoms/lukasz/events/Event",
            "aoc/kingdoms/lukasz/events/EventOption"
    };

    private static final class HookSpec {
        final String id;
        final String cls;
        final String method;
        final String desc;
        final String at;
        final String handler;
        final boolean required;

        HookSpec(String id, String cls, String method, String desc, String at, String handler, boolean required) {
            this.id = id;
            this.cls = cls;
            this.method = method;
            this.desc = desc;
            this.at = at;
            this.handler = handler;
            this.required = required;
        }
    }

    private static final String AA_GAME = TARGET_CLASSES[0];
    private static final String FILE_MANAGER = TARGET_CLASSES[1];
    private static final String CAL = TARGET_CLASSES[2];
    private static final String THREAD = TARGET_CLASSES[3];
    private static final String SAVE = TARGET_CLASSES[4];
    private static final String LOAD = TARGET_CLASSES[5];
    private static final String MENU_MANAGER = TARGET_CLASSES[6];
    private static final String MENU = TARGET_CLASSES[7];
    private static final String DIPLOMACY = TARGET_CLASSES[8];
    private static final String PROVINCE = TARGET_CLASSES[9];
    private static final String CIV = TARGET_CLASSES[10];
    private static final String MAP_SCENARIOS = TARGET_CLASSES[11];
    private static final String NEW_GAME = TARGET_CLASSES[12];
    private static final String PROVINCE_DATA4 = TARGET_CLASSES[13];
    private static final String LAWS_MANAGER = TARGET_CLASSES[14];
    private static final String EVENTS_MANAGER = TARGET_CLASSES[15];
    private static final String AI_MANAGER = TARGET_CLASSES[16];
    private static final String BATTLE_MANAGER = TARGET_CLASSES[17];
    private static final String BATTLE = TARGET_CLASSES[18];
    private static final String PEACE_TREATY = TARGET_CLASSES[19];
    private static final String EVENT = TARGET_CLASSES[20];
    private static final String EVENT_OPTION = TARGET_CLASSES[21];

    private static final String VIEW_DESC = "(Laoc/kingdoms/lukasz/menu/View;)V";

    private static final List<HookSpec> HOOKS = Arrays.asList(
            new HookSpec("core.files", AA_GAME, "create", "()V", "ENTRY", "onGameCreate", true),
            new HookSpec("core.files", FILE_MANAGER, "loadFile", "(Ljava/lang/String;)Lcom/badlogic/gdx/files/FileHandle;", "ENTRY", "resolveFile", true),
            new HookSpec("core.game_ready", AA_GAME, "create", "()V", "RETURN", "onGameReady", true),
            new HookSpec("event.frame", AA_GAME, "render", "()V", "RETURN", "onFrame", false),
            new HookSpec("event.shutdown", AA_GAME, "dispose", "()V", "ENTRY", "onDispose", false),
            new HookSpec("event.date", CAL, "updateDateNextTurn", "()V", "RETURN", "onDateChanged", false),
            new HookSpec("event.month", THREAD, "updateNewMonth", "()V", "RETURN", "onMonthChanged", false),
            new HookSpec("event.year", THREAD, "updateNewYear", "()V", "RETURN", "onYearChanged", false),
            new HookSpec("event.turn", CAL, "nextDays", "(I)V", "ENTRY", "onTurnBefore", false),
            new HookSpec("event.turn", CAL, "nextDays", "(I)V", "RETURN", "onTurnAfter", false),
            new HookSpec("event.save", SAVE, "Save_1", "()V", "ENTRY", "onSaveBefore", false),
            new HookSpec("event.save", SAVE, "Save_1", "()V", "RETURN", "onSaveAfter", false),
            new HookSpec("event.load", LOAD, "loadAction", "()V", "ENTRY", "onLoadBefore", false),
            new HookSpec("event.scenario", MAP_SCENARIOS, "loadScenario_64", "()V", "RETURN", "onScenarioLoaded", false),
            new HookSpec("event.newgame", NEW_GAME, "initNewGame", "()V", "RETURN", "onGameInitialized", false),
            new HookSpec("event.menu", MENU_MANAGER, "setViewID", VIEW_DESC, "RETURN", "onMenuViewChanged", false),
            new HookSpec("event.menu", MENU_MANAGER, "setViewIDWithoutAnimation", VIEW_DESC, "RETURN", "onMenuViewChanged", false),
            new HookSpec("event.menu", MENU, "actionElement", "(I)V", "ENTRY", "onMenuElementAction", false),
            new HookSpec("event.war", DIPLOMACY, "declareWar", "(IIZLjava/util/List;Z)Z", "RETURN", "onDeclareWarResult", false),
            new HookSpec("event.peace", DIPLOMACY, "whitePeace", "(Ljava/lang/String;)Z", "RETURN", "onPeaceResult", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addAlliance", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "removeAlliance", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addTruce", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "removeTruce", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addNonAggressionPact", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "removeNonAggressionPact", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addMilitaryAccess", "(II)Z", "RETURN", "onDiplomacyAccessResult", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "removeMilitaryAccess", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addGuarantee", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "removeGuarantee", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.diplomacy", DIPLOMACY, "addVassal", "(II)V", "RETURN", "onDiplomacyAction", false),
            new HookSpec("event.building", PROVINCE, "addBuildingConstruction", "(II)Z", "RETURN", "onBuildingQueuedResult", false),
            new HookSpec("event.building", PROVINCE, "addNewBuilding", "(Laoc/kingdoms/lukasz/map/province/ProvinceConstructedBuilding;)V", "ENTRY", "onBuildingCompleted", false),
            new HookSpec("event.recruit", CIV, "recruitArmy", "(Laoc/kingdoms/lukasz/map/army/ArmyRecruit;)Z", "RETURN", "onRecruitQueuedResult", false),
            new HookSpec("event.army", CIV, "newMove", "(IILjava/lang/String;IZ)Z", "RETURN", "onArmyMoveOrderedResult", false),
            // 0.8.5 before/cancellable hooks and additional notifications
            new HookSpec("event.war.before", DIPLOMACY, "declareWar", "(IIZLjava/util/List;Z)Z", "ENTRY", "onDeclareWarBefore", false),
            new HookSpec("event.building.queue.before", PROVINCE, "addBuildingConstruction", "(II)Z", "ENTRY", "onBuildingQueueBefore", false),
            new HookSpec("event.building.canceled", PROVINCE, "cancelBuildingConstruction", "(III)Z", "RETURN", "onBuildingCanceledResult", false),
            new HookSpec("event.building.destroyed", PROVINCE, "destroyBuilding", "(II)V", "RETURN", "onBuildingDestroyed", false),
            new HookSpec("event.recruit.before", CIV, "recruitArmy", "(Laoc/kingdoms/lukasz/map/army/ArmyRecruit;)Z", "ENTRY", "onRecruitBefore", false),
            new HookSpec("event.army.move.before", CIV, "newMove", "(IILjava/lang/String;IZ)Z", "ENTRY", "onArmyMoveBefore", false),
            new HookSpec("event.loan.taken", CIV, "takeLoan", "()Z", "RETURN", "onLoanTakenResult", false),
            new HookSpec("event.loan.repaid", CIV, "repayLoan", "(I)Z", "RETURN", "onLoanRepaidResult", false),
            new HookSpec("event.technology.researched", CIV, "setTechnologyResearched", "(IZ)V", "RETURN", "onTechnologyResearched", false),
            new HookSpec("event.research.changed", CIV, "setActiveTechResearch", "(I)V", "RETURN", "onResearchChanged", false),
            new HookSpec("event.province.owner.before", PROVINCE, "setCivID_RemoveOldAddNewToCiv", "(I)V", "ENTRY", "onProvinceOwnerBefore", false),
            new HookSpec("event.province.controller.changed", PROVINCE, "setOccupiedByCivID", "(I)V", "ENTRY", "onProvinceControllerChange", false),
            new HookSpec("event.menu.right_click", MENU, "actionElementPPM", "(I)V", "ENTRY", "onMenuElementRightClick", false),
            new HookSpec("event.menu.hover", MENU_MANAGER, "actionMove", "(II)Z", "ENTRY", "onMenuMouseMove", false),
            new HookSpec("event.battle.started", PROVINCE, "startBattle", "()V", "ENTRY", "onBattleStart", false),
            new HookSpec("event.battle.ended", PROVINCE, "updateArmy_BattleSummary", "(Ljava/lang/String;)V", "RETURN", "onBattleEnded", false),
            new HookSpec("event.siege.status", PROVINCE_DATA4, "setIsUnderSiege_Just", "(Z)V", "ENTRY", "onSiegeStatus", false),
            new HookSpec("event.siege.progress", PROVINCE_DATA4, "setSiegeProgress", "(F)V", "RETURN", "onSiegeProgress", false),
            new HookSpec("event.law.adopted", LAWS_MANAGER, "adoptReform", "(III)Z", "RETURN", "onLawAdoptedResult", false),
            new HookSpec("event.event.decision", EVENTS_MANAGER, "takeEventDecision", "(IIII)V", "ENTRY", "onEventDecision", false),
            new HookSpec("event.ai.update", AI_MANAGER, "updateAll", "()V", "ENTRY", "onAiUpdate", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_BuildInvest", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_RecruitArmy", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_RecruitGenerals", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_CoresReligion", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_MoveUnits", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.ai.decision", AI_MANAGER, "update_ReorganizeArmiesAtPeace", "(I)V", "ENTRY", "onAiDecisionBefore", false),
            new HookSpec("event.battle.created", BATTLE_MANAGER, "addBattle", "(Laoc/kingdoms/lukasz/map/battles/Battle;)V", "ENTRY", "onBattleCreated", false),
            new HookSpec("event.battle.update", BATTLE, "updateBattle", "()V", "ENTRY", "onBattleUpdate", false),
            new HookSpec("event.peace.treaty.before", PEACE_TREATY, "enforceDemands", "(Z)Z", "ENTRY", "onPeaceTreatyEnforceBefore", false),
            new HookSpec("event.event.trigger", EVENT, "runTriggers", "(I)Z", "RETURN", "onEventTriggerResult", false),
            new HookSpec("event.event.outcome.before", EVENT_OPTION, "executeOutcome", "(I)V", "ENTRY", "onEventOutcomeBefore", false)
    );

    public static final class Result {
        public boolean supported;
        public String json;
        public String adapterId;
        public String exeSha256;
        public final List<String> missingRequired = new ArrayList<String>();
        public final List<String> missingOptional = new ArrayList<String>();
        public final List<String> errors = new ArrayList<String>();

        Result(boolean supported, String json, String adapterId, String exeSha256) {
            this.supported = supported;
            this.json = json;
            this.adapterId = adapterId;
            this.exeSha256 = exeSha256;
        }
    }

    private AdapterGenerator() {
    }

    public static Result generate(Path exe) {
        if (exe == null || !Files.isRegularFile(exe)) {
            Result r = new Result(false, null, null, null);
            r.errors.add("game archive not found: " + exe);
            return r;
        }
        String exeSha;
        long exeSize;
        try {
            exeSha = Hashes.sha256Hex(exe);
            exeSize = Files.size(exe);
        } catch (IOException e) {
            Result r = new Result(false, null, null, null);
            r.errors.add("unable to read game archive: " + e.getMessage());
            return r;
        }
        String shortSha = exeSha.substring(0, 12);
        String adapterId = "aoh3-win32-auto-" + shortSha;
        Result result = new Result(true, null, adapterId, exeSha);
        Map<String, String> classHashes = new LinkedHashMap<String, String>();
        Map<String, Set<String>> classMethods = new LinkedHashMap<String, Set<String>>();
        try (ZipFile zip = new ZipFile(exe.toFile())) {
            for (String cls : TARGET_CLASSES) {
                ZipEntry entry = zip.getEntry(cls + ".class");
                if (entry == null) {
                    boolean requiredClass = cls.equals(AA_GAME) || cls.equals(FILE_MANAGER);
                    String msg = "missing class " + cls;
                    if (requiredClass) {
                        result.missingRequired.add(msg);
                    } else {
                        result.missingOptional.add(msg);
                    }
                    continue;
                }
                byte[] bytes;
                try (InputStream in = zip.getInputStream(entry)) {
                    bytes = readAll(in);
                }
                classHashes.put(cls, Hashes.sha256Hex(bytes));
                try {
                    classMethods.put(cls, parseMethodKeys(bytes));
                } catch (IOException e) {
                    result.errors.add("unable to parse class " + cls + ": " + e.getMessage());
                    result.missingRequired.add("invalid class file " + cls);
                }
            }
        } catch (IOException e) {
            result.errors.add("unable to open game archive as zip/jar: " + e.getMessage());
        }

        List<Object> hooks = new ArrayList<Object>();
        Set<String> missingClassReported = new LinkedHashSet<String>();
        for (HookSpec h : HOOKS) {
            Set<String> methods = classMethods.get(h.cls);
            boolean classPresent = classHashes.containsKey(h.cls);
            boolean found = methods != null && methods.contains(h.method + h.desc);
            if (found) {
                Map<String, Object> obj = new LinkedHashMap<String, Object>();
                obj.put("id", h.id);
                obj.put("class", h.cls);
                obj.put("method", h.method);
                obj.put("desc", h.desc);
                obj.put("at", h.at);
                obj.put("handler", h.handler);
                obj.put("required", Boolean.valueOf(h.required));
                hooks.add(obj);
            } else {
                String desc = h.cls + "#" + h.method + h.desc + " -> " + h.handler;
                if (!classPresent) {
                    // missing class already reported once above
                    if (h.required) {
                        missingClassReported.add(h.cls);
                        if (!result.missingRequired.contains("missing class " + h.cls)) {
                            result.missingRequired.add("missing class " + h.cls);
                        }
                    }
                } else if (h.required) {
                    result.missingRequired.add("missing required method " + desc);
                } else {
                    result.missingOptional.add("missing optional method " + desc);
                }
            }
        }
        boolean supported = result.errors.isEmpty() && result.missingRequired.isEmpty()
                && classMethods.containsKey(AA_GAME) && classMethods.containsKey(FILE_MANAGER)
                && classHashes.size() >= 2;
        if (!supported) {
            result.supported = false;
            result.json = null;
            return result;
        }

        Map<String, Object> root = new LinkedHashMap<String, Object>();
        root.put("schema", Long.valueOf(1));
        root.put("adapterId", adapterId);
        root.put("gameVersion", adapterId);
        root.put("displayName", "Age of History 3 (auto adapter " + shortSha + ")");
        root.put("exeSha256", exeSha);
        root.put("exeSize", Long.valueOf(exeSize));
        root.put("loaderApi", Adapter.API_VERSION);
        root.put("classHashes", classHashes);
        root.put("hooks", hooks);
        result.supported = true;
        result.json = Json.stringify(root, true);
        return result;
    }

    /** Generates and writes the adapter to a file; returns the generation result. */
    public static Result generateToFile(Path exe, Path output) {
        Result r = generate(exe);
        if (!r.supported) {
            return r;
        }
        try {
            if (output.getParent() != null) {
                Files.createDirectories(output.getParent());
            }
            Files.write(output, r.json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            r.supported = false;
            r.errors.add("unable to write adapter: " + e.getMessage());
            return r;
        }
        return r;
    }

    /**
     * Resolves a bundled adapter, then an adapter previously written under
     * {@code sheep-mod/.sheep/adapters/<sha>.json}, then tries auto-generation.
     * Returns null when the executable cannot be supported.
     */
    public static Adapter resolveAdapter(Path gameDir, Path exe, ClassLoader resourceLoader) {
        try {
            if (exe == null || !Files.isRegularFile(exe)) {
                return null;
            }
            String sha = Hashes.sha256Hex(exe);
            Adapter bundled = Adapter.forExe(resourceLoader, sha);
            if (bundled != null) {
                return bundled;
            }
            if (gameDir != null) {
                Path disk = gameDir.resolve("sheep-mod").resolve(".sheep").resolve("adapters").resolve(sha + ".json");
                if (Files.isRegularFile(disk)) {
                    try {
                        Adapter a = Adapter.fromJson(new String(Files.readAllBytes(disk), StandardCharsets.UTF_8));
                        if (a.exeSha256 != null && a.exeSha256.equalsIgnoreCase(sha)) {
                            return a;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
            Result r = generate(exe);
            if (r.supported) {
                return Adapter.fromJson(r.json);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Minimal class-file parser (no ASM dependency, usable from installer)
    // ------------------------------------------------------------------

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    static Set<String> parseMethodKeys(byte[] classBytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes));
        if (in.readInt() != 0xCAFEBABE) {
            throw new IOException("bad class magic");
        }
        in.readUnsignedShort(); // minor
        in.readUnsignedShort(); // major
        int cpCount = in.readUnsignedShort();
        String[] utf8 = new String[cpCount];
        for (int i = 1; i < cpCount; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1: // Utf8
                    utf8[i] = in.readUTF();
                    break;
                case 3:
                case 4:
                case 9:
                case 10:
                case 11:
                case 12:
                case 17:
                case 18:
                    skipFully(in, 4);
                    break;
                case 5:
                case 6:
                    skipFully(in, 8);
                    i++;
                    break;
                case 7:
                case 8:
                case 16:
                case 19:
                case 20:
                    skipFully(in, 2);
                    break;
                case 15:
                    skipFully(in, 3);
                    break;
                default:
                    throw new IOException("unknown constant pool tag " + tag);
            }
        }
        in.readUnsignedShort(); // access
        in.readUnsignedShort(); // this
        in.readUnsignedShort(); // super
        int interfaces = in.readUnsignedShort();
        skipFully(in, interfaces * 2);
        int fields = in.readUnsignedShort();
        for (int i = 0; i < fields; i++) {
            in.readUnsignedShort(); // access
            in.readUnsignedShort(); // name
            in.readUnsignedShort(); // desc
            skipAttributes(in);
        }
        int methods = in.readUnsignedShort();
        Set<String> keys = new LinkedHashSet<String>();
        for (int i = 0; i < methods; i++) {
            in.readUnsignedShort(); // access
            int nameIdx = in.readUnsignedShort();
            int descIdx = in.readUnsignedShort();
            String name = nameIdx > 0 && nameIdx < utf8.length ? utf8[nameIdx] : null;
            String desc = descIdx > 0 && descIdx < utf8.length ? utf8[descIdx] : null;
            if (name != null && desc != null) {
                keys.add(name + desc);
            }
            skipAttributes(in);
        }
        return keys;
    }

    private static void skipAttributes(DataInputStream in) throws IOException {
        int count = in.readUnsignedShort();
        for (int i = 0; i < count; i++) {
            in.readUnsignedShort(); // name index
            long len = in.readInt() & 0xFFFFFFFFL;
            skipFully(in, len);
        }
    }

    private static void skipFully(DataInputStream in, long bytes) throws IOException {
        long remaining = bytes;
        while (remaining > 0) {
            long skipped = in.skip(remaining);
            if (skipped <= 0) {
                if (in.read() == -1) {
                    throw new IOException("unexpected end of class file");
                }
                skipped = 1;
            }
            remaining -= skipped;
        }
    }
}
