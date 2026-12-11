package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventLivingRenderer;
import com.github.alexthe666.citadel.client.port.FollowerSnapshotHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelFeatureRenderer.class)
public abstract class ModelFeatureRendererMixin {
    @Shadow @Final private PoseStack poseStack;
    private void event(SubmitNodeStorage.ModelSubmit<?> submit, VertexConsumer buffer, int phase) {
        if (!(submit.state() instanceof LivingEntityRenderState state) || !(submit.model() instanceof EntityModel<?> model)
                || ((FollowerSnapshotHolder)state).citadel$mainModel() != model) return;
        var vertices = submit.sprite() == null ? buffer : submit.sprite().wrap(buffer);
        NeoForge.EVENT_BUS.post(switch(phase) {
            case 0 -> new EventLivingRenderer.PreSetupAnimations(state, model, poseStack, vertices, submit.lightCoords());
            case 1 -> new EventLivingRenderer.PostSetupAnimations(state, model, poseStack, vertices, submit.lightCoords());
            default -> new EventLivingRenderer.PostRenderModel(state, model, poseStack, vertices, submit.lightCoords());
        });
    }
    @Inject(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V"))
    private void citadel$before(SubmitNodeStorage.ModelSubmit<?> submit, RenderType type, VertexConsumer buffer, OutlineBufferSource outline, MultiBufferSource.BufferSource crumbling, CallbackInfo callback) { event(submit, buffer, 0); }
    @Inject(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/Model;setupAnim(Ljava/lang/Object;)V", shift = At.Shift.AFTER))
    private void citadel$after(SubmitNodeStorage.ModelSubmit<?> submit, RenderType type, VertexConsumer buffer, OutlineBufferSource outline, MultiBufferSource.BufferSource crumbling, CallbackInfo callback) { event(submit, buffer, 1); }
    @Inject(method = "renderModel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void citadel$rendered(SubmitNodeStorage.ModelSubmit<?> submit, RenderType type, VertexConsumer buffer, OutlineBufferSource outline, MultiBufferSource.BufferSource crumbling, CallbackInfo callback) { event(submit, buffer, 2); }
}
