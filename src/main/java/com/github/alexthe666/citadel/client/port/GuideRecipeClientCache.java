package com.github.alexthe666.citadel.client.port;

import com.github.alexthe666.citadel.recipe.GuideRecipePreview;
import com.github.alexthe666.citadel.server.message.GuideRecipePackets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import java.util.*;
import java.util.stream.Collectors;

/** On-demand, bounded presentation cache; never retains a client level or server identity. */
public final class GuideRecipeClientCache {
    private static final Map<Identifier, Optional<GuideRecipePreview>> CACHE = new LinkedHashMap<>(16, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Identifier, Optional<GuideRecipePreview>> entry) { return size() > 128; }
    };
    private static final Set<Identifier> PENDING = new HashSet<>();
    private GuideRecipeClientCache() { }
    public static GuideRecipePreview get(Identifier id) {
        var cached = CACHE.get(id);
        if (cached != null) return cached.orElse(null);
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && NetworkRegistry.hasChannel(connection, GuideRecipePackets.Request.TYPE.id()) && PENDING.add(id)) {
            Set<Identifier> supported = BuiltInRegistries.RECIPE_SERIALIZER.keySet().stream()
                    .filter(key -> !key.getNamespace().equals("minecraft")).collect(Collectors.toUnmodifiableSet());
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new GuideRecipePackets.Request(id, supported));
        }
        return null;
    }
    public static void accept(GuideRecipePackets.Reply reply) { PENDING.remove(reply.id()); CACHE.put(reply.id(), reply.preview()); }
    public static void clear() { CACHE.clear(); PENDING.clear(); }
}
