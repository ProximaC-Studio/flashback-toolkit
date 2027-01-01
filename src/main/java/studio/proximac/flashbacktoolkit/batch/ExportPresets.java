package studio.proximac.flashbacktoolkit.batch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

final class ExportPresets {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("flashback-toolkit").resolve("export-presets.json");
    private static Map<String, BatchExportSettings> presets;

    private ExportPresets() {}

    static Map<String, BatchExportSettings> all() {
        if (presets == null) {
            presets = new LinkedHashMap<>();
            if (Files.exists(FILE)) {
                try {
                    Map<String, BatchExportSettings> loaded = JSON.fromJson(Files.readString(FILE),
                            new TypeToken<LinkedHashMap<String, BatchExportSettings>>() {}.getType());
                    if (loaded != null) loaded.forEach((name, value) -> {
                        if (name != null && !name.isBlank() && value != null
                                && value.resolution != null && value.resolution.length == 2
                                && value.framerate != null && value.framerate.length == 1
                                && value.orthographicZoom != null && value.orthographicZoom.length == 1) {
                            presets.put(name, value);
                        }
                    });
                } catch (IOException | RuntimeException e) {
                    ToolkitClient.LOGGER.warn("Could not load export presets", e);
                }
            }
        }
        return presets;
    }

    static BatchExportSettings copy(BatchExportSettings settings) {
        return JSON.fromJson(JSON.toJson(settings), BatchExportSettings.class);
    }

    static void put(String name, BatchExportSettings settings) {
        all().put(name, copy(settings));
        save();
    }

    static void remove(String name) {
        all().remove(name);
        save();
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Path temp = Files.createTempFile(FILE.getParent(), "presets-", ".tmp");
            try {
                Files.writeString(temp, JSON.toJson(all()));
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            ToolkitClient.LOGGER.warn("Could not save export presets", e);
        }
    }
}
