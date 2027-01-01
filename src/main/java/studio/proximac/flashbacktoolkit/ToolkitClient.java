package studio.proximac.flashbacktoolkit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import studio.proximac.flashbacktoolkit.cuts.PreviewCrossfade;
import studio.proximac.flashbacktoolkit.world.WorldScan;
import studio.proximac.flashbacktoolkit.cuts.CutPreview;
import studio.proximac.flashbacktoolkit.batch.ExportWarmup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ToolkitClient implements ClientModInitializer {
    public static final String MOD_ID = "flashback_toolkit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Flashback Toolkit initialized");
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> PreviewCrossfade.close());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            WorldScan.clientTick();
            CutPreview.tick();
            ExportWarmup.tick();
        });
    }
}
