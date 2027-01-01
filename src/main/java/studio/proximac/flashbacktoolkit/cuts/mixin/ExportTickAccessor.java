package studio.proximac.flashbacktoolkit.cuts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.moulberry.flashback.exporting.ExportJob$TickInfo", remap = false)
public interface ExportTickAccessor {
    @Accessor("serverTick") double toolkit$getServerTick();
    @Accessor("clientTick") double toolkit$getClientTick();
    @Accessor("frozen") boolean toolkit$isFrozen();

}
