package studio.proximac.flashbacktoolkit.world;

import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImInt;
import net.minecraft.world.Difficulty;

/** Pre-export controls. Each export receives an immutable copy of the selected values. */
final class WorldRuleEditor {
    private enum Preset {
        VANILLA("Vanilla"), PRESERVE_MAP("Preserve map"), CUSTOM("Custom");
        final String label;
        Preset(String label) { this.label = label; }
    }

    private static Difficulty difficulty = Difficulty.PEACEFUL;
    private static Preset preset = Preset.VANILLA;
    private static WorldRuleValues values = WorldRuleValues.VANILLA;

    private WorldRuleEditor() {}

    static WorldRuleValues values() { return values; }
    static Difficulty difficulty() { return difficulty; }

    static void render() {
        ImGui.separatorText("Game rules");
        if (ImGui.beginCombo("Difficulty", difficulty.getKey())) {
            for (Difficulty option : Difficulty.values()) {
                if (ImGui.selectable(option.getKey())) difficulty = option;
            }
            ImGui.endCombo();
        }
        if (ImGui.beginCombo("Rule preset", preset.label)) {
            for (Preset option : Preset.values()) {
                if (ImGui.selectable(option.label)) {
                    preset = option;
                    if (option == Preset.VANILLA) values = WorldRuleValues.VANILLA;
                    if (option == Preset.PRESERVE_MAP) values = WorldRuleValues.PRESERVE_MAP;
                }
            }
            ImGui.endCombo();
        }
        if (preset == Preset.PRESERVE_MAP) {
            ImGui.textWrapped("Random ticks are disabled to help keep ordinary ice from melting.");
        }
        if (ImGui.treeNode("Customize game rules")) {
            ImInt ticks = new ImInt(values.randomTickSpeed());
            ImInt fire = new ImInt(values.fireSpreadRadius());
            boolean changed = ImGui.inputInt("Random tick speed", ticks);
            boolean time = values.advanceTime();
            boolean weather = values.advanceWeather();
            boolean mobs = values.spawnMobs();
            boolean griefing = values.mobGriefing();
            boolean inventory = values.keepInventory();
            if (ImGui.checkbox("Advance time", time)) { time = !time; changed = true; }
            if (ImGui.checkbox("Advance weather", weather)) { weather = !weather; changed = true; }
            if (ImGui.checkbox("Spawn mobs", mobs)) { mobs = !mobs; changed = true; }
            if (ImGui.checkbox("Mob griefing", griefing)) { griefing = !griefing; changed = true; }
            if (ImGui.inputInt("Fire spread radius", fire)) changed = true;
            ImGui.textDisabled("Fire radius 0 disables spread, -1 is unlimited.");
            if (ImGui.checkbox("Keep inventory", inventory)) { inventory = !inventory; changed = true; }
            if (changed) {
                values = new WorldRuleValues(ticks.get(), time, weather, mobs, griefing, fire.get(), inventory);
                preset = Preset.CUSTOM;
            }
            ImGui.treePop();
        }
    }
}
