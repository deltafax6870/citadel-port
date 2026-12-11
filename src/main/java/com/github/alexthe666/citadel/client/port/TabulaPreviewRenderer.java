package com.github.alexthe666.citadel.client.port;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class TabulaPreviewRenderer extends PictureInPictureRenderer<TabulaPreviewState> {
    public TabulaPreviewRenderer(MultiBufferSource.BufferSource buffers) { super(buffers); }
    @Override public Class<TabulaPreviewState> getRenderStateClass() { return TabulaPreviewState.class; }
    @Override protected float getTranslateY(int height, int guiScale) { return height / 2f; }
    @Override protected String getTextureLabel() { return "Citadel Tabula preview"; }
    @Override protected void renderToTexture(TabulaPreviewState state, PoseStack pose) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        pose.scale(1, 1, -1);
        pose.mulPose(state.rotation());
        state.model().resetToDefaultPose();
        state.model().renderToBuffer(pose, bufferSource.getBuffer(RenderTypes.entityCutout(state.texture())),
                15728880, OverlayTexture.NO_OVERLAY, -1);
    }
}
