package sheep.loader;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.util.CheckClassAdapter;
import sheep.loader.asm.HookTransformer;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Offline bytecode transformation smoke test using the locally installed game
 * executables when present (skipped on machines without them). It never
 * launches the game or loads game classes; only ASM structure/verifier checks
 * are performed.
 */
class HookTransformerTest {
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

    @Test
    void transformsBothSupportedBuildsAndPassesAsmVerification() throws Exception {
        Path oldExe = Paths.get("/home/sheep_mc/CWR历史时代3/aoh3.exe");
        Path newExe = Paths.get("/home/sheep_mc/aoh3-system/aoh3.exe");
        Path steamJar = Paths.get("/home/sheep_mc/aoh3-system/Age_of_History_3_steam/game.jar");
        int tested = 0;
        for (Path target : new Path[]{oldExe, newExe, steamJar}) {
            if (Files.isRegularFile(target)) {
                verifyBuild(target);
                tested++;
            }
        }
        Assumptions.assumeTrue(tested > 0, "No local aoh3.exe / Steam game.jar builds available for offline transform smoke test");
        assertTrue(tested > 0);
    }

    private void verifyBuild(Path exe) throws Exception {
        HookTransformer transformer = new HookTransformer(null);
        Method transformTarget = HookTransformer.class.getDeclaredMethod("transformTarget", String.class, byte[].class);
        transformTarget.setAccessible(true);
        try (ZipFile zip = new ZipFile(exe.toFile())) {
            final ZipFile gamesZip = zip;
            ClassLoader gameLoader = new ClassLoader(HookTransformerTest.class.getClassLoader()) {
                @Override
                protected Class<?> findClass(String name) throws ClassNotFoundException {
                    ZipEntry e = gamesZip.getEntry(name.replace('.', '/') + ".class");
                    if (e == null) {
                        throw new ClassNotFoundException(name);
                    }
                    try {
                        byte[] bytes = readAll(gamesZip.getInputStream(e));
                        return defineClass(name, bytes, 0, bytes.length);
                    } catch (Exception ex) {
                        throw new ClassNotFoundException(name, ex);
                    }
                }
            };
            for (String cls : TARGET_CLASSES) {
                ZipEntry entry = zip.getEntry(cls + ".class");
                assertNotNull(entry, "missing class " + cls + " in " + exe);
                byte[] original = readAll(zip.getInputStream(entry));
                Object result = transformTarget.invoke(transformer, cls, original);
                assertNotNull(result, "no hooks were applied to " + cls + " in " + exe);
                Field bytesField = result.getClass().getDeclaredField("bytes");
                bytesField.setAccessible(true);
                byte[] transformed = (byte[]) bytesField.get(result);
                assertNotNull(transformed);
                assertTrue(transformed.length > original.length, "transformed class should grow: " + cls);

                // Structural ASM check (ClassReader + CheckClassAdapter without loading game classes).
                StringWriter sw = new StringWriter();
                ClassReader cr = new ClassReader(transformed);
                CheckClassAdapter.verify(cr, gameLoader, false, new PrintWriter(sw));
                String errors = sw.toString();
                assertTrue(errors.trim().isEmpty(), "ASM verify failed for " + cls + " in " + exe + ":\n" + errors);
            }
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }
}
