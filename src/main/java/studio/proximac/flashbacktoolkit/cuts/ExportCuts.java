package studio.proximac.flashbacktoolkit.cuts;

import studio.proximac.flashbacktoolkit.cuts.mixin.ExportTickAccessor;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

public final class ExportCuts {
    private static Constructor<?> tickConstructor;

    private ExportCuts() {}

    public static List<?> filter(List<?> ticks, List<CutRange> cuts, int start, double fps) {
        if (cuts.isEmpty() || ticks.isEmpty()) return ticks;
        var frames = new ArrayList<CutFrameClock.Frame>(ticks.size());
        for (Object tick : ticks) {
            var access = (ExportTickAccessor) tick;
            frames.add(new CutFrameClock.Frame(access.toolkit$getServerTick(),
                    access.toolkit$getClientTick(), access.toolkit$isFrozen()));
        }
        var mapped = CutFrameClock.map(frames, cuts, start, fps);
        var result = new ArrayList<Object>(mapped.size());
        for (var entry : mapped) {
            Object original = ticks.get(entry.sourceIndex());
            var frame = frames.get(entry.sourceIndex());
            if (Math.abs(frame.clientTick() - entry.clientTick()) < 0.0000001) {
                result.add(original);
            } else {
                result.add(create(original.getClass(), frame, entry.clientTick()));
            }
        }
        return result;
    }

    private static Object create(Class<?> type, CutFrameClock.Frame frame, double clientTick) {
        try {
            if (tickConstructor == null || tickConstructor.getDeclaringClass() != type) {
                tickConstructor = type.getDeclaredConstructor(double.class, double.class, boolean.class);
                tickConstructor.setAccessible(true);
            }
            return tickConstructor.newInstance(frame.serverTick(), clientTick, frame.frozen());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct Flashback export timing", e);
        }
    }

    public static boolean hasRetainedTick(List<CutRange> cuts, int start, int end) {
        return end > start && CutRanges.nextRetained(cuts, start) < end;
    }
}
