package com.github.alexthe666.citadel.client.model.container;

import com.google.gson.*;
import net.minecraft.resources.Identifier;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/** Legacy authoring predicates retained as model data, independent of removed game override classes. */
public record TabulaItemOverride(Identifier model, Map<Identifier, Float> predicates) {
    public TabulaItemOverride { predicates = Map.copyOf(predicates); }
    public Identifier getModel() { return model; }
    public boolean matches(ToDoubleFunction<Identifier> properties) {
        for (var predicate : predicates.entrySet())
            if (properties.applyAsDouble(predicate.getKey()) < predicate.getValue()) return false;
        return true;
    }
    public static final class Deserializer implements JsonDeserializer<TabulaItemOverride> {
        @Override public TabulaItemOverride deserialize(JsonElement value, Type type, JsonDeserializationContext context) {
            var json = value.getAsJsonObject();
            Map<Identifier, Float> properties = new LinkedHashMap<>();
            if (json.has("predicate")) for (var entry : json.getAsJsonObject("predicate").entrySet())
                properties.put(Identifier.parse(entry.getKey()), entry.getValue().getAsFloat());
            return new TabulaItemOverride(Identifier.parse(json.get("model").getAsString()), properties);
        }
    }
}
