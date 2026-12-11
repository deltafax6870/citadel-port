package com.github.alexthe666.citadel.client.model.basic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.function.Function;

public abstract class BasicEntityModel<T extends Entity>  {
    private final Function<Identifier, RenderType> renderType;
    public boolean young, riding;
    public float attackTime;
    public int textureWidth = 64;
    public int textureHeight = 32;

    protected BasicEntityModel() {
        this(net.minecraft.client.renderer.rendertype.RenderTypes::entityCutout);
    }

    protected BasicEntityModel(Function<Identifier, RenderType> p_102613_) {
        this.renderType = p_102613_;
    }


    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLightIn, int packedOverlayIn, int color) {
        this.parts().forEach((part) -> part.render(poseStack, vertexConsumer, packedLightIn, packedOverlayIn, color));
    }

    public final RenderType renderType(Identifier texture) { return renderType.apply(texture); }
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        renderToBuffer(pose, buffer, light, overlay, -1);
    }
    public void copyPropertiesTo(BasicEntityModel<?> other) {
        other.young = young; other.riding = riding; other.attackTime = attackTime;
    }
    public abstract Iterable<BasicModelPart> parts();

    public abstract void setupAnim(T p_102618_, float p_102619_, float p_102620_, float p_102621_, float p_102622_, float p_102623_);

    public void prepareMobModel(T p_102614_, float p_102615_, float p_102616_, float p_102617_) {
    }
}