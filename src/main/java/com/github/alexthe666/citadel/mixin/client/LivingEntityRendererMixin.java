package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventLivingRenderer;
import com.github.alexthe666.citadel.client.port.FollowerSnapshotHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Shadow protected EntityModel<?> model;
    @Inject(method = "submit", at = @At("HEAD"))
    private void citadel$mainModel(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector output, CameraRenderState camera, CallbackInfo callback) {
        ((FollowerSnapshotHolder)state).citadel$mainModel(model);
    }
    @Inject(method = "setupRotations", at = @At("RETURN"))
    private void citadel$rotations(LivingEntityRenderState state, PoseStack pose, float bodyRotation, float scale, CallbackInfo callback) {
        NeoForge.EVENT_BUS.post(new EventLivingRenderer.SetupRotations(state, model, pose, bodyRotation));
    }
}
