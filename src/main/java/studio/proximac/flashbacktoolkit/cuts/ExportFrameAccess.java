package studio.proximac.flashbacktoolkit.cuts;

import java.util.List;

public interface ExportFrameAccess {
    void toolkit$configure(List<CutRange> cuts, double fps);
    void toolkit$sourceTick(double tick);
}
