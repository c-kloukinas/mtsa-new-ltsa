package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.lang.reflect.Type;
import java.util.BitSet;
import java.util.Objects;

public class GsonConfig {

    private static class FluentAdapterFactory implements TypeAdapterFactory {
        @Override
        @SuppressWarnings("unchecked")
        public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> typeToken) {
            if (!Fluent.class.isAssignableFrom(typeToken.getRawType())) return null;
            return (TypeAdapter<T>) gson.getDelegateAdapter(this, TypeToken.get(FluentImpl.class));
        }
    }

    public static class SymbolAdapter implements MTSSynthesis.ar.dc.uba.model.language.Symbol {
        private final int kind;
        private final String string;

        public SymbolAdapter(int kind, String string) {
            this.kind = kind;
            this.string = string;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SymbolAdapter)) return false;
            SymbolAdapter that = (SymbolAdapter) o;
            return kind == that.kind && Objects.equals(string, that.string);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, string);
        }

        @Override
        public String toString() {
            return string != null ? string : String.valueOf(kind);
        }
    }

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
                    return BitSet.valueOf(ctx.<long[]>deserialize(json, long[].class));
                }
            })
            .registerTypeAdapterFactory(new FluentAdapterFactory())
            .registerTypeAdapter(MTSSynthesis.ar.dc.uba.model.language.Symbol.class,
                    (JsonDeserializer<MTSSynthesis.ar.dc.uba.model.language.Symbol>) (json, typeOfT, ctx) -> {
                        if (json.isJsonObject()) {
                            JsonObject obj = json.getAsJsonObject();
                            int kind = obj.has("kind") ? obj.get("kind").getAsInt() : ltsa.lts.Symbol.UNKNOWN_TYPE;
                            String string = obj.has("strSymbol") ? obj.get("strSymbol").getAsString()
                                    : obj.has("string")    ? obj.get("string").getAsString()
                                    : null;
                            return new SymbolAdapter(kind, string);
                        }
                        return new SymbolAdapter(ltsa.lts.Symbol.IDENTIFIER, json.getAsString());
                    })
            .create();
}
