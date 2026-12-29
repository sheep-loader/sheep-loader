package sheep.gauntlet;

import sheep.loader.adapter.Adapter;
import sheep.loader.fs.LanguageProperties;
import sheep.loader.fs.OverlayEngine;
import sheep.loader.json.Json;
import sheep.loader.json.JsonException;
import sheep.loader.log.SheepLog;
import sheep.loader.mod.ModConfig;
import sheep.loader.mod.ModManifest;
import sheep.loader.mod.ModResolution;
import sheep.loader.mod.ModResolver;
import sheep.loader.util.SemVer;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Core loader probes (manifest/SemVer/resolver/overlay/JSON/language) run in a private temp sandbox. */
public final class GauntletCoreProbe {
    private GauntletCoreProbe() {
    }

    public static void run(final GauntletRunner r, final Path sandbox, final GauntletSettings settings) {
        final Path root = sandbox.resolve("core-" + System.nanoTime());
        try {
            Files.createDirectories(root);
            runManifest(r, root);
            runOverlay(r, root, settings);
            runNegative(r, root, settings);
        } catch (Throwable t) {
            r.runCase("core.harness", "core", "Core probe harness",
                    "core probe harness catches all failures", "yes", false, new GauntletRunner.CaseBody() {
                        @Override
                        public GauntletRunner.Outcome run() {
                            return GauntletRunner.Outcome.fail("yes", "harness completes",
                                    "harness threw " + t, GauntletSupport.stackSummary(t));
                        }
                    });
        } finally {
            GauntletSupport.deleteTree(root);
        }
    }

    // ------------------------------------------------------------------
    // manifest / SemVer / resolver
    // ------------------------------------------------------------------

    private static void runManifest(final GauntletRunner r, final Path root) {
        r.runCase("manifest.semver.caret", "manifest", "SemVer caret boundaries",
                "^0.9.3 accepts 0.9.3/0.9.114514 and rejects 0.10.1/1.0.0; ^1.2.3 rejects 2.0.0",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean a = SemVer.satisfies("0.9.3", "^0.9.3");
                        boolean b = SemVer.satisfies("0.9.114514", "^0.9.3");
                        boolean c = SemVer.satisfies("0.10.1", "^0.9.3");
                        boolean d = SemVer.satisfies("1.0.0", "^0.9.3");
                        boolean e = SemVer.satisfies("1.9.9", "^1.2.3");
                        boolean f = SemVer.satisfies("2.0.0", "^1.2.3");
                        boolean ok = a && b && !c && !d && e && !f;
                        return outcome(ok, "yes", "caret boundaries",
                                "a=" + a + " b=" + b + " c=" + c + " d=" + d + " e=" + e + " f=" + f);
                    }
                });

        r.runCase("manifest.semver.tilde", "manifest", "SemVer tilde boundaries",
                "~1.2.3 accepts 1.2.9 and rejects 1.3.0", "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean a = SemVer.satisfies("1.2.3", "~1.2.3");
                        boolean b = SemVer.satisfies("1.2.9", "~1.2.3");
                        boolean c = SemVer.satisfies("1.3.0", "~1.2.3");
                        boolean d = SemVer.satisfies("1.2.2", "~1.2.3");
                        return outcome(a && b && !c && !d, "yes", "tilde boundaries",
                                "base=" + a + " patch=" + b + " nextMinor=" + c + " below=" + d);
                    }
                });

        r.runCase("manifest.semver.prerelease", "manifest", "SemVer prerelease ordering",
                "1.0.0-beta < 1.0.0 per docs and prerelease ranges compare lexicographically",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        SemVer.Version beta = SemVer.Version.parse("1.0.0-beta");
                        SemVer.Version release = SemVer.Version.parse("1.0.0");
                        SemVer.Version alpha = SemVer.Version.parse("1.0.0-alpha");
                        boolean less = beta.compareTo(release) < 0;
                        boolean alphaLess = alpha.compareTo(beta) < 0;
                        boolean range = SemVer.satisfies("1.0.0-beta", ">=1.0.0-beta, <1.0.0");
                        return outcome(less && alphaLess && range, "yes", "prerelease ordering",
                                "beta<release=" + less + " alpha<beta=" + alphaLess + " range=" + range);
                    }
                });

        r.runCase("manifest.semver.and_bounds", "manifest", "SemVer comma AND bounds",
                ">=1.0.0, <2.0.0 accepts 1.9.9 and rejects 0.9.9/2.0.0", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        boolean a = SemVer.satisfies("1.0.0", ">=1.0.0, <2.0.0");
                        boolean b = SemVer.satisfies("1.9.9", ">=1.0.0, <2.0.0");
                        boolean c = SemVer.satisfies("0.9.9", ">=1.0.0, <2.0.0");
                        boolean d = SemVer.satisfies("2.0.0", ">=1.0.0, <2.0.0");
                        return outcome(a && b && !c && !d, "yes", "AND bounds",
                                "1.0=" + a + " 1.9.9=" + b + " 0.9.9=" + c + " 2.0=" + d);
                    }
                });

        r.runCase("manifest.semver.invalid_range", "manifest", "Invalid SemVer range handling",
                "invalid dependency range is rejected per mod with an error instead of crashing resolution",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "invalid-range");
                        writeMod(home.resolve("bad-api"), "{schemaVersion:3,id:'bad.api.range',version:'1.0.0',depends:{sheeploader:'>=abc'}}");
                        writeMod(home.resolve("bad-dep-base"), "{schemaVersion:3,id:'bad.dep.base', version:'1.0.0'}");
                        writeMod(home.resolve("bad-dep"), "{schemaVersion:3,id:'bad.dep', version:'1.0.0', depends:{'bad.dep.base':'>=abc'}}");
                        try {
                            ModResolution res = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                            boolean rejected = res.errors.containsKey("bad-api") && res.errors.containsKey("bad-dep")
                                    && ids(res).equals(Arrays.asList("bad.dep.base"));
                            if (rejected) {
                                return GauntletRunner.Outcome.pass("yes",
                                        "invalid ranges reject only invalid manifests",
                                        "invalid ranges rejected gracefully",
                                        "ordered=" + ids(res) + " errors=" + res.errors);
                            }
                            return GauntletRunner.Outcome.fail("yes",
                                    "invalid ranges reject only invalid manifests",
                                    "ordered=" + ids(res), "errors=" + res.errors);
                        } catch (Throwable t) {
                            return GauntletRunner.Outcome.fail("yes",
                                    "invalid ranges never crash resolution",
                                    "resolve threw " + GauntletSupport.exceptionSummary(t),
                                    "minimal repro mod.json schemaVersion 3 with depends range >=abc");
                        }
                    }
                });

        r.runCase("manifest.resolve.order", "manifest", "Dependency/loadAfter/priority ordering",
                "depends and loadAfter (custom.sheep) respected; lower priority first; ties by id", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "order");
                        writeMod(home.resolve("a"), "{schemaVersion:3, id:'mod.a', version:'1.0.0'}");
                        writeMod(home.resolve("b"), "{schemaVersion:3, id:'mod.b', version:'1.0.0', custom:{sheep:{loadAfter:['mod.a'], priority:-10}}}");
                        writeMod(home.resolve("c"), "{schemaVersion:3, id:'mod.c', version:'1.0.0', depends:{'mod.a':'>=1.0.0'}, custom:{sheep:{priority:-20}}}");
                        writeMod(home.resolve("d"), "{schemaVersion:3, id:'mod.d', version:'1.0.0', custom:{sheep:{loadAfter:['mod.c']}}}");
                        ModResolution res = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        List<String> expected = Arrays.asList("mod.a", "mod.c", "mod.b", "mod.d");
                        boolean ok = res.errors.isEmpty() && expected.equals(ids(res));
                        return outcome(ok, "yes", "ordered=" + expected, "ordered=" + ids(res) + " errors=" + res.errors);
                    }
                });

        r.runCase("manifest.resolve.duplicate_id", "manifest", "Duplicate mod id",
                "duplicate id is reported and the first discovered package wins", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "duplicate");
                        writeMod(home.resolve("first"), "{schemaVersion:3, id:'mod.same', version:'1.0.0'}");
                        writeMod(home.resolve("second"), "{schemaVersion:3, id:'mod.same', version:'2.0.0'}");
                        ModResolution res = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        boolean ok = res.ordered.size() == 1 && "mod.same".equals(res.ordered.get(0).id)
                                && res.errors.containsKey("second")
                                && res.errors.get("second").contains("duplicate mod id");
                        return outcome(ok, "yes", "one mod.same, second reported duplicate",
                                "ordered=" + ids(res) + " errors=" + res.errors);
                    }
                });

        r.runCase("manifest.resolve.missing_cycle_conflict", "manifest", "Missing dependency, cycle, conflict",
                "missing dependency/cycle/conflict disable affected mods with errors and keep healthy mods",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "problems");
                        writeMod(home.resolve("ok"), "{schemaVersion:3, id:'mod.ok', version:'1.0.0'}");
                        writeMod(home.resolve("missing"), "{schemaVersion:3, id:'mod.missing', version:'1.0.0', depends:{'mod.nope':'*'}}");
                        writeMod(home.resolve("c1"), "{schemaVersion:3, id:'mod.c1', version:'1.0.0', custom:{sheep:{loadAfter:['mod.c2']}}}");
                        writeMod(home.resolve("c2"), "{schemaVersion:3, id:'mod.c2', version:'1.0.0', custom:{sheep:{loadAfter:['mod.c1']}}}");
                        writeMod(home.resolve("target"), "{schemaVersion:3, id:'mod.target', version:'1.2.0'}");
                        writeMod(home.resolve("declarer"), "{schemaVersion:3, id:'mod.declarer', version:'1.0.0', conflicts:{'mod.target':'>=1.0.0'}}");
                        ModResolution res = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        List<String> ordered = ids(res);
                        boolean ok = ordered.contains("mod.ok") && ordered.contains("mod.target")
                                && !ordered.contains("mod.missing") && !ordered.contains("mod.c1")
                                && !ordered.contains("mod.c2") && !ordered.contains("mod.declarer")
                                && String.valueOf(res.errors.get("mod.missing")).contains("missing dependency")
                                && String.valueOf(res.errors.get("mod.c1")).contains("cycle")
                                && String.valueOf(res.errors.get("mod.c2")).contains("cycle")
                                && String.valueOf(res.errors.get("mod.declarer")).contains("conflicts");
                        return outcome(ok, "yes", "healthy mods kept, bad mods rejected",
                                "ordered=" + ordered + " errors=" + res.errors);
                    }
                });

        r.runCase("manifest.manifest.unknown_missing_fields", "manifest", "Manifest unknown/missing fields",
                "unknown fields ignored; missing id/version, bad id, non-numeric priority rejected", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path base = root.resolve("manifest-parse");
                        Files.createDirectories(base);
                        ModManifest m = ModManifest.parse(base, false,
                                "{schemaVersion:3, id:'mod.unknown', version:'1.0.0', futureField:{a:1}, custom:{sheep:{priority:3}}}");
                        boolean ok = "mod.unknown".equals(m.id) && "mod.unknown".equals(m.name) && m.priority == 3;
                        String[] bad = {
                                "{version:'1.0.0'}",
                                "{schemaVersion:3,id:'mod.x'}",
                                "{schemaVersion:3,id:'Bad ID', version:'1.0.0'}",
                                "{schemaVersion:3,id:'mod.x', version:'1.0.0', custom:{sheep:{priority:'high'}}}",
                                "{schemaVersion:3,id:'mod.x', version:'1.0.0', mixins:[{config:'../evil.json'}]}",
                                "{schema:2,id:'legacy.mod', version:'1.0.0'}"
                        };
                        StringBuilder detail = new StringBuilder("valid priority=").append(m.priority);
                        for (String json : bad) {
                            try {
                                ModManifest.parse(base, false, json);
                                ok = false;
                                detail.append("; accepted invalid ").append(json);
                            } catch (IllegalArgumentException expected) {
                                detail.append("; rejected:").append(expected.getMessage());
                            }
                        }
                        return outcome(ok, "yes", "lenient unknown fields, strict required/invalid fields",
                                detail.toString());
                    }
                });

        r.runCase("manifest.manifest.duplicate_json_keys", "manifest", "Duplicate JSON keys",
                "document current behavior (undocumented): duplicate keys collapse to last value",
                "partial", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Map<String, Object> obj = Json.parseObject("{a:1, a:2, nested:{x:1, x:3}}");
                        Object a = obj.get("a");
                        Map<String, Object> nested = Json.asObject(obj.get("nested"));
                        Object x = nested == null ? null : nested.get("x");
                        boolean lastWins = a instanceof Number && ((Number) a).longValue() == 2L
                                && x instanceof Number && ((Number) x).longValue() == 3L;
                        if (lastWins) {
                            return GauntletRunner.Outcome.warn("partial", "duplicate keys last-wins documented",
                                    "duplicate keys silently last-wins (a=" + a + ", nested.x=" + x + ")",
                                    "Json parser uses Map.put without duplicate-key diagnostics");
                        }
                        return GauntletRunner.Outcome.fail("partial", "duplicate keys last-wins documented",
                                "unexpected duplicate key result a=" + a + " nested.x=" + x, "");
                    }
                });

        r.runCase("manifest.package.dir_jar_rules", "manifest", "Directory vs JAR package discovery",
                "folder and .jar recognized; no-mod.json jar ignored; .jar.bak/.jar.disabled ignored; upper .JAR accepted",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "packages");
                        writeMod(home.resolve("folder-mod"), "{schemaVersion:3, id:'mod.folder', version:'1.0.0'}");
                        writeJar(home.resolve("packed.jar"), "mod.jar",
                                "{schemaVersion:3, id:'mod.jar', version:'1.0.0'}", "game/jar-probe.txt", "jar-ok");
                        writeJar(home.resolve("upper.JAR"), "mod.upper",
                                "{schemaVersion:3, id:'mod.upper', version:'1.0.0'}", "game/upper-probe.txt", "upper-ok");
                        writeJar(home.resolve("ignored.jar.bak"), "mod.ignored",
                                "{schemaVersion:3, id:'mod.ignored', version:'1.0.0'}", null, null);
                        writeJar(home.resolve("disabled.jar.disabled"), "mod.disabled",
                                "{schemaVersion:3, id:'mod.disabled', version:'1.0.0'}", null, null);
                        writeJar(home.resolve("no-manifest.jar"), null, null, "game/no.txt", "x");
                        Path noManifestDir = home.resolve("empty-folder");
                        Files.createDirectories(noManifestDir);
                        ModResolution res = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        Set<String> ordered = new LinkedHashSet<String>(ids(res));
                        boolean ok = ordered.contains("mod.folder") && ordered.contains("mod.jar")
                                && ordered.contains("mod.upper")
                                && !ordered.contains("mod.ignored") && !ordered.contains("mod.disabled")
                                && ModResolver.isJarModFileName("xxx.jar")
                                && ModResolver.isJarModFileName("XXX.JAR")
                                && !ModResolver.isJarModFileName("xxx.jar.xxx")
                                && !ModResolver.isJarModFileName("xxx.jar.bak");
                        return outcome(ok, "yes", "folder/jar/upper recognized, extra suffixes ignored",
                                "ordered=" + ordered + " errors=" + res.errors);
                    }
                });

        r.runCase("manifest.resource_names_empty", "manifest", "Case/space/Chinese/empty resource names",
                "directory and JAR overlays resolve CaseProbe.txt, with space.txt, 中文.txt and empty.txt",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "resource-names");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/base.txt"), "base");
                        Path mod = caseRoot.resolve("mods/dir");
                        writeMod(mod, "{schemaVersion:3, id:'mod.names', version:'1.0.0'}");
                        writeNames(mod);
                        OverlayEngine dirEngine = engine(game, caseRoot.resolve("cache-dir"),
                                new OverlayEngine.Source("mod.names", 0, mod, false));
                        boolean dirOk = checkNames(dirEngine);
                        Path jar = caseRoot.resolve("mods/names.jar");
                        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
                            put(zip, "mod.json", "{schemaVersion:3, id:'mod.names.jar', version:'1.0.0'}");
                            put(zip, "game/names/CaseProbe.txt", "case-ok");
                            put(zip, "game/names/with space.txt", "space-ok");
                            put(zip, "game/names/\u4e2d\u6587.txt", "\u4e2d\u6587-ok");
                            put(zip, "game/names/empty.txt", "");
                        }
                        OverlayEngine jarEngine = engine(game, caseRoot.resolve("cache-jar"),
                                new OverlayEngine.Source("mod.names.jar", 0, jar, true));
                        boolean jarOk = checkNames(jarEngine);
                        return outcome(dirOk && jarOk, "yes", "all names resolved from dir and jar",
                                "dir=" + dirOk + " jar=" + jarOk);
                    }
                });
    }

    private static void writeNames(Path mod) throws IOException {
        GauntletSupport.writeText(mod.resolve("game/names/CaseProbe.txt"), "case-ok");
        GauntletSupport.writeText(mod.resolve("game/names/with space.txt"), "space-ok");
        GauntletSupport.writeText(mod.resolve("game/names/\u4e2d\u6587.txt"), "\u4e2d\u6587-ok");
        GauntletSupport.writeBytes(mod.resolve("game/names/empty.txt"), new byte[0]);
    }

    private static boolean checkNames(OverlayEngine engine) throws IOException {
        OverlayEngine.ResolvedFile a = engine.resolve("game/names/CaseProbe.txt");
        OverlayEngine.ResolvedFile b = engine.resolve("game/names/with space.txt");
        OverlayEngine.ResolvedFile c = engine.resolve("game/names/\u4e2d\u6587.txt");
        OverlayEngine.ResolvedFile d = engine.resolve("game/names/empty.txt");
        return a != null && "case-ok".equals(new String(a.readBytes(), StandardCharsets.UTF_8))
                && b != null && "space-ok".equals(new String(b.readBytes(), StandardCharsets.UTF_8))
                && c != null && "\u4e2d\u6587-ok".equals(new String(c.readBytes(), StandardCharsets.UTF_8))
                && d != null && d.readBytes().length == 0;
    }

    // ------------------------------------------------------------------
    // overlay / JSON patch / language
    // ------------------------------------------------------------------

    private static void runOverlay(final GauntletRunner r, final Path root, final GauntletSettings settings) {
        r.runCase("overlay.full_file.winner", "overlay", "Full-file override winner",
                "highest load-order whole-file override wins", "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "full-winner");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/p.txt"), "base");
                        Path low = caseRoot.resolve("mods/low");
                        writeMod(low, "{schemaVersion:3, id:'low', version:'1.0.0'}");
                        GauntletSupport.writeText(low.resolve("game/p.txt"), "low");
                        Path high = caseRoot.resolve("mods/high");
                        writeMod(high, "{schemaVersion:3, id:'high', version:'1.0.0'}");
                        GauntletSupport.writeText(high.resolve("game/p.txt"), "high");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("low", 0, low, false),
                                new OverlayEngine.Source("high", 1, high, false));
                        String text = readResolved(engine, "game/p.txt");
                        return outcome("high".equals(text), "yes", "high", "actual=" + text);
                    }
                });

        r.runCase("overlay.patch.ops_set_merge_remove_append", "overlay", "JSON patch set/merge/remove/append",
                "set array/object, merge deep, remove member, append array element all apply in order",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-ops");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/patch.json"),
                                "{A:[1,2], Obj:{X:1, Keep:true}, Remove:'bye', Tail:1}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/patch.json.patch.json"),
                                "{ops:[{op:'set',path:'$.A[0]',value:9},"
                                        + "{op:'append',path:'$.A',value:3},"
                                        + "{op:'merge',path:'$.Obj',value:{Y:2}},"
                                        + "{op:'remove',path:'$.Remove'},"
                                        + "{op:'set',path:'$.NewKey',value:'v'}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/patch.json"));
                        List<Object> a = Json.asArray(obj.get("A"));
                        Map<String, Object> o = Json.asObject(obj.get("Obj"));
                        boolean ok = a != null && a.size() == 3
                                && ((Number) a.get(0)).intValue() == 9
                                && ((Number) a.get(2)).intValue() == 3
                                && o != null && o.containsKey("X") && o.containsKey("Keep") && o.containsKey("Y")
                                && !obj.containsKey("Remove") && "v".equals(obj.get("NewKey"));
                        return outcome(ok, "yes", "A=[9,2,3], Obj={X,Keep,Y}, Remove gone, NewKey=v",
                                String.valueOf(obj));
                    }
                });

        r.runCase("overlay.patch.missing_path_atomic", "overlay", "JSON patch missing path atomic rollback",
                "a failed operation rejects the whole patch file and keeps previous content", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-missing");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/data.json"), "{A:1}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/data.json.patch.json"),
                                "{ops:[{op:'set',path:'$.A',value:2},{op:'set',path:'$.Missing.X',value:3}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/data.json"));
                        boolean ok = ((Number) obj.get("A")).intValue() == 1 && !obj.containsKey("Missing");
                        return outcome(ok, "yes", "content stays {A:1}", String.valueOf(obj));
                    }
                });

        r.runCase("overlay.patch.type_mismatch", "overlay", "JSON patch type mismatch",
                "append to object fails and keeps previous content", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-type");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/data.json"), "{A:{X:1}}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/data.json.patch.json"),
                                "{target:'game/data.json',ops:[{op:'append',path:'$.A',value:2}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/data.json"));
                        boolean ok = ((Number) Json.asObject(obj.get("A")).get("X")).intValue() == 1;
                        return outcome(ok, "yes", "content unchanged", String.valueOf(obj));
                    }
                });

        r.runCase("overlay.patch.null_root", "overlay", "Null value and root patch operations",
                "set member to null, set $ root works, remove $ is rejected atomically", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-null");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/null.json"), "{A:1}");
                        GauntletSupport.writeText(game.resolve("game/root.json"), "{B:2}");
                        GauntletSupport.writeText(game.resolve("game/rmroot.json"), "{C:3}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/null.json.patch.json"),
                                "{ops:[{op:'set',path:'$.N',value:null}]}");
                        GauntletSupport.writeText(mod.resolve("patches/game/root.json.patch.json"),
                                "{ops:[{op:'set',path:'$',value:{R:1}}]}");
                        GauntletSupport.writeText(mod.resolve("patches/game/rmroot.json.patch.json"),
                                "{ops:[{op:'remove',path:'$'}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Object nullObj = Json.parse(readResolved(engine, "game/null.json"));
                        Object rootObj = Json.parse(readResolved(engine, "game/root.json"));
                        Object rmObj = Json.parse(readResolved(engine, "game/rmroot.json"));
                        Map<String, Object> n = Json.asObject(nullObj);
                        Map<String, Object> rt = Json.asObject(rootObj);
                        Map<String, Object> rm = Json.asObject(rmObj);
                        boolean ok = n != null && n.containsKey("N") && n.get("N") == null
                                && rt != null && ((Number) rt.get("R")).intValue() == 1 && !rt.containsKey("B")
                                && rm != null && ((Number) rm.get("C")).intValue() == 3;
                        return outcome(ok, "yes", "null member, replaced root, remove-root rejected",
                                "null=" + nullObj + " root=" + rootObj + " rm=" + rmObj);
                    }
                });

        r.runCase("overlay.patch.array_bounds", "overlay", "Array bounds and negative index",
                "out-of-range set/remove fails atomically; $.A[-1] path rejected at registration",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-array");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/a.json"), "{A:[1,2]}");
                        GauntletSupport.writeText(game.resolve("game/neg.json"), "{A:[1,2]}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/a.json.patch.json"),
                                "{ops:[{op:'set',path:'$.A[5]',value:9}]}");
                        GauntletSupport.writeText(mod.resolve("patches/game/neg.json.patch.json"),
                                "{ops:[{op:'set',path:'$.A[-1]',value:9}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> a = Json.parseObject(readResolved(engine, "game/a.json"));
                        List<Object> list = Json.asArray(a.get("A"));
                        boolean unchanged = list != null && list.size() == 2
                                && ((Number) list.get(0)).intValue() == 1;
                        OverlayEngine.ResolvedFile neg = engine.resolve("game/neg.json");
                        boolean negIgnored = neg == null;
                        return outcome(unchanged && negIgnored, "yes",
                                "bounds failure keeps content; negative path ignored",
                                "boundsUnchanged=" + unchanged + " negativeIgnored=" + negIgnored);
                    }
                });

        r.runCase("overlay.patch.duplicate_keys", "overlay", "JSON patch duplicate keys",
                "record current behavior (undocumented): duplicate value key last-wins", "partial", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-dup");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/d.json"), "{A:1}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/d.json.patch.json"),
                                "{target:'game/d.json',ops:[{op:'set',path:'$.B',value:1,value:2}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/d.json"));
                        int b = ((Number) obj.get("B")).intValue();
                        if (b == 2) {
                            return GauntletRunner.Outcome.warn("partial",
                                    "duplicate value keys last-wins documented",
                                    "duplicate value key collapsed to 2", "Json parser silently keeps last duplicate key");
                        }
                        return GauntletRunner.Outcome.fail("partial", "duplicate value keys last-wins documented",
                                "unexpected B=" + b, "");
                    }
                });

        r.runCase("overlay.patch.encodings_utf8_bom_crlf", "overlay", "UTF-8/BOM/CRLF JSON patch",
                "base BOM+CRLF parses; UTF-8 Chinese value survives strict JSON output", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-encoding");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/enc.json"),
                                "\uFEFF{\"Name\":\"old\",\"Line\":1}\r\n");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/enc.json.patch.json"),
                                "{\"ops\":[{\"op\":\"set\",\"path\":\"$.Name\",\"value\":\"\u65b0\u4e2d\u6587\"}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/enc.json"));
                        boolean ok = "\u65b0\u4e2d\u6587".equals(obj.get("Name"))
                                && ((Number) obj.get("Line")).intValue() == 1;
                        return outcome(ok, "yes", "Name=新中文 Line=1", String.valueOf(obj));
                    }
                });

        r.runCase("overlay.patch.gbk", "overlay", "GBK patch encoding handling",
                "docs require UTF-8; GBK bytes are not decoded as GBK (record current limitation)",
                "na", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-gbk");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/gbk.json"), "{Name:''}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        Charset gbk;
                        try {
                            gbk = Charset.forName("GBK");
                        } catch (Throwable t) {
                            return GauntletRunner.Outcome.warn("na", "GBK unsupported (UTF-8 required)",
                                    "GBK charset unavailable in JVM", "");
                        }
                        String prefix = "{\"target\":\"game/gbk.json\",\"ops\":[{\"op\":\"set\",\"path\":\"$.Name\",\"value\":\"";
                        String suffix = "\"}]}";
                        byte[] bytes = (prefix + "\u4e2d\u6587" + suffix).getBytes(gbk);
                        GauntletSupport.writeBytes(mod.resolve("patches/game/gbk.json.patch.json"), bytes);
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/gbk.json"));
                        String name = String.valueOf(obj.get("Name"));
                        if ("\u4e2d\u6587".equals(name)) {
                            return GauntletRunner.Outcome.pass("yes", "UTF-8 required; GBK either rejected or decoded",
                                    "GBK decoded unexpectedly", "");
                        }
                        return GauntletRunner.Outcome.warn("na", "UTF-8 required; GBK not supported by design",
                                "GBK bytes become mojibake via UTF-8 decode", "name=" + name);
                    }
                });

        r.runCase("overlay.patch.unknown_op", "overlay", "Unknown patch operation",
                "unknown op never applies and previous content is kept; registration timing mismatch is WARN",
                "partial", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "patch-unknown");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/u.json"), "{A:1}");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("patches/game/u.json.patch.json"),
                                "{ops:[{op:'frobnicate',path:'$.A',value:2},{op:'set',path:'$.B',value:3}]}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/u.json"));
                        boolean safe = ((Number) obj.get("A")).intValue() == 1 && !obj.containsKey("B");
                        if (!safe) {
                            return GauntletRunner.Outcome.fail("partial", "unknown op ignored safely",
                                    "unexpected patch result " + obj, "");
                        }
                        return GauntletRunner.Outcome.warn("partial",
                                "unknown op rejected during registration per PATCH_FORMAT.md",
                                "outcome safe, but failure only occurs at resolve time",
                                "diagnostics=" + engine.diagnostics());
                    }
                });

        r.runCase("overlay.same_target.multi_override", "overlay", "Multiple overrides same target",
                "high-priority full-file override resets lower-priority full-file+patch content",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "multi-override");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/t.json"), "{Base:1}");
                        Path low = caseRoot.resolve("mods/low");
                        writeMod(low, "{schemaVersion:3, id:'low', version:'1.0.0'}");
                        GauntletSupport.writeText(low.resolve("game/t.json"), "{Low:true}");
                        GauntletSupport.writeText(low.resolve("patches/game/t.json.patch.json"),
                                "{ops:[{op:'set',path:'$.LowPatch',value:true}]}");
                        Path high = caseRoot.resolve("mods/high");
                        writeMod(high, "{schemaVersion:3, id:'high', version:'1.0.0'}");
                        GauntletSupport.writeText(high.resolve("game/t.json"), "{High:true}");
                        OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("low", 0, low, false),
                                new OverlayEngine.Source("high", 1, high, false));
                        Map<String, Object> obj = Json.parseObject(readResolved(engine, "game/t.json"));
                        boolean ok = Boolean.TRUE.equals(obj.get("High")) && !obj.containsKey("LowPatch")
                                && !obj.containsKey("Low");
                        return outcome(ok, "yes", "high override resets lower patch", String.valueOf(obj));
                    }
                });

        r.runCase("overlay.reload.consistency", "overlay", "Overlay rebuild consistency and refresh",
                "rebuilding OverlayEngine with same input yields identical bytes; changed disk file is picked up",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "overlay-reload");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/base.txt"), "base");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("game/r.txt"), "v1");
                        OverlayEngine e1 = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        OverlayEngine e2 = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        String a = readResolved(e1, "game/r.txt");
                        String b = readResolved(e2, "game/r.txt");
                        GauntletSupport.writeText(mod.resolve("game/r.txt"), "v2");
                        OverlayEngine e3 = engine(game, caseRoot.resolve("cache"),
                                new OverlayEngine.Source("p", 0, mod, false));
                        String c = readResolved(e3, "game/r.txt");
                        boolean ok = "v1".equals(a) && a.equals(b) && "v2".equals(c);
                        return outcome(ok, "yes", "v1/v1 after rebuild then v2 after change",
                                "a=" + a + " b=" + b + " c=" + c);
                    }
                });

        r.runCase("overlay.lang.merge_missing_duplicate_escape", "overlay", "Language merge edge cases",
                "missing keys preserved; duplicate base keys replaced; new key appended with header; escapes kept",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String base = "# head\nKeep = base\nDup = first\nDup = second\nMulti = old\nold2\n";
                        String override = "Dup = new\nAdded = value\nMulti = merged\nnext\nEsc = " + (char) 92 + "u4e2d\n";
                        String merged = LanguageProperties.merge(base, override);
                        Map<String, String> parsed = LanguageProperties.parseOverrides(merged);
                        boolean ok = "base".equals(parsed.get("Keep"))
                                && "new".equals(parsed.get("Dup"))
                                && "merged\nnext".equals(parsed.get("Multi"))
                                && "value".equals(parsed.get("Added"))
                                && ("\\u4e2d").equals(parsed.get("Esc"))
                                && merged.contains("# Language overrides (Sheep loader)")
                                && count(merged, "Dup = new") == 2
                                && !merged.contains("Dup = first") && !merged.contains("Dup = second");
                        return outcome(ok, "yes", "merged keys and duplicate replacement",
                                "parsed=" + parsed + " dupNewCount=" + count(merged, "Dup = new"));
                    }
                });

        r.runCase("overlay.lang.crlf_bom", "overlay", "Language CRLF and BOM",
                "base CRLF preserved without lone LF; override BOM stripped; comments kept", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String base = "# header\r\nKeep = base\r\nNewGame = Old\r\n";
                        String override = "\uFEFFNewGame = \u65b0\u7684\u6e38\u620f\r\nAdded = \u65b0\u589e\r\n";
                        String merged = LanguageProperties.merge(base, override);
                        boolean noLoneLf = !merged.replace("\r\n", "").contains("\n");
                        boolean ok = noLoneLf && merged.contains("# header\r\n")
                                && merged.contains("NewGame = \u65b0\u7684\u6e38\u620f\r\n")
                                && merged.contains("Added = \u65b0\u589e\r\n")
                                && !merged.contains("\uFEFF");
                        return outcome(ok, "yes", "CRLF preserved, BOM removed",
                                "noLoneLf=" + noLoneLf + " merged=" + GauntletSupport.oneLine(merged));
                    }
                });

        r.runCase("overlay.path.safety", "overlay", "Overlay unsafe path rejection",
                "reject .., absolute, drive, backslash, duplicate slash, reserved roots; normalize requests",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String[] bad = {null, "", "game/", "game/../a.json", "/game/a.json",
                                "C:/game/a.json", "game\\a.json", "game//a.json", "sheep-mod/a.json",
                                ".sheep/cache/a.json"};
                        boolean ok = true;
                        StringBuilder detail = new StringBuilder();
                        for (String b : bad) {
                            if (OverlayEngine.isAllowedFile(b)) {
                                ok = false;
                                detail.append("accepted=").append(b).append("; ");
                            }
                        }
                        String normalized = OverlayEngine.normalizeRequestPath("./gfx\\a\\b.png");
                        if (!"gfx/a/b.png".equals(normalized)) {
                            ok = false;
                            detail.append("normalize=").append(normalized);
                        }
                        if (OverlayEngine.normalizeRequestPath("../../etc/passwd") != null) {
                            ok = false;
                            detail.append(" traversal accepted");
                        }
                        return outcome(ok, "yes", "unsafe rejected and request normalized",
                                detail.length() == 0 ? "all rejected, normalized=gfx/a/b.png" : detail.toString());
                    }
                });

        r.runCase("stress.overlay_reload", "stress", "Bounded overlay rebuild loop",
                "bounded rebuild loop yields stable content and no cache leak", "yes", true,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path caseRoot = fresh(root, "stress-overlay");
                        Path game = caseRoot.resolve("game-root");
                        GauntletSupport.writeText(game.resolve("game/base.txt"), "base");
                        Path mod = caseRoot.resolve("mods/p");
                        writeMod(mod, "{schemaVersion:3, id:'p', version:'1.0.0'}");
                        GauntletSupport.writeText(mod.resolve("game/s.txt"), "stable");
                        int iterations = Math.max(1, Math.min(settings.loops, 50));
                        for (int i = 0; i < iterations; i++) {
                            OverlayEngine engine = engine(game, caseRoot.resolve("cache"),
                                    new OverlayEngine.Source("p", 0, mod, false));
                            if (!"stable".equals(readResolved(engine, "game/s.txt"))) {
                                return GauntletRunner.Outcome.fail("yes", "stable content",
                                        "mismatch at iteration " + i, "");
                            }
                        }
                        return GauntletRunner.Outcome.pass("yes", "stable", "iterations=" + iterations, "");
                    }
                });
    }

    // ------------------------------------------------------------------
    // negative / fault-injection / stress core
    // ------------------------------------------------------------------

    private static void runNegative(final GauntletRunner r, final Path root, final GauntletSettings settings) {
        r.runCase("negative.json.malformed", "negative", "Malformed JSON rejection",
                "empty/truncated/missing-quote/unclosed-comment/trailing junk throw JsonException",
                "yes", false, new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        String[] bad = {
                                "", "{a: [1, 2}", "{\"a\": }", "{/*unterminated", "[1,2", "{\"a\":1} junk"
                        };
                        boolean ok = true;
                        StringBuilder detail = new StringBuilder();
                        for (String text : bad) {
                            try {
                                Json.parse(text);
                                ok = false;
                                detail.append("accepted:").append(text).append("; ");
                            } catch (JsonException expected) {
                                detail.append("rejected ");
                            }
                        }
                        return outcome(ok, "yes", "all throw JsonException", detail.toString());
                    }
                });

        r.runCase("negative.unicode_control", "negative", "Unicode and control character JSON",
                "unicode escapes parse; control chars stringify escaped and round-trip", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Object parsed = Json.parse("{\"s\":\"\\u4e2d\\u6587\\u0001\"}");
                        String s = Json.asString(Json.asObject(parsed).get("s"), null);
                        String out = Json.stringify(parsed);
                        boolean ok = ("\u4e2d\u6587" + (char) 1).equals(s)
                                && out.contains("\\u0001")
                                && Json.stringify(Json.parse(out)).equals(out);
                        return outcome(ok, "yes", "escaped \\u0001 round-trip",
                                "sLength=" + (s == null ? -1 : s.length()) + " out=" + out);
                    }
                });

        r.runCase("negative.long_path", "negative", "Overlong virtual path",
                "overlong path in overlay checks returns null/false without crash", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        String longPath = "game/" + GauntletSupport.repeat('x', 3000) + ".txt";
                        boolean allowed = OverlayEngine.isAllowedFile(longPath);
                        String normalized = OverlayEngine.normalizeRequestPath(longPath);
                        Path caseRoot = fresh(root, "long-path");
                        OverlayEngine engine = new OverlayEngine(caseRoot.resolve("game"),
                                caseRoot.resolve("cache"), new ArrayList<OverlayEngine.Source>(), SheepLog.silent());
                        boolean resolvedNull = engine.resolve(longPath) == null;
                        return outcome(allowed && normalized != null && resolvedNull, "yes",
                                "normalized, no crash, resolve null",
                                "allowed=" + allowed + " normalizedLen=" + (normalized == null ? -1 : normalized.length())
                                        + " resolvedNull=" + resolvedNull);
                    }
                });

        r.runCase("negative.repeated_load", "negative", "Repeated resolution determinism",
                "resolving the same sheep-mod twice yields identical order and errors", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() throws Exception {
                        Path home = fresh(root, "repeated-load");
                        writeMod(home.resolve("a"), "{schemaVersion:3, id:'mod.a', version:'1.0.0'}");
                        writeMod(home.resolve("b"), "{schemaVersion:3, id:'mod.b', version:'1.0.0', depends:{'mod.a':'*'}}");
                        ModResolution r1 = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        ModResolution r2 = ModResolver.resolve(home, adapter(), ModConfig.defaults(), SheepLog.silent());
                        boolean ok = ids(r1).equals(ids(r2)) && r1.errors.equals(r2.errors)
                                && ids(r1).equals(Arrays.asList("mod.a", "mod.b"));
                        return outcome(ok, "yes", "identical order and errors",
                                "first=" + ids(r1) + " second=" + ids(r2));
                    }
                });

        r.runCase("negative.random_seeded", "negative", "Fixed-seed random determinism",
                "same seed produces identical bounded random sequences in two runs", "yes", false,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Random a = new Random(settings.seed);
                        Random b = new Random(settings.seed);
                        boolean ok = true;
                        for (int i = 0; i < 64; i++) {
                            if (!GauntletSupport.randomText(a, 32).equals(GauntletSupport.randomText(b, 32))
                                    || a.nextInt(1000) != b.nextInt(1000)) {
                                ok = false;
                                break;
                            }
                        }
                        return outcome(ok, "yes", "identical sequences",
                                "seed=" + settings.seed);
                    }
                });

        r.runCase("stress.random_seeded", "stress", "Fixed-seed stress random",
                "bounded seeded stress random sequence repeats deterministically", "yes", true,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        int iterations = Math.max(1, Math.min(settings.loops, 500));
                        Random a = new Random(settings.seed ^ 0x5A5A5A5AL);
                        Random b = new Random(settings.seed ^ 0x5A5A5A5AL);
                        for (int i = 0; i < iterations; i++) {
                            if (a.nextLong() != b.nextLong()) {
                                return GauntletRunner.Outcome.fail("yes", "identical sequences",
                                        "diverged at " + i, "");
                            }
                        }
                        return GauntletRunner.Outcome.pass("yes", "identical", "iterations=" + iterations, "");
                    }
                });

        r.runCase("stress.fuzz_json_seeded", "stress", "Bounded seeded JSON fuzz",
                "bounded malformed/random JSON inputs never escape as non-JsonException crashes", "yes", true,
                new GauntletRunner.CaseBody() {
                    @Override public GauntletRunner.Outcome run() {
                        Random rng = new Random(settings.seed);
                        int iterations = Math.max(1, Math.min(settings.loops, 300));
                        int parsed = 0;
                        int rejected = 0;
                        for (int i = 0; i < iterations; i++) {
                            String text = GauntletSupport.randomText(rng, 1 + rng.nextInt(120));
                            try {
                                Json.parse(text);
                                parsed++;
                            } catch (JsonException expected) {
                                rejected++;
                            } catch (RuntimeException unexpected) {
                                return GauntletRunner.Outcome.fail("yes", "only JsonException on malformed input",
                                        "unexpected " + unexpected.getClass().getName(),
                                        GauntletSupport.stackSummary(unexpected));
                            }
                        }
                        return GauntletRunner.Outcome.pass("yes", "all iterations contained",
                                "iterations=" + iterations + " parsed=" + parsed + " rejected=" + rejected, "");
                    }
                });
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static GauntletRunner.Outcome outcome(boolean ok, String supported, String expected, String actual) {
        if (ok) {
            return GauntletRunner.Outcome.pass(supported, expected, actual, "");
        }
        return GauntletRunner.Outcome.fail(supported, expected, actual, "");
    }

    private static Adapter adapter() {
        return Adapter.fromJson("{adapterId:'test-adapter', gameVersion:'test-game', exeSha256:'deadbeef', "
                + "loaderApi:'" + Adapter.API_VERSION + "', classHashes:{'a/b/C':'abc'}, hooks:[]}");
    }

    private static Path fresh(Path root, String name) throws IOException {
        Path dir = root.resolve(name);
        GauntletSupport.deleteTree(dir);
        Files.createDirectories(dir);
        return dir;
    }

    private static void writeMod(Path dir, String json) throws IOException {
        GauntletSupport.writeText(dir.resolve("mod.json"), json);
    }

    private static void writeJar(Path jar, String id, String manifestJson, String entry, String content) throws IOException {
        if (jar.getParent() != null) {
            Files.createDirectories(jar.getParent());
        }
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            if (manifestJson != null) {
                put(zip, "mod.json", manifestJson);
            }
            if (entry != null) {
                put(zip, entry, content == null ? "" : content);
            }
        }
    }

    private static void put(ZipOutputStream zip, String name, String text) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(text.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static OverlayEngine engine(Path gameRoot, Path cache, OverlayEngine.Source... sources) {
        return new OverlayEngine(gameRoot, cache, Arrays.asList(sources), SheepLog.silent());
    }

    private static String readResolved(OverlayEngine engine, String rel) throws IOException {
        OverlayEngine.ResolvedFile file = engine.resolve(rel);
        if (file == null) {
            throw new IOException("overlay did not resolve " + rel);
        }
        return new String(file.readBytes(), StandardCharsets.UTF_8);
    }

    private static List<String> ids(ModResolution res) {
        List<String> ids = new ArrayList<String>();
        for (ModManifest m : res.ordered) {
            ids.add(m.id);
        }
        return ids;
    }

    private static int count(String text, String needle) {
        int n = 0;
        int idx = 0;
        while ((idx = text.indexOf(needle, idx)) >= 0) {
            n++;
            idx += needle.length();
        }
        return n;
    }
}
