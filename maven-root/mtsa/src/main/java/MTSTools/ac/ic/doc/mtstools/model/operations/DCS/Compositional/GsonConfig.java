package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import com.google.gson.*;

import java.lang.reflect.Type;
import java.util.BitSet;

public class GsonConfig {
    public static final Gson INSTANCE = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeHierarchyAdapter(BitSet.class, new JsonSerializer<BitSet>() {
                @Override
                public JsonElement serialize(BitSet src, Type typeOfSrc, JsonSerializationContext ctx) {
                    return ctx.serialize(src.toLongArray());
                }
            })
            .registerTypeHierarchyAdapter(BitSet.class, new JsonDeserializer<BitSet>() {
                @Override
                public BitSet deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext ctx)
                        throws JsonParseException {
                    long[] words = ctx.deserialize(json, long[].class);
                    return BitSet.valueOf(words);
                }
            })
            .create();
}
