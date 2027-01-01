package studio.proximac.flashbacktoolkit.batch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists {@link BatchExportSettings} to its own file under the game's
 * config folder, independent from Flashback's own configuration.
 */
final class BatchExportConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger("FlashbackToolkit");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("flashback_toolkit").resolve("batch_export.json");

    private BatchExportConfig() {
    }

    static BatchExportSettings load() {
        try {
            if (Files.exists(FILE)) {
                BatchExportSettings settings = GSON.fromJson(Files.readString(FILE), BatchExportSettings.class);
                if (settings != null) {
                    return settings;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("[FlashbackToolkit] Failed to load batch export settings, falling back to defaults", e);
        }
        return BatchExportSettings.seedFromFlashbackDefaults();
    }

    static void save(BatchExportSettings settings) {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(settings));
        } catch (IOException e) {
            LOGGER.warn("[FlashbackToolkit] Failed to save batch export settings", e);
        }
    }
}
