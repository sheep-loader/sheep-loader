package sheep.gauntlet.mixin;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import sheep.loader.json.Json;
import sheep.loader.mod.ModManifest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GauntletMixinAnnotationsTest {
    @TempDir
    Path tmp;

    private static String read(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    @Test
    void manifestAndMixinConfigAreOptionalAndPcOnly() throws Exception {
        Path resources = Paths.get("src/main/resources").toAbsolutePath().normalize();
        ModManifest manifest = ModManifest.parse(resources, false, read(resources.resolve("mod.json")));
        assertEquals("sheep.gauntlet.mixin", manifest.id);
        assertEquals("0.1.0", manifest.version);
        assertEquals("pc", manifest.environment);
        assertTrue(manifest.environmentMatches(false));
        assertFalse(manifest.environmentMatches(true));
        assertTrue(manifest.mixins.contains("sheep.gauntlet.mixin.mixins.json"));
        assertEquals(Arrays.asList("sheep.gauntlet.mixin.mixins.json"), manifest.activeMixins(false));
        assertEquals("sheep.gauntlet.mixin.GauntletMixinMod", manifest.mainClass);

        Map<String, Object> cfg = Json.parseObject(read(resources.resolve("sheep.gauntlet.mixin.mixins.json")));
        assertEquals(Boolean.FALSE, cfg.get("required"));
        Map<String, Object> injectors = Json.asObject(cfg.get("injectors"));
        assertNotNull(injectors);
        assertEquals(0L, ((Number) injectors.get("defaultRequire")).longValue());
        assertEquals("sheep.gauntlet.mixin", cfg.get("package"));
        assertEquals("JAVA_8", cfg.get("compatibilityLevel"));
        List<Object> mixins = Json.asArray(cfg.get("mixins"));
        assertEquals(Arrays.asList("GauntletLifecycleMixin", "GauntletCalendarMixin", "GauntletMenuMixin"), mixins);
    }

    /** Mixin annotations use RetentionPolicy.CLASS, so read bytecode with ASM instead of reflection. */
    @Test
    void annotationsCoverOverloadsStaticVirtualHeadReturnTailCancellableArgsReturn() throws Exception {
        final class Point {
            final String target;
            final String injectMethod;
            final String at;
            final boolean cancellable;
            final int require;
            final boolean isStatic;
            final String[] paramTypes;

            Point(String target, String injectMethod, String at, boolean cancellable, int require,
                  boolean isStatic, String[] paramTypes) {
                this.target = target;
                this.injectMethod = injectMethod;
                this.at = at;
                this.cancellable = cancellable;
                this.require = require;
                this.isStatic = isStatic;
                this.paramTypes = paramTypes;
            }

            String key() {
                return target + "#" + injectMethod + "@" + at;
            }
        }

        Map<String, Point> points = new LinkedHashMap<String, Point>();
        String[] classNames = {"GauntletLifecycleMixin", "GauntletCalendarMixin", "GauntletMenuMixin"};
        for (String simple : classNames) {
            ClassNode cn = new ClassNode();
            String resource = "sheep/gauntlet/mixin/" + simple + ".class";
            java.io.InputStream in = GauntletMixinAnnotationsTest.class.getClassLoader().getResourceAsStream(resource);
            assertNotNull(in, "missing compiled class " + resource);
            try {
                new org.objectweb.asm.ClassReader(in).accept(cn, 0);
            } finally {
                in.close();
            }
            AnnotationNode mixinAnn = annotation(cn.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
            if (mixinAnn == null) {
                mixinAnn = annotation(cn.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
            }
            assertNotNull(mixinAnn, simple + " missing @Mixin");
            Object targetsRaw = value(mixinAnn, "targets");
            assertNotNull(targetsRaw, simple + " missing @Mixin.targets");
            String target = firstString(targetsRaw);
            for (MethodNode mn : cn.methods) {
                AnnotationNode inject = annotation(mn.visibleAnnotations, "Lorg/spongepowered/asm/mixin/injection/Inject;");
                if (inject == null) {
                    inject = annotation(mn.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/injection/Inject;");
                }
                if (inject == null) {
                    continue;
                }
                Object methodRaw = value(inject, "method");
                assertNotNull(methodRaw, mn.name + " missing @Inject.method");
                Object atRaw = value(inject, "at");
                assertNotNull(atRaw, mn.name + " missing @Inject.at");
                AnnotationNode atAnn = firstAnnotation(atRaw);
                assertNotNull(atAnn, mn.name + " missing @At");
                String atValue = String.valueOf(value(atAnn, "value"));
                Object cancellableRaw = value(inject, "cancellable");
                boolean cancellable = Boolean.TRUE.equals(cancellableRaw);
                Object requireRaw = value(inject, "require");
                int require = requireRaw instanceof Number ? ((Number) requireRaw).intValue() : -1;
                assertEquals(0, require, simple + "." + mn.name + " must use require=0");
                List<String> params = new ArrayList<String>();
                for (Type t : Type.getArgumentTypes(mn.desc)) {
                    params.add(t.getSort() == Type.OBJECT ? t.getClassName().substring(t.getClassName().lastIndexOf('.') + 1)
                            : t.getClassName());
                }
                Point point = new Point(target, firstString(methodRaw), atValue, cancellable, require,
                        (mn.access & Opcodes.ACC_STATIC) != 0, params.toArray(new String[0]));
                points.put(point.key(), point);
            }
        }
        Set<String> keys = new LinkedHashSet<String>(points.keySet());
        String[] expected = {
                "aoc.kingdoms.lukasz.jakowski.AA_Game#create()V@HEAD",
                "aoc.kingdoms.lukasz.jakowski.AA_Game#create()V@RETURN",
                "aoc.kingdoms.lukasz.jakowski.AA_Game#render()V@RETURN",
                "aoc.kingdoms.lukasz.jakowski.AA_Game#dispose()V@HEAD",
                "aoc.kingdoms.lukasz.jakowski.AA_Game#dispose()V@TAIL",
                "aoc.kingdoms.lukasz.jakowski.Game_Calendar#updateDateNextTurn()V@RETURN",
                "aoc.kingdoms.lukasz.jakowski.Game_Calendar#nextDays(I)V@HEAD",
                "aoc.kingdoms.lukasz.menu.MenuManager#draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)V@HEAD",
                "aoc.kingdoms.lukasz.menu.MenuManager#draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;III)V@HEAD",
                "aoc.kingdoms.lukasz.menu.MenuManager#actionDown(II)Z@HEAD"
        };
        for (String k : expected) {
            assertTrue(keys.contains(k), "missing injection " + k + " in " + keys);
        }
        assertEquals(10, points.size(), "unexpected extra injection points: " + keys);
        Point date = points.get("aoc.kingdoms.lukasz.jakowski.Game_Calendar#updateDateNextTurn()V@RETURN");
        assertTrue(date.isStatic, "Game_Calendar injection must be static");
        Point draw1 = points.get("aoc.kingdoms.lukasz.menu.MenuManager#draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)V@HEAD");
        assertFalse(draw1.isStatic, "MenuManager overload injection must be virtual");
        assertNotNull(points.get("aoc.kingdoms.lukasz.menu.MenuManager#draw(Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;III)V@HEAD"));
        assertTrue(draw1.cancellable);
        assertTrue(points.get("aoc.kingdoms.lukasz.menu.MenuManager#actionDown(II)Z@HEAD").cancellable);
        Point action = points.get("aoc.kingdoms.lukasz.menu.MenuManager#actionDown(II)Z@HEAD");
        assertTrue(Arrays.asList(action.paramTypes).contains("int"));
        assertTrue(Arrays.asList(action.paramTypes).contains("CallbackInfoReturnable"));
        Point nextDays = points.get("aoc.kingdoms.lukasz.jakowski.Game_Calendar#nextDays(I)V@HEAD");
        assertTrue(Arrays.asList(nextDays.paramTypes).contains("int"));
        assertTrue(Arrays.asList(nextDays.paramTypes).contains("CallbackInfo"));
    }

    private static AnnotationNode annotation(List<AnnotationNode> list, String desc) {
        if (list == null) {
            return null;
        }
        for (AnnotationNode a : list) {
            if (desc.equals(a.desc)) {
                return a;
            }
        }
        return null;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation == null || annotation.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) {
                return annotation.values.get(i + 1);
            }
        }
        return null;
    }

    private static String firstString(Object raw) {
        if (raw instanceof String) {
            return (String) raw;
        }
        if (raw instanceof List && !((List<?>) raw).isEmpty()) {
            Object first = ((List<?>) raw).get(0);
            return first instanceof String ? (String) first : String.valueOf(first);
        }
        return String.valueOf(raw);
    }

    private static AnnotationNode firstAnnotation(Object raw) {
        if (raw instanceof AnnotationNode) {
            return (AnnotationNode) raw;
        }
        if (raw instanceof List && !((List<?>) raw).isEmpty()) {
            Object first = ((List<?>) raw).get(0);
            return first instanceof AnnotationNode ? (AnnotationNode) first : null;
        }
        return null;
    }

    @Test
    void probeReportWritingAndCountersAreBounded() throws Exception {
        Path configDir = tmp.resolve("config/sheep.gauntlet.mixin");
        GauntletMixinProbe.init(configDir);
        GauntletMixinProbe.hit(GauntletMixinProbe.POINT_CREATE_HEAD, "test");
        GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_RENDER_RETURN, "frame1");
        GauntletMixinProbe.hitOnce(GauntletMixinProbe.POINT_RENDER_RETURN, "frame2");
        assertEquals(2, GauntletMixinProbe.hits(GauntletMixinProbe.POINT_RENDER_RETURN));
        GauntletMixinProbe.hit(GauntletMixinProbe.POINT_DISPOSE_TAIL, "test");
        GauntletMixinProbe.onDisposeTail();
        Path report = configDir.resolve("report.json");
        assertTrue(Files.isRegularFile(report));
        Map<String, Object> root = Json.parseObject(read(report));
        assertEquals("sheep-gauntlet-mixin", root.get("tool"));
        Map<String, Object> summary = Json.asObject(root.get("summary"));
        assertNotNull(summary);
        assertTrue(((Number) summary.get("totalHits")).intValue() >= 4);
        assertTrue(((Number) summary.get("warn")).intValue() >= 1, "unobserved optional points should be WARN");
        Map<String, Object> points = Json.asObject(root.get("points"));
        assertNotNull(points);
        assertTrue(((Number) Json.asObject(points.get("lifecycle.render.return")).get("hits")).intValue() == 2);
    }
}
