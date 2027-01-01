package cn.shanghai.army.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ArmyConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path path;

    public ArmyConfigStore(Path path) {
        this.path = path;
    }

    public ArmyConfig load() {
        if (!Files.isRegularFile(path)) {
            return new ArmyConfig();
        }
        try {
            ArmyConfig config = GSON.fromJson(Files.readString(path), ArmyConfig.class);
            if (config == null) {
                config = new ArmyConfig();
            }
            config.sanitize();
            return config;
        } catch (IOException | RuntimeException exception) {
            return new ArmyConfig();
        }
    }

    public void save(ArmyConfig config) throws IOException {
        config.sanitize();
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(config) + System.lineSeparator());
    }
}
