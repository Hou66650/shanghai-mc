package cn.shanghai.army.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ArmyConfigStoreTest {
    @TempDir
    Path tempDir;

    @Test
    void terrainDestructionDefaultsToOff() {
        ArmyConfigStore store = new ArmyConfigStore(tempDir.resolve("config/army.json"));
        assertFalse(store.load().terrainDestruction());
    }

    @Test
    void toggleRoundTrips(@TempDir Path ignored) throws Exception {
        Path path = tempDir.resolve("config/army.json");
        ArmyConfigStore store = new ArmyConfigStore(path);
        ArmyConfig config = store.load();
        config.terrainDestruction(true);
        store.save(config);
        assertTrue(store.load().terrainDestruction());
    }

    @Test
    void malformedConfigFailsSafe() throws Exception {
        Path path = tempDir.resolve("army.json");
        Files.writeString(path, "not json");
        assertFalse(new ArmyConfigStore(path).load().terrainDestruction());
    }

    @Test
    void unsafeTerrainLimitsAreClamped() throws Exception {
        Path path = tempDir.resolve("army.json");
        Files.writeString(path, "{\"terrainDestruction\":true,\"blockBreaksPerShot\":100000,\"terrainRadius\":1000}");
        ArmyConfig config = new ArmyConfigStore(path).load();
        assertTrue(config.terrainDestruction());
        assertEquals(ArmyConfig.MAX_BLOCK_BREAKS_PER_SHOT, config.blockBreaksPerShot());
        assertEquals(ArmyConfig.MAX_TERRAIN_RADIUS, config.terrainRadius());
    }
}
