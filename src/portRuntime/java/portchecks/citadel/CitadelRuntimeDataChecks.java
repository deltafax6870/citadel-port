package portchecks.citadel;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.item.component.CustomRenderDisplay;
import com.github.alexthe666.citadel.recipe.GuideRecipePreview;
import com.github.alexthe666.citadel.server.entity.CitadelEntityData;
import com.github.alexthe666.citadel.server.message.GuideRecipePackets;
import com.github.alexthe666.citadel.server.tick.modifier.CelestialTickRateModifier;
import com.github.alexthe666.citadel.server.world.CitadelServerData;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import java.util.*;

public final class CitadelRuntimeDataChecks {
    private static int assertions;
    static void check(boolean value, String message) { assertions++; if (!value) throw new AssertionError(message); }
    public static int verify(MinecraftServer server) {
        var level = server.overworld();
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        ItemStack inner = new ItemStack(Items.DIAMOND, 3);
        inner.set(DataComponents.CUSTOM_NAME, Component.literal("Native component fixture"));
        var component = new CustomRenderDisplay(inner, true, false, true, true, 1.5f);
        var encoded = CustomRenderDisplay.CODEC.encodeStart(ops, component).getOrThrow();
        var decoded = CustomRenderDisplay.CODEC.parse(ops, encoded).getOrThrow();
        check(decoded.shake() && decoded.spin() && decoded.zoom() && !decoded.bob() && decoded.scale() == 1.5f, "Custom component flags and scale must round-trip");
        check(ItemStack.matches(decoded.item(), inner), "Custom component item identity, count and name must round-trip");
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            CustomRenderDisplay.STREAM_CODEC.encode(buf, component);
            int bytes = buf.writerIndex();
            var fromWire = CustomRenderDisplay.STREAM_CODEC.decode(buf);
            check(fromWire.equals(component) && buf.readableBytes() == 0, "Binary component codec must preserve the complete immutable value");
            System.out.println("Citadel custom display component binary payload bytes=" + bytes);
            buf.clear();
            ItemStack fancy = new ItemStack(Citadel.FANCY_ITEM.get());
            fancy.set(Citadel.CUSTOM_RENDER_DISPLAY, component);
            ItemStack.STREAM_CODEC.encode(buf, fancy);
            var received = ItemStack.STREAM_CODEC.decode(buf);
            check(received.is(Citadel.FANCY_ITEM.get()) && received.get(Citadel.CUSTOM_RENDER_DISPLAY).equals(component), "Real item component transport must resolve registered component IDs");
        } finally { buf.release(); }
        CompoundTag serverOwned = new CompoundTag(); serverOwned.putInt("ProtectedValue", 42);
        CompoundTag preferences = new CompoundTag(); preferences.putInt("ProtectedValue", 0);
        preferences.putFloat("CitadelRotateSpeed", Float.NaN); preferences.putFloat("CitadelRotateHeight", 999);
        preferences.putString("CitadelFollowerType", "citadel");
        var merged = com.github.alexthe666.citadel.server.message.PropertiesMessage.mergeCosmeticPreferences(serverOwned, preferences);
        check(merged.getIntOr("ProtectedValue", 0) == 42 && !merged.contains("CitadelRotateSpeed"), "Cosmetic updates preserve server-owned data and reject non-finite values");
        check(merged.getFloatOr("CitadelRotateHeight", 0f) == 2f && merged.getStringOr("CitadelFollowerType", "").equals("citadel"), "Cosmetic preferences retain valid options and bound GUI slider values");
        check(!serverOwned.contains("CitadelFollowerType"), "Cosmetic merge does not mutate the previous attachment");
        var cow = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        check(cow != null && !cow.hasData(Citadel.ENTITY_DATA), "Living entities without Citadel data must not allocate the attachment eagerly");
        CompoundTag tag = new CompoundTag(); tag.putString("Fixture", "native attachment");
        CitadelEntityData.setCitadelTag(cow, tag);
        tag.putString("Fixture", "external mutation");
        check(CitadelEntityData.getCitadelTag(cow).getStringOr("Fixture", "").equals("native attachment"), "Published attachment must own a snapshot");
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        cow.saveWithoutId(output);
        CompoundTag saved = output.buildResult();
        var loaded = EntityType.COW.create(level, EntitySpawnReason.LOAD);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        check(CitadelEntityData.getCitadelTag(loaded).getStringOr("Fixture", "").equals("native attachment"), "Native entity persistence must restore synchronized attachment data");
        CompoundTag legacy = saved.copy();
        legacy.remove("neoforge:attachments");
        CompoundTag oldTag = new CompoundTag(); oldTag.putInt("LegacyValue", 73);
        legacy.put("CitadelData", oldTag);
        var migrated = EntityType.COW.create(level, EntitySpawnReason.LOAD);
        migrated.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), legacy));
        check(CitadelEntityData.getCitadelTag(migrated).getIntOr("LegacyValue", 0) == 73, "Old CitadelData must migrate after native attachment loading");
        CompoundTag conflict = saved.copy(); conflict.put("CitadelData", oldTag);
        var preferred = EntityType.COW.create(level, EntitySpawnReason.LOAD);
        preferred.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), conflict));
        check(CitadelEntityData.getCitadelTag(preferred).getStringOr("Fixture", "").equals("native attachment"), "Modern attachment data must win over stale legacy fields");
        var data = new CitadelServerData(server);
        data.getOrCreateTickRateTracker().tickRateModifierList.add(new CelestialTickRateModifier(1000, 2));
        var codec = CitadelServerData.TYPE.codecFactory().create(level);
        var dataJson = codec.encodeStart(ops, data).getOrThrow();
        var restored = codec.parse(ops, dataJson).getOrThrow();
        check(restored.getOrCreateTickRateTracker().getCelestialMultiplier() == 2, "World saved-data codec must preserve active celestial modifiers");
        check(CitadelServerData.factory(server) == CitadelServerData.factory(server), "Repeated world-data access must reuse the type and codec factories");
        var recipeId = ResourceKey.create(Registries.RECIPE, Identifier.parse("minecraft:oak_planks"));
        var recipe = server.getRecipeManager().byKey(recipeId).orElseThrow();
        var preview = GuideRecipePreview.create(recipe, level, Set.of());
        check(!preview.slots().isEmpty() && preview.results().stream().anyMatch(stack -> stack.is(Items.OAK_PLANKS) && stack.getCount() == 4), "Guide preview must resolve real recipe ingredients and output counts");
        var packet = new GuideRecipePackets.Reply(recipeId.identifier(), Optional.of(preview));
        var wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());
        try {
            GuideRecipePackets.Reply.CODEC.encode(wire, packet);
            var reply = GuideRecipePackets.Reply.CODEC.decode(wire);
            check(reply.id().equals(recipeId.identifier()) && reply.preview().isPresent() && wire.readableBytes() == 0, "Guide response must round-trip over the native registry-aware stream");
            check(ItemStack.matches(reply.preview().get().results().getFirst(), preview.results().getFirst()), "Guide wire output must retain count and components");
            wire.clear();
            Identifier.STREAM_CODEC.encode(wire, Identifier.parse("citadel:invalid_fixture"));
            wire.writeVarInt(1025);
            try { GuideRecipePackets.Request.CODEC.decode(wire); throw new AssertionError("Oversized request accepted"); }
            catch (io.netty.handler.codec.DecoderException expected) { assertions++; }
        } finally { wire.release(); }
        System.out.println(assertions + " native Citadel registration, component, entity attachment, migration, world-data and guide codec assertions passed");
        return assertions;
    }
}
