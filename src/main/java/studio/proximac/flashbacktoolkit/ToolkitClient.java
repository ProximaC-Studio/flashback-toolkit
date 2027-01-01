package studio.proximac.flashbacktoolkit;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ToolkitClient implements ClientModInitializer {
    public static final String MOD_ID = "flashback_toolkit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Flashback Toolkit initialized");
    }
}
