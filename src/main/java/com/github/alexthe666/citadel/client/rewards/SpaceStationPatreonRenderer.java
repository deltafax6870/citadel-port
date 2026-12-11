package com.github.alexthe666.citadel.client.rewards;

import com.github.alexthe666.citadel.CitadelConstants;
import com.github.alexthe666.citadel.ClientProxy;
import com.github.alexthe666.citadel.client.shader.CitadelShaderRenderTypes;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.github.alexthe666.citadel.client.texture.CitadelTextureManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class SpaceStationPatreonRenderer extends CitadelPatreonRenderer {


    private static final Identifier CITADEL_TEXTURE = Identifier.fromNamespaceAndPath("citadel", "textures/patreon/citadel_model.png");
    private static final Identifier CITADEL_LIGHTS_TEXTURE = Identifier.fromNamespaceAndPath("citadel", "textures/patreon/citadel_model_glow.png");
    private final Identifier resourceLocation;
    private int[] colors;

    public SpaceStationPatreonRenderer(Identifier resourceLocation, int[] colors) {
        this.resourceLocation = resourceLocation;
        this.colors = colors;
    }


    @Override
    public void submit(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector output, int light,
            com.github.alexthe666.citadel.client.port.CitadelFollowerSnapshot state) {
        float bob = (float)(Math.sin(state.age() * .1f) * .05f - .05f);
        float rotation = Mth.wrapDegrees((state.age() * state.speed()) % 360);
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(rotation));
            pose.translate(0, state.bodyHeight() + bob + state.height() - 1, state.width() * state.distance());
            pose.mulPose(Axis.XP.rotationDegrees(75));
            pose.scale(.4f, .4f, .4f);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.YP.rotationDegrees(rotation * 10));
            if (CitadelConstants.debugShaders()) {
                PostEffectRegistry.renderEffectForNextTick(ClientProxy.RAINBOW_AURA_POST_SHADER);
                submitGeometry(pose, output, CitadelShaderRenderTypes.getRainbowAura(CITADEL_TEXTURE), light);
            } else {
                var texture = CitadelTextureManager.getColorMappedTexture(resourceLocation, CITADEL_TEXTURE, colors);
                submitGeometry(pose, output, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture), light);
                submitGeometry(pose, output, net.minecraft.client.renderer.rendertype.RenderTypes.eyes(CITADEL_LIGHTS_TEXTURE), light);
            }
        } finally { pose.popPose(); }
    }
    private static void submitGeometry(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector output,
            RenderType type, int light) {
        output.submitCustomGeometry(pose, type, (transform, vertices) -> {
            PoseStack captured = new PoseStack();
            captured.last().set(transform);
            ClientProxy.CITADEL_MODEL.resetToDefaultPose();
            ClientProxy.CITADEL_MODEL.renderToBuffer(captured, vertices, light, OverlayTexture.NO_OVERLAY);
        });
    }
}
