package com.github.alexthe666.citadel.server.message;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.server.entity.CitadelEntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class PropertiesMessage implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<PropertiesMessage> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("citadel", "properties"));
    public static final StreamCodec<FriendlyByteBuf, PropertiesMessage> CODEC = StreamCodec.ofMember(PropertiesMessage::write, PropertiesMessage::read);
    private String propertyID;
    private CompoundTag compound;
    private int entityID;

    public PropertiesMessage(String propertyID, CompoundTag compound, int entityID) {
        this.propertyID = propertyID;
        this.compound = compound;
        this.entityID = entityID;
    }

    public static void write(PropertiesMessage message, FriendlyByteBuf packetBuffer) {
        PacketBufferUtils.writeUTF8String(packetBuffer, message.propertyID);
        PacketBufferUtils.writeTag(packetBuffer, message.compound);
        packetBuffer.writeInt(message.entityID);
    }

    public static PropertiesMessage read(FriendlyByteBuf packetBuffer) {
        return new PropertiesMessage(PacketBufferUtils.readUTF8String(packetBuffer), PacketBufferUtils.readTag(packetBuffer), packetBuffer.readInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PropertiesMessage message, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.flow().isClientbound()) {
                Citadel.PROXY.handlePropertiesPacket(message.propertyID, message.compound, message.entityID);
            } else {
                var player = context.player();
                if (message.entityID != player.getId()) return;
                if (!message.propertyID.equals("CitadelPatreonConfig") && !message.propertyID.equals("CitadelTagUpdate")) return;
                CitadelEntityData.setCitadelTag(player,
                        mergeCosmeticPreferences(CitadelEntityData.getCitadelTag(player), message.compound));
            }
        });
    }
    /** Client preferences must never replace server-owned entity attachments. */
    public static CompoundTag mergeCosmeticPreferences(CompoundTag current, CompoundTag supplied) {
        CompoundTag result = current.copy();
        for (String key : new String[]{"CitadelFollowerType", "CitadelCapeType"})
            supplied.getString(key).filter(value -> value.length() <= 128).ifPresent(value -> result.putString(key, value));
        supplied.getBoolean("CitadelCapeDisabled").ifPresent(value -> result.putBoolean("CitadelCapeDisabled", value));
        copyBoundedFloat(result, supplied, "CitadelRotateDistance", 0.125f, 5f);
        copyBoundedFloat(result, supplied, "CitadelRotateSpeed", 0f, 5f);
        copyBoundedFloat(result, supplied, "CitadelRotateHeight", 0f, 2f);
        return result;
    }
    private static void copyBoundedFloat(CompoundTag result, CompoundTag supplied, String key, float min, float max) {
        supplied.getFloat(key).filter(Float::isFinite).ifPresent(value -> result.putFloat(key, Math.clamp(value, min, max)));
    }

}