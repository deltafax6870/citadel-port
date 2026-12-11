package com.github.alexthe666.citadel.client.event;

import com.github.alexthe666.citadel.client.port.FollowerSnapshotHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.neoforged.bus.api.Event;

/** Native render-state callbacks; geometry callbacks expose the active vertex stream. */
public class EventLivingRenderer extends Event {
    private final LivingEntityRenderState state;
    private final EntityModel<?> model;
    private final PoseStack pose;
    public EventLivingRenderer(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose) {
        this.state = state; this.model = model; this.pose = pose;
    }
    public LivingEntityRenderState getRenderState() { return state; }
    public EntityModel<?> getModel() { return model; }
    public PoseStack getPoseStack() { return pose; }
    public float getPartialTicks() { return ((FollowerSnapshotHolder)state).citadel$partialTick(); }
    public static class SetupRotations extends EventLivingRenderer {
        private final float bodyYRot;
        public SetupRotations(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose, float bodyYRot) {
            super(state, model, pose); this.bodyYRot = bodyYRot;
        }
        public float getBodyYRot() { return bodyYRot; }
    }
    public static class AccessToVertexConsumer extends EventLivingRenderer {
        private final VertexConsumer vertices;
        private final int light;
        public AccessToVertexConsumer(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light) {
            super(state, model, pose); this.vertices = vertices; this.light = light;
        }
        public float getBodyYRot() { return getRenderState().bodyRot; }
        public VertexConsumer getVertexConsumer() { return vertices; }
        public int getPackedLight() { return light; }
    }
    public static class PreSetupAnimations extends AccessToVertexConsumer {
        public PreSetupAnimations(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light) { super(state, model, pose, vertices, light); }
    }
    public static class PostSetupAnimations extends AccessToVertexConsumer {
        public PostSetupAnimations(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light) { super(state, model, pose, vertices, light); }
    }
    public static class PostRenderModel extends AccessToVertexConsumer {
        public PostRenderModel(LivingEntityRenderState state, EntityModel<?> model, PoseStack pose, VertexConsumer vertices, int light) { super(state, model, pose, vertices, light); }
    }
}
