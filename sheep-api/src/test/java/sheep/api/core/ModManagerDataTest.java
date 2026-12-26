package sheep.api.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import sheep.api.ui.impl.ModManagerData;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ModManagerDataTest {
    @TempDir
    Path tmp;

    private void writeJar(Path jar, String id, String name, String version) throws Exception {
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("mod.json"));
            z.write(("{\"schema\":2,\"id\":\"" + id + "\",\"name\":\"" + name
                    + "\",\"version\":\"" + version + "\"}").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
    }

    @Test
    void scansModsReadsLogAndUpdatesConfigAtomically() throws Exception {
        Path home = tmp.resolve("sheep-mod");
        Files.createDirectories(home);
        writeJar(home.resolve("zeta.jar"), "test.zeta", "Zeta Mod", "1.0.0");
        writeJar(home.resolve("alpha.jar"), "test.alpha", "Alpha Mod", "2.0.0");
        Path dirMod = home.resolve("folder-mod");
        Files.createDirectories(dirMod);
        Files.write(dirMod.resolve("mod.json"),
                "{\"schema\":2,\"id\":\"test.folder\",\"name\":\"Folder Mod\",\"version\":\"0.5.0\"}"
                        .getBytes(StandardCharsets.UTF_8));
        Files.write(home.resolve("notes.txt"), "ignored".getBytes(StandardCharsets.UTF_8));
        // Preserve extra keys and order when toggling
        Files.write(home.resolve("config.json"),
                "{\"disabled\":[\"test.alpha\"],\"order\":[\"test.folder\",\"test.zeta\"],\"other\":42}"
                        .getBytes(StandardCharsets.UTF_8));

        List<ModManagerData.InstalledMod> mods = ModManagerData.scan(home, Arrays.asList("test.zeta", "sheep.api"));
        assertEquals(3, mods.size());
        assertEquals("test.folder", mods.get(0).id);
        assertEquals("test.zeta", mods.get(1).id);
        assertEquals("test.alpha", mods.get(2).id);
        assertTrue(mods.get(0).disabled == false && mods.get(0).loaded == false);
        assertTrue(mods.get(1).loaded && mods.get(1).archive);
        assertTrue(mods.get(2).disabled && mods.get(2).loaded == false);

        ModManagerData.setDisabled(home, "test.zeta", true);
        String cfg = new String(Files.readAllBytes(home.resolve("config.json")), StandardCharsets.UTF_8);
        assertTrue(cfg.contains("\"other\""), cfg);
        assertTrue(cfg.contains("\"test.zeta\""), cfg);
        ModManagerData.setDisabled(home, "test.alpha", false);
        ModManagerData.ConfigState state = ModManagerData.loadConfig(home);
        assertTrue(state.disabled.contains("test.zeta"));
        assertFalse(state.disabled.contains("test.alpha"));
        assertEquals(Arrays.asList("test.folder", "test.zeta"), state.order);

        // invalid config must not be silently overwritten
        Files.write(home.resolve("config.json"), "{broken".getBytes(StandardCharsets.UTF_8));
        assertThrows(java.io.IOException.class, () -> ModManagerData.setDisabled(home, "test.zeta", false));

        // Reorder preserves disabled and writes normalized order
        Files.write(home.resolve("config.json"),
                "{\"disabled\":[\"test.zeta\"],\"order\":[\"test.folder\",\"test.zeta\",\"test.alpha\"]}"
                        .getBytes(StandardCharsets.UTF_8));
        List<String> moved = ModManagerData.move(home, Arrays.asList("test.folder", "test.zeta", "test.alpha"), "test.alpha", -1);
        assertEquals(Arrays.asList("test.folder", "test.alpha", "test.zeta"), moved);
        ModManagerData.ConfigState afterMove = ModManagerData.loadConfig(home);
        assertEquals(Arrays.asList("test.folder", "test.alpha", "test.zeta"), afterMove.order);
        assertTrue(afterMove.disabled.contains("test.zeta"));

        Path logs = home.resolve(".sheep").resolve("logs");
        Files.createDirectories(logs);
        Files.write(logs.resolve("latest.log"), "l1\nl2\nl3\nl4\n".getBytes(StandardCharsets.UTF_8));
        String tail = ModManagerData.readLogTail(home, 2);
        assertEquals("l3\nl4", tail);
    }
}
