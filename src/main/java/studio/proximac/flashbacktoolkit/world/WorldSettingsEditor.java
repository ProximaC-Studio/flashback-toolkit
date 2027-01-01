package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.editor.ui.ImGuiHelper;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImString;
import net.minecraft.world.level.GameType;

final class WorldSettingsEditor {
    private static ImString seed;
    private static GameType mode = GameType.CREATIVE;
    private static WorldOptions.Weather weather = WorldOptions.Weather.RECORDED;
    private static int time;
    private static boolean entities = true, markers = true;

    private WorldSettingsEditor() {}

    static void render() {
        if (seed == null) seed = ImGuiHelper.createResizableImString("0");
        ImGui.separatorText("World settings");
        ImGui.inputText("Terrain seed", seed);
        if (!valid()) ImGui.textWrapped("Enter a signed 64-bit integer seed.");
        if (ImGui.beginCombo("Game mode", mode.getName())) {
            for (var option : GameType.values()) if (ImGui.selectable(option.getName())) mode = option;
            ImGui.endCombo();
        }
        String[] times = {"Recorded", "Day", "Noon", "Night"};
        if (ImGui.beginCombo("Initial time", times[time])) {
            for (int i = 0; i < times.length; i++) if (ImGui.selectable(times[i])) time = i;
            ImGui.endCombo();
        }
        if (ImGui.beginCombo("Initial weather", weather.name())) {
            for (var option : WorldOptions.Weather.values()) if (ImGui.selectable(option.name())) weather = option;
            ImGui.endCombo();
        }
        if (ImGui.checkbox("Include recorded entities", entities)) entities = !entities;
        if (entities && ImGui.checkbox("Represent players and NPCs with armor stands", markers)) markers = !markers;
    }

    static boolean valid() {
        if (seed == null) return true;
        try { Long.parseLong(seed.get()); return true; }
        catch (NumberFormatException e) { return false; }
    }

    static WorldOptions values() {
        return new WorldOptions(seed == null ? 0 : Long.parseLong(seed.get()), mode,
                switch (time) { case 1 -> 1000; case 2 -> 6000; case 3 -> 13000; default -> -1; },
                weather, entities, markers);
    }
}
