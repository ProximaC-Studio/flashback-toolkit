package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import net.minecraft.client.Minecraft;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;

/** Experimental snapshot exporter. The replay is never modified. */
public final class WorldConverter {
    private static boolean open;
    private static WorldTerrain terrain = WorldTerrain.NORMAL;
    private static boolean fullRecording = true;
    private static volatile boolean scanLaunched;
    private static volatile boolean busy;
    private static volatile String status = "";

    private WorldConverter() {}

    public static void open() { open = true; }

    public static void render() {
        if (!open) return;
        ImGui.openPopup("###ToolkitWorldConverter");
        open = false;
        // Keep the window open through the modal's own close button.
        modal();
    }

    private static boolean visible;

    public static void renderFrame() {
        if (open) {
            visible = true;
            render();
        } else if (visible) modal();
    }

    private static void modal() {
        if (ImGuiHelper.beginPopupModalCloseable("Recording to world (experimental)###ToolkitWorldConverter",
                ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.textUnformatted("Export the viewed dimension as a new overworld.");
            ImGui.textUnformatted("Only the selected dimension is exported as an overworld.");
            ImGui.textWrapped("A full scan seeks through the replay to collect chunks from different places.");
            ImGui.textWrapped("A snapshot exports only the terrain at the current tick.");
            ImGui.textWrapped("Entities use their last observed state. Player and NPC markers do not preserve skins.");
            ImGui.textUnformatted("New terrain uses the selected seed. Recorded blocks stay unchanged.");
            if (ImGui.beginCombo("World type", terrain.label())) {
                for (var option : WorldTerrain.values()) {
                    if (ImGui.selectable(option.label())) terrain = option;
                }
                ImGui.endCombo();
            }
            ImGui.textUnformatted("Nether and End change terrain generation only.");
            ImGui.textUnformatted("Sky and dimension behavior remain overworld.");
            ImGui.textUnformatted("A new world is written to the Minecraft saves folder.");
            WorldSettingsEditor.render();
            WorldRuleEditor.render();
            var replay = Flashback.getReplayServer();
            boolean scanning = WorldScan.running();
            boolean ready = replay != null && replay.replayPaused && !Flashback.isExporting()
                    && !busy && !scanning && WorldSettingsEditor.valid();
            if (!ready && !busy && !scanning) ImGui.textUnformatted("Pause the replay and check settings before exporting.");
            String message = scanLaunched ? WorldScan.status() : status;
            if (!message.isEmpty()) ImGui.textWrapped(message);
            if (ready && ImGui.button("Export current snapshot")) {
                fullRecording = false;
                start();
            }
            if (ready) {
                ImGui.sameLine();
                if (ImGui.button("Scan and export world")) {
                    fullRecording = true;
                    start();
                }
            }
            if (scanning) {
                if (WorldScan.canExportCollected() && ImGui.button("Export collected chunks")) WorldScan.exportCollected();
                if (ImGui.button("Cancel scan")) WorldScan.cancel();
            }
            ImGui.sameLine();
            if (ImGui.button("Close")) {
                visible = false;
                ImGui.closeCurrentPopup();
            }
            ImGuiHelper.endPopupModalCloseable();
        } else {
            visible = false;
        }
    }

    private static void start() {
        var replay = Flashback.getReplayServer();
        if (replay == null || busy) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            fail(new IllegalStateException("No replay dimension is visible."));
            return;
        }
        var dimension = minecraft.level.dimension();
        var selectedTerrain = terrain;
        var selectedOptions = WorldSettingsEditor.values();
        boolean scan = fullRecording;
        scanLaunched = false;
        var selectedRules = WorldRuleEditor.values();
        var selectedDifficulty = WorldRuleEditor.difficulty();
        var gameDirectory = minecraft.gameDirectory.toPath();
        String name = "Flashback-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        busy = true;
        status = "Capturing recorded chunks...";
        try {
            replay.executeIfPossible(() -> {
                try {
                    if (scan) {
                        WorldScan.start(replay, dimension, gameDirectory, name, selectedTerrain, selectedRules,
                                selectedDifficulty, selectedOptions);
                        scanLaunched = true;
                        busy = false;
                        return;
                    }
                    var snapshot = WorldSnapshot.capture(replay, dimension, name, selectedTerrain, selectedRules,
                            selectedDifficulty, selectedOptions);
                    status = "Writing " + snapshot.chunks().size() + " chunks...";
                    CompletableFuture.runAsync(() -> {
                        try {
                            var path = WorldSnapshotWriter.write(gameDirectory, name, snapshot);
                            status = "Saved " + snapshot.chunks().size() + " chunks at " + path;
                            notifyClient("World snapshot saved: " + path.getFileName());
                        } catch (Exception e) {
                            fail(e);
                        } finally {
                            busy = false;
                        }
                    });
                } catch (Exception | LinkageError e) {
                    fail(e);
                    busy = false;
                }
            });
        } catch (RuntimeException e) {
            fail(e);
            busy = false;
        }
    }

    static void notifyClient(String message) {
        Minecraft.getInstance().execute(() -> ReplayUI.setInfoOverlayShort(message));
    }

    private static void fail(Throwable error) {
        ToolkitClient.LOGGER.error("Recording to world export failed", error);
        status = "Export failed: " + (error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
        notifyClient(status);
    }
}
