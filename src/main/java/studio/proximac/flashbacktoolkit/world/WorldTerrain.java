package studio.proximac.flashbacktoolkit.world;

import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.PrimaryLevelData;

import java.util.List;
import java.util.Optional;

/** Terrain generated outside the recorded chunks. The exported level remains an overworld. */
public enum WorldTerrain {
    NORMAL("Normal"),
    FLAT("Flat"),
    VOID("Void"),
    NETHER("Nether"),
    END("End");

    private final String label;

    WorldTerrain(String label) { this.label = label; }

    public String label() { return label; }

    WorldDimensions dimensions(RegistryAccess registry, WorldDimensions normal) {
        return switch (this) {
            case NORMAL -> normal;
            case FLAT -> normal.replaceOverworldGenerator(registry,
                    WorldPresets.createFlatWorldDimensions(registry).overworld());
            case VOID -> {
                var flat = (FlatLevelSource) WorldPresets.createFlatWorldDimensions(registry).overworld();
                var voidBiome = registry.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_VOID);
                var settings = flat.settings().withBiomeAndLayers(
                        List.of(new FlatLayerInfo(1, Blocks.AIR)), Optional.of(HolderSet.direct()), voidBiome);
                yield normal.replaceOverworldGenerator(registry, new FlatLevelSource(settings));
            }
            case NETHER -> normal.replaceOverworldGenerator(registry,
                    normal.get(LevelStem.NETHER).orElseThrow().generator());
            case END -> normal.replaceOverworldGenerator(registry,
                    normal.get(LevelStem.END).orElseThrow().generator());
        };
    }

    PrimaryLevelData.SpecialWorldProperty specialProperty() {
        return this == FLAT || this == VOID
                ? PrimaryLevelData.SpecialWorldProperty.FLAT
                : PrimaryLevelData.SpecialWorldProperty.NONE;
    }
}
