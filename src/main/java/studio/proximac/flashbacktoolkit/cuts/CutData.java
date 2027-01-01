package studio.proximac.flashbacktoolkit.cuts;

import com.google.gson.Gson;
import com.google.gson.JsonArray;

import java.util.Arrays;
import java.util.List;

public final class CutData {
    private static final Gson JSON = new Gson();

    private CutData() {}

    public static List<CutRange> decode(JsonArray data) {
        if (data == null) return List.of();
        try {
            CutRange[] ranges = JSON.fromJson(data, CutRange[].class);
            return ranges == null ? List.of() : CutRanges.normalize(Arrays.asList(ranges), Integer.MAX_VALUE);
        } catch (RuntimeException invalid) {
            return List.of();
        }
    }

    public static JsonArray encode(List<CutRange> ranges) {
        return JSON.toJsonTree(ranges.toArray(CutRange[]::new)).getAsJsonArray();
    }
}
