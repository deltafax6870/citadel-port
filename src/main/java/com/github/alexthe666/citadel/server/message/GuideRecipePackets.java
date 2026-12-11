package com.github.alexthe666.citadel.server.message;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.recipe.GuideRecipePreview;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.*;
import io.netty.handler.codec.DecoderException;

public final class GuideRecipePackets {
    private GuideRecipePackets() { }
    public record Request(Identifier id, Set<Identifier> supportedSerializers) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.parse("citadel:guide_recipe_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((buffer, value) -> {
            Identifier.STREAM_CODEC.encode(buffer, value.id);
            buffer.writeVarInt(value.supportedSerializers.size());
            for (var id : value.supportedSerializers) Identifier.STREAM_CODEC.encode(buffer, id);
        }, buffer -> {
            var id = Identifier.STREAM_CODEC.decode(buffer);
            int count = buffer.readVarInt();
            if (count < 0 || count > 1024) throw new DecoderException("Invalid guide serializer count");
            Set<Identifier> supported = new HashSet<>();
            for (int i = 0; i < count; i++) supported.add(Identifier.STREAM_CODEC.decode(buffer));
            return new Request(id, Set.copyOf(supported));
        });
        @Override public Type<Request> type() { return TYPE; }
    }
    public record Reply(Identifier id, Optional<GuideRecipePreview> preview) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Identifier.parse("citadel:guide_recipe_reply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.of((buffer, value) -> {
            Identifier.STREAM_CODEC.encode(buffer, value.id);
            buffer.writeBoolean(value.preview.isPresent());
            value.preview.ifPresent(preview -> GuideRecipePreview.STREAM_CODEC.encode(buffer, preview));
        }, buffer -> new Reply(Identifier.STREAM_CODEC.decode(buffer), buffer.readBoolean()
                ? Optional.of(GuideRecipePreview.STREAM_CODEC.decode(buffer)) : Optional.empty()));
        @Override public Type<Reply> type() { return TYPE; }
    }
    public record Invalidate() implements CustomPacketPayload {
        public static final Type<Invalidate> TYPE = new Type<>(Identifier.parse("citadel:guide_recipe_invalidate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Invalidate> CODEC = StreamCodec.unit(new Invalidate());
        @Override public Type<Invalidate> type() { return TYPE; }
    }
    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Request.TYPE, Request.CODEC, (request, context) -> context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            var holder = player.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, request.id));
            Optional<GuideRecipePreview> preview = Optional.empty();
            if (holder.isPresent()) {
                try { preview = Optional.of(GuideRecipePreview.create(holder.get(), player.level(), request.supportedSerializers)); }
                catch (RuntimeException failure) { Citadel.LOGGER.warn("Unable to resolve guide preview {}", request.id, failure); }
            }
            PacketDistributor.sendToPlayer(player, new Reply(request.id, preview));
        }));
        registrar.playToClient(Reply.TYPE, Reply.CODEC, (reply, context) -> context.enqueueWork(() ->
                com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.accept(reply)));
        registrar.playToClient(Invalidate.TYPE, Invalidate.CODEC, (message, context) -> context.enqueueWork(() ->
                com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.clear()));
    }
}
