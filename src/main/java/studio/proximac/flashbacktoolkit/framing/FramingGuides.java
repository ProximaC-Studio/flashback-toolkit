package studio.proximac.flashbacktoolkit.framing;

import com.moulberry.flashback.editor.ui.ReplayUI;
import imgui.moulberry90.ImGui;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class FramingGuides {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("flashback-toolkit").resolve("framing.properties");
    private static final int[][] RATIOS = {{16, 9}, {9, 16}, {1, 1}, {4, 5}};
    private static final String[] NAMES = {"Landscape 16:9", "Vertical 9:16", "Square 1:1", "Portrait 4:5"};
    private static final int LINE = 0xBBFFFFFF;
    private static boolean loaded, window, enabled, center = true, thirds = true, safe = false;
    private static final int[] ratio = {16, 9};
    private static final float[] inset = {10};

    private FramingGuides() {}

    public static void toggleWindow() {
        load();
        window = !window;
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            ratio[0] = positive(p.getProperty("ratioX"), 16);
            ratio[1] = positive(p.getProperty("ratioY"), 9);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "false"));
            center = Boolean.parseBoolean(p.getProperty("center", "true"));
            thirds = Boolean.parseBoolean(p.getProperty("thirds", "true"));
            safe = Boolean.parseBoolean(p.getProperty("safe", "false"));
            inset[0] = Math.clamp(Float.parseFloat(p.getProperty("inset", "10")), 1, 45);
            if (!Float.isFinite(inset[0])) inset[0] = 10;
        } catch (IOException | RuntimeException e) {
            ToolkitClient.LOGGER.warn("Could not read framing settings", e);
        }
    }

    private static int positive(String s, int fallback) {
        try {
            int v = Integer.parseInt(s);
            return v > 0 && v <= 10000 ? v : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("ratioX", Integer.toString(ratio[0]));
        p.setProperty("ratioY", Integer.toString(ratio[1]));
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("center", Boolean.toString(center));
        p.setProperty("thirds", Boolean.toString(thirds));
        p.setProperty("safe", Boolean.toString(safe));
        p.setProperty("inset", Float.toString(inset[0]));
        try {
            Files.createDirectories(FILE.getParent());
            try (var out = Files.newOutputStream(FILE)) { p.store(out, "Flashback Toolkit framing"); }
        } catch (IOException e) {
            ToolkitClient.LOGGER.warn("Could not save framing settings", e);
        }
    }

    public static void render() {
        load();
        if (window) {
            boolean changed = false;
            boolean visible = ImGui.begin("Toolkit framing guides");
            if (visible) {
                if (ImGui.checkbox("Show framing guide", enabled)) { enabled = !enabled; changed = true; }
                for (int i = 0; i < RATIOS.length; i++) {
                    if (ImGui.button(NAMES[i])) {
                        ratio[0] = RATIOS[i][0]; ratio[1] = RATIOS[i][1]; changed = true;
                    }
                }
                if (ImGui.inputInt2("Aspect ratio", ratio)) {
                    ratio[0] = Math.clamp(ratio[0], 1, 10000);
                    ratio[1] = Math.clamp(ratio[1], 1, 10000);
                    changed = true;
                }
                if (ImGui.checkbox("Center lines", center)) { center = !center; changed = true; }
                if (ImGui.checkbox("Rule of thirds", thirds)) { thirds = !thirds; changed = true; }
                if (ImGui.checkbox("Safe area", safe)) { safe = !safe; changed = true; }
                if (ImGui.sliderFloat("Safe area inset (%)", inset, 1, 45)) changed = true;
                ImGui.textWrapped("Guides are preview overlays. Set matching dimensions in batch export.");
                if (ImGui.button("Close")) window = false;
            }
            ImGui.end();
            if (changed) save();
        }
        if (!enabled || Minecraft.getInstance().gui.screen() != null
                || Minecraft.getInstance().gui.overlay() != null
                || ReplayUI.frameWidth <= 0 || ReplayUI.frameHeight <= 0) return;
        var r = FrameGeometry.fit(ReplayUI.frameX, ReplayUI.frameY, ReplayUI.frameWidth,
                ReplayUI.frameHeight, ratio[0], ratio[1]);
        var draw = ImGui.getBackgroundDrawList();
        float x = r.x(), y = r.y(), w = r.width(), h = r.height();
        draw.addRect(x, y, x + w, y + h, LINE, 0, 0, 2);
        if (center) {
            draw.addLine(x + w / 2, y, x + w / 2, y + h, LINE, 1);
            draw.addLine(x, y + h / 2, x + w, y + h / 2, LINE, 1);
        }
        if (thirds) {
            for (int i = 1; i <= 2; i++) {
                draw.addLine(x + w * i / 3, y, x + w * i / 3, y + h, LINE, 1);
                draw.addLine(x, y + h * i / 3, x + w, y + h * i / 3, LINE, 1);
            }
        }
        if (safe) {
            float dx = w * inset[0] / 100, dy = h * inset[0] / 100;
            draw.addRect(x + dx, y + dy, x + w - dx, y + h - dy, LINE, 0, 0, 1);
        }
    }
}
