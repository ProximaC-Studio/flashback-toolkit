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
            ImGui.textWrapped("Exports recorded chunks and entities available at the paused tick.");
            ImGui.textWrapped("The viewed dimension becomes the new overworld.");
            ImGui.textWrapped("Player and NPC markers use armor stands with heads and equipment.");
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
            boolean ready = replay != null && replay.replayPaused && !Flashback.isExporting()
                    && !busy && WorldSettingsEditor.valid();
            if (!ready && !busy) ImGui.textUnformatted("Pause the replay and check settings before exporting.");
            if (!status.isEmpty()) ImGui.textWrapped(status);
            if (ready && ImGui.button("Export snapshot")) start();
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
        var selectedRules = WorldRuleEditor.values();
        var selectedDifficulty = WorldRuleEditor.difficulty();
        var gameDirectory = minecraft.gameDirectory.toPath();
        String name = "Flashback-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        busy = true;
        status = "Capturing recorded chunks...";
        try {
            replay.executeIfPossible(() -> {
                try {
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
