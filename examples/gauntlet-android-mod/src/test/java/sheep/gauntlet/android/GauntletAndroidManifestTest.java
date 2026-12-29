package sheep.gauntlet.android;

import org.junit.jupiter.api.Test;
import sheep.loader.json.Json;
import sheep.loader.mod.ModManifest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GauntletAndroidManifestTest {
    @Test
    void manifestIsAndroidOnlyAndDeclaresScriptsAndRules() throws Exception {
        Path resources = Paths.get("src/main/resources").toAbsolutePath().normalize();
        String json = new String(Files.readAllBytes(resources.resolve("mod.json")), StandardCharsets.UTF_8);
        ModManifest m = ModManifest.parse(resources, false, json);
        assertEquals("sheep.gauntlet.android", m.id);
        assertEquals("0.1.0", m.version);
        assertEquals("android", m.environment);
        assertTrue(m.environmentMatches(true));
        assertFalse(m.environmentMatches(false));
        assertTrue(m.mixins.isEmpty(), "Android module must not declare Mixin configs");
        assertEquals("sheep.gauntlet.android.GauntletAndroidMod", m.mainClass);
        assertTrue(Files.isRegularFile(resources.resolve("scripts/unsupported_probe.js")));
        assertTrue(Files.isRegularFile(resources.resolve("rules/android_gauntlet.json")));
        Map<String, Object> root = Json.parseObject(json);
        Map<String, Object> custom = Json.asObject(root.get("custom"));
        Map<String, Object> sheep = Json.asObject(custom.get("sheep"));
        List<Object> scripts = Json.asArray(sheep.get("scripts"));
        assertNotNull(scripts);
        assertEquals("scripts/unsupported_probe.js", scripts.get(0));
    }

    @Test
    void negativeMixinFixtureIsAndroidOnlyAndHasMixins() throws Exception {
        Path fixture = Paths.get("negative-fixtures/mixin-rejected").toAbsolutePath().normalize();
        assertTrue(Files.isRegularFile(fixture.resolve("mod.json")));
        ModManifest m = ModManifest.parse(fixture, false,
                new String(Files.readAllBytes(fixture.resolve("mod.json")), StandardCharsets.UTF_8));
        assertEquals("android", m.environment);
        assertFalse(m.activeMixins(true).isEmpty());
    }
}
