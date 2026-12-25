package sheep.loader.asm;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.AdviceAdapter;
import sheep.loader.SheepRuntime;
import sheep.loader.util.Hashes;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies the version adapter's bytecode hooks at class-load time. Only
 * classes with an expected hash in the adapter are transformed; the original
 * game files are never written.
 */
public final class HookTransformer implements ClassFileTransformer {
    private static final String HOOKS = "sheep/loader/hooks/SheepHooks";
    private static final String FILE_HANDLE = "Lcom/badlogic/gdx/files/FileHandle;";
    private static final String FILE_DESC = "(Ljava/lang/String;)Lcom/badlogic/gdx/files/FileHandle;";

    private static final String AA_GAME = "aoc/kingdoms/lukasz/jakowski/AA_Game";
    private static final String FILE_MANAGER = "aoc/kingdoms/lukasz/jakowski/FileManager";
    private static final String GAME_CALENDAR = "aoc/kingdoms/lukasz/jakowski/Game_Calendar";
    private static final String GAME_THREAD = "aoc/kingdoms/lukasz/jakowski/GameThreads/GameThread";
    private static final String SAVE_GAME_MANAGER = "aoc/kingdoms/lukasz/jakowski/SaveLoad/SaveGameManager";
    private static final String MENU_LOAD_SAVED_GAME = "aoc/kingdoms/lukasz/menus/LoadSave/Menu_LoadSavedGame";
    private static final String MENU_MANAGER = "aoc/kingdoms/lukasz/menu/MenuManager";
    private static final String MENU = "aoc/kingdoms/lukasz/menu/Menu";
    private static final String DIPLOMACY_MANAGER = "aoc/kingdoms/lukasz/map/diplomacy/DiplomacyManager";
    private static final String PROVINCE = "aoc/kingdoms/lukasz/map/province/Province";
    private static final String CIVILIZATION = "aoc/kingdoms/lukasz/map/civilization/Civilization";
    private static final String NEW_GAME = "aoc/kingdoms/lukasz/menus/NewGame/NewGame";
    private static final String MAP_SCENARIOS = "aoc/kingdoms/lukasz/map/map/MapScenarios";
    private static final String STEAM_MANAGER = "aoc/kingdoms/lukasz/jakowski/Steam/SteamManager";
    private static final String STEAM_USER_STATS = "com/codedisaster/steamworks/SteamUserStats";
    private static final String VIEW_DESC = "(Laoc/kingdoms/lukasz/menu/View;)V";

    private static final Set<String> TARGETS = new HashSet<String>(Arrays.asList(
            AA_GAME, FILE_MANAGER, GAME_CALENDAR, GAME_THREAD,
            SAVE_GAME_MANAGER, MENU_LOAD_SAVED_GAME, MENU_MANAGER, MENU,
            DIPLOMACY_MANAGER, PROVINCE, CIVILIZATION, NEW_GAME, MAP_SCENARIOS));

    private final SheepRuntime runtime;

    public HookTransformer(SheepRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) throws IllegalClassFormatException {
        if (className == null || !TARGETS.contains(className)) {
            return null;
        }
        try {
            String expected = runtime.adapter().classHashes.get(className);
            if (expected == null) {
                runtime.hookFailed(className, "*", "*", "adapter-hash", new IllegalStateException("adapter has no class hash"));
                return null;
            }
            String actual = Hashes.sha256Hex(classfileBuffer);
            if (!actual.equalsIgnoreCase(expected)) {
                runtime.hookFailed(className, "*", "*", "adapter-hash",
                        new IllegalStateException("class hash mismatch: expected " + expected + ", got " + actual));
                return null;
            }
            TransformResult result = transformTarget(className, classfileBuffer);
            if (result == null) {
                return null;
            }
            for (String[] hook : result.hooks) {
                runtime.hookApplied(className, hook[0], hook[1], hook[2]);
            }
            return result.bytes;
        } catch (Throwable t) {
            runtime.hookFailed(className, "*", "*", "transform", t);
            return null;
        }
    }

    private static final class TransformResult {
        final byte[] bytes;
        final List<String[]> hooks;

        TransformResult(byte[] bytes, List<String[]> hooks) {
            this.bytes = bytes;
            this.hooks = hooks;
        }
    }

    private TransformResult transformTarget(String className, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        HookClassVisitor visitor = new HookClassVisitor(writer, className);
        reader.accept(visitor, ClassReader.EXPAND_FRAMES);
        if (visitor.hooks.isEmpty()) {
            return null;
        }
        return new TransformResult(writer.toByteArray(), visitor.hooks);
    }

    private static final class HookClassVisitor extends ClassVisitor {
        private final String owner;
        final List<String[]> hooks = new ArrayList<String[]>();

        HookClassVisitor(ClassVisitor cv, String owner) {
            super(Opcodes.ASM9, cv);
            this.owner = owner;
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
            if (AA_GAME.equals(owner)) {
                return hookAaGame(mv, access, name, descriptor);
            }
            if (FILE_MANAGER.equals(owner)) {
                return hookFileManager(mv, access, name, descriptor);
            }
            if (GAME_CALENDAR.equals(owner)) {
                return hookCalendar(mv, access, name, descriptor);
            }
            if (GAME_THREAD.equals(owner)) {
                return hookGameThread(mv, access, name, descriptor);
            }
            if (SAVE_GAME_MANAGER.equals(owner)) {
                return hookSaveGameManager(mv, access, name, descriptor);
            }
            if (MENU_LOAD_SAVED_GAME.equals(owner)) {
                return hookLoadSavedGame(mv, access, name, descriptor);
            }
            if (MENU_MANAGER.equals(owner)) {
                return hookMenuManager(mv, access, name, descriptor);
            }
            if (MENU.equals(owner)) {
                return hookMenu(mv, access, name, descriptor);
            }
            if (DIPLOMACY_MANAGER.equals(owner)) {
                return hookDiplomacyManager(mv, access, name, descriptor);
            }
            if (PROVINCE.equals(owner)) {
                return hookProvince(mv, access, name, descriptor);
            }
            if (CIVILIZATION.equals(owner)) {
                return hookCivilization(mv, access, name, descriptor);
            }
            if (NEW_GAME.equals(owner)) {
                return hookNewGame(mv, access, name, descriptor);
            }
            if (MAP_SCENARIOS.equals(owner)) {
                return hookMapScenarios(mv, access, name, descriptor);
            }
            return mv;
        }

        private void addHook(String method, String desc, String handler) {
            hooks.add(new String[]{method, desc, handler});
        }

        private AdviceAdapter newAdapter(final MethodVisitor mv, final int access, final String name, final String descriptor) {
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
            };
        }

        private MethodVisitor hookAaGame(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"()V".equals(descriptor)) {
                return mv;
            }
            if ("create".equals(name)) {
                addHook("create", descriptor, "onGameCreate");
                addHook("create", descriptor, "onGameReady");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodEnter() {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onGameCreate", "()V", false);
                    }

                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onGameReady", "()V", false);
                        }
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName, String methodDesc, boolean itf) {
                        // Route Steam startup through the loader so Wine/non-Steam launches do not crash in native Steamworks code.
                        if (opcode == Opcodes.INVOKESTATIC && STEAM_MANAGER.equals(owner)
                                && "init".equals(methodName) && "()V".equals(methodDesc)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "steamInit", "()V", false);
                            return;
                        }
                        if (opcode == Opcodes.INVOKEVIRTUAL && STEAM_USER_STATS.equals(owner)
                                && "requestCurrentStats".equals(methodName) && "()Z".equals(methodDesc)) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "steamRequestCurrentStats", "(Ljava/lang/Object;)Z", false);
                            return;
                        }
                        super.visitMethodInsn(opcode, owner, methodName, methodDesc, itf);
                    }
                };
            }
            if ("render".equals(name)) {
                addHook("render", descriptor, "onFrame");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onFrame", "()V", false);
                        }
                    }
                };
            }
            if ("dispose".equals(name)) {
                addHook("dispose", descriptor, "onDispose");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodEnter() {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDispose", "()V", false);
                    }
                };
            }
            return mv;
        }

        private MethodVisitor hookFileManager(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"loadFile".equals(name) || !FILE_DESC.equals(descriptor)) {
                return mv;
            }
            addHook("loadFile", descriptor, "resolveFile");
            return new MethodVisitor(Opcodes.ASM9, mv) {
                @Override
                public void visitCode() {
                    super.visitCode();
                    super.visitVarInsn(Opcodes.ALOAD, 0);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "resolveFile", FILE_DESC, false);
                    super.visitInsn(Opcodes.DUP);
                    Label fallback = new Label();
                    super.visitJumpInsn(Opcodes.IFNULL, fallback);
                    super.visitInsn(Opcodes.ARETURN);
                    super.visitLabel(fallback);
                    super.visitFrame(Opcodes.F_NEW, 1, new Object[]{"java/lang/String"}, 1, new Object[]{"com/badlogic/gdx/files/FileHandle"});
                    super.visitInsn(Opcodes.POP);
                }
            };
        }

        private MethodVisitor hookCalendar(MethodVisitor mv, int access, String name, String descriptor) {
            if ("updateDateNextTurn".equals(name) && "()V".equals(descriptor)) {
                addHook("updateDateNextTurn", descriptor, "onDateChanged");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDateChanged", "()V", false);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDateChangedGameHook", "()V", false);
                        }
                    }
                };
            }
            if ("nextDays".equals(name) && "(I)V".equals(descriptor)) {
                addHook("nextDays", descriptor, "onTurnBefore");
                addHook("nextDays", descriptor, "onTurnAfter");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodEnter() {
                        loadArg(0);
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onTurnBefore", "(I)V", false);
                    }

                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            loadArg(0);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onTurnAfter", "(I)V", false);
                        }
                    }
                };
            }
            return mv;
        }

        private MethodVisitor hookGameThread(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"()V".equals(descriptor)) {
                return mv;
            }
            final String hookName;
            final String gameHookName;
            if ("updateNewMonth".equals(name)) {
                hookName = "onMonthChanged";
                gameHookName = "onMonthChangedGameHook";
            } else if ("updateNewYear".equals(name)) {
                hookName = "onYearChanged";
                gameHookName = "onYearChangedGameHook";
            } else {
                return mv;
            }
            addHook(name, descriptor, hookName);
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodExit(int opcode) {
                    if (opcode == Opcodes.RETURN) {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, hookName, "()V", false);
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, gameHookName, "()V", false);
                    }
                }
            };
        }

        private MethodVisitor hookSaveGameManager(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"Save_1".equals(name) || !"()V".equals(descriptor)) {
                return mv;
            }
            addHook("Save_1", descriptor, "onSaveBefore");
            addHook("Save_1", descriptor, "onSaveAfter");
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodEnter() {
                    visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onSaveBefore", "()V", false);
                }

                @Override
                protected void onMethodExit(int opcode) {
                    if (opcode == Opcodes.RETURN) {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onSaveAfter", "()V", false);
                    }
                }
            };
        }

        private MethodVisitor hookLoadSavedGame(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"loadAction".equals(name) || !"()V".equals(descriptor)) {
                return mv;
            }
            // loadAction is a step state machine called every frame while loading.
            // HEAD only emits LOAD_BEFORE on step 0; the single SAVE_LOADED event is
            // emitted from NewGame.initNewGame() after loading finishes.
            addHook("loadAction", descriptor, "onLoadBefore");
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodEnter() {
                    loadThis();
                    visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onLoadBefore", "(Ljava/lang/Object;)V", false);
                }

                @Override
                public void visitMethodInsn(int opcode, String owner, String methodName, String methodDesc, boolean itf) {
                    if (opcode == Opcodes.INVOKESTATIC && NEW_GAME.equals(owner)
                            && "initNewGame".equals(methodName) && "()V".equals(methodDesc)) {
                        // Mark that the following initNewGame belongs to a save load so
                        // onGameInitialized can distinguish SAVE_LOADED from NEW_GAME_STARTED.
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onSaveLoadInitialize", "()V", false);
                    }
                    super.visitMethodInsn(opcode, owner, methodName, methodDesc, itf);
                }
            };
        }

        private MethodVisitor hookNewGame(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"initNewGame".equals(name) || !"()V".equals(descriptor)) {
                return mv;
            }
            addHook("initNewGame", descriptor, "onGameInitialized");
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodExit(int opcode) {
                    if (opcode == Opcodes.RETURN) {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onGameInitialized", "()V", false);
                    }
                }
            };
        }

        private MethodVisitor hookMapScenarios(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"loadScenario_64".equals(name) || !"()V".equals(descriptor)) {
                return mv;
            }
            addHook("loadScenario_64", descriptor, "onScenarioLoaded");
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodExit(int opcode) {
                    if (opcode == Opcodes.RETURN) {
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onScenarioLoaded", "()V", false);
                    }
                }
            };
        }

        private MethodVisitor hookMenuManager(MethodVisitor mv, int access, String name, String descriptor) {
            if (("setViewID".equals(name) || "setViewIDWithoutAnimation".equals(name)) && VIEW_DESC.equals(descriptor)) {
                addHook(name, descriptor, "onMenuViewChanged");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.RETURN) {
                            loadThis();
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onMenuViewChanged", "(Ljava/lang/Object;)V", false);
                        }
                    }
                };
            }
            return mv;
        }

        private MethodVisitor hookMenu(MethodVisitor mv, int access, String name, String descriptor) {
            if (!"actionElement".equals(name) || !"(I)V".equals(descriptor)) {
                return mv;
            }
            addHook("actionElement", descriptor, "onMenuElementAction");
            return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                @Override
                protected void onMethodEnter() {
                    loadThis();
                    loadArg(0);
                    visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onMenuElementAction", "(Ljava/lang/Object;I)V", false);
                }
            };
        }

        private static final String[][] DIPLOMACY_VOID_ACTIONS = {
                {"addAlliance", "alliance.add"},
                {"removeAlliance", "alliance.remove"},
                {"addTruce", "truce.add"},
                {"removeTruce", "truce.remove"},
                {"addNonAggressionPact", "non_aggression.add"},
                {"removeNonAggressionPact", "non_aggression.remove"},
                {"removeMilitaryAccess", "military_access.remove"},
                {"addGuarantee", "guarantee.add"},
                {"removeGuarantee", "guarantee.remove"},
                {"addVassal", "vassal.add"},
        };

        private MethodVisitor hookDiplomacyManager(MethodVisitor mv, final int access, final String name, final String descriptor) {
            if ("declareWar".equals(name) && "(IIZLjava/util/List;Z)Z".equals(descriptor)) {
                addHook(name, descriptor, "onDeclareWarResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            // Stack: [result]. dup + args -> hook(result, attacker, defender); original result remains for IRETURN.
                            dup();
                            loadArg(0);
                            loadArg(1);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDeclareWarResult", "(III)V", false);
                        }
                    }
                };
            }
            if ("whitePeace".equals(name) && "(Ljava/lang/String;)Z".equals(descriptor)) {
                addHook(name, descriptor, "onPeaceResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            dup();
                            loadArg(0);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onPeaceResult", "(ILjava/lang/String;)V", false);
                        }
                    }
                };
            }
            if ("addMilitaryAccess".equals(name) && "(II)Z".equals(descriptor)) {
                addHook(name, descriptor, "onDiplomacyAccessResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            dup();
                            loadArg(0);
                            loadArg(1);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDiplomacyAccessResult", "(III)V", false);
                        }
                    }
                };
            }
            if ("(II)V".equals(descriptor)) {
                for (String[] mapping : DIPLOMACY_VOID_ACTIONS) {
                    if (mapping[0].equals(name)) {
                        final String action = mapping[1];
                        addHook(name, descriptor, "onDiplomacyAction");
                        return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                            @Override
                            protected void onMethodExit(int opcode) {
                                if (opcode == Opcodes.RETURN) {
                                    push(action);
                                    loadArg(0);
                                    loadArg(1);
                                    visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onDiplomacyAction", "(Ljava/lang/String;II)V", false);
                                }
                            }
                        };
                    }
                }
            }
            return mv;
        }

        private MethodVisitor hookProvince(MethodVisitor mv, final int access, final String name, final String descriptor) {
            if ("addBuildingConstruction".equals(name) && "(II)Z".equals(descriptor)) {
                addHook(name, descriptor, "onBuildingQueuedResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            dup();
                            loadThis();
                            loadArg(0);
                            loadArg(1);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onBuildingQueuedResult", "(ILjava/lang/Object;II)V", false);
                        }
                    }
                };
            }
            if ("addNewBuilding".equals(name)
                    && "(Laoc/kingdoms/lukasz/map/province/ProvinceConstructedBuilding;)V".equals(descriptor)) {
                addHook(name, descriptor, "onBuildingCompleted");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodEnter() {
                        loadThis();
                        loadArg(0);
                        visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onBuildingCompleted", "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                    }
                };
            }
            return mv;
        }

        private MethodVisitor hookCivilization(MethodVisitor mv, final int access, final String name, final String descriptor) {
            if ("recruitArmy".equals(name)
                    && "(Laoc/kingdoms/lukasz/map/army/ArmyRecruit;)Z".equals(descriptor)) {
                addHook(name, descriptor, "onRecruitQueuedResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            dup();
                            loadThis();
                            loadArg(0);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onRecruitQueuedResult", "(ILjava/lang/Object;Ljava/lang/Object;)V", false);
                        }
                    }
                };
            }
            if ("newMove".equals(name) && "(IILjava/lang/String;IZ)Z".equals(descriptor)) {
                addHook(name, descriptor, "onArmyMoveOrderedResult");
                return new AdviceAdapter(Opcodes.ASM9, mv, access, name, descriptor) {
                    @Override
                    protected void onMethodExit(int opcode) {
                        if (opcode == Opcodes.IRETURN) {
                            dup();
                            loadThis();
                            loadArg(0);
                            loadArg(1);
                            loadArg(2);
                            loadArg(3);
                            loadArg(4);
                            visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "onArmyMoveOrderedResult",
                                    "(ILjava/lang/Object;IILjava/lang/String;II)V", false);
                        }
                    }
                };
            }
            return mv;
        }
    }
}
