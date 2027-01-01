package studio.proximac.flashbacktoolkit.cuts;

/** Interpolate four packed byte channels with a weight from 0 to 256. */
public final class CrossfadePixels {
    private CrossfadePixels() {}

    public static int blend(int from, int to, int weight) {
        int inverse = 256 - weight;
        int lanes = 0x00ff00ff;
        int low = (((from & lanes) * inverse + (to & lanes) * weight) >>> 8) & lanes;
        int high = (((((from >>> 8) & lanes) * inverse + ((to >>> 8) & lanes) * weight) >>> 8) & lanes) << 8;
        return low | high;
    }

}
