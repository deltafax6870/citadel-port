package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventGetOutlineColor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Outline color is captured during native entity extraction, before deferred rendering. */
@Mixin(EntityRenderer.class)
public class EntityOutlineColorMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int citadel$outline(Entity entity, Operation<Integer> original) {
        int color = original.call(entity);
        var event = new EventGetOutlineColor(entity, color);
        NeoForge.EVENT_BUS.post(event);
        return event.getResult() == TriState.TRUE ? event.getColor() : color;
    }
    @org.spongepowered.asm.mixin.injection.Inject(method = "extractRenderState", at = @At("TAIL"))
    private void citadel$captureFollower(Entity entity, net.minecraft.client.renderer.entity.state.EntityRenderState state,
            float partialTick, org.spongepowered.asm.mixin.injection.callback.CallbackInfo info) {
        var holder = (com.github.alexthe666.citadel.client.port.FollowerSnapshotHolder) state;
        holder.citadel$follower(null);
        holder.citadel$partialTick(partialTick);
        holder.citadel$mainModel(null);
        if (!(entity instanceof net.minecraft.world.entity.player.Player player) || player.isSpectator()
                || !player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE)
                || !com.github.alexthe666.citadel.Citadel.PATREONS.contains(player.getGameProfile().name())) return;
        var tag = com.github.alexthe666.citadel.server.entity.CitadelEntityData.getOrCreateCitadelTag(player);
        String renderer = tag.getStringOr("CitadelFollowerType", "citadel");
        if (renderer.equals("none")) return;
        holder.citadel$follower(new com.github.alexthe666.citadel.client.port.CitadelFollowerSnapshot(renderer,
                tag.getFloatOr("CitadelRotateDistance", 2), tag.getFloatOr("CitadelRotateSpeed", 1),
                tag.getFloatOr("CitadelRotateHeight", 1), player.tickCount + partialTick, player.getBbWidth(), player.getBbHeight()));
    }

}
