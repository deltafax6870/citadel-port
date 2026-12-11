package com.github.alexthe666.citadel.client.model.basic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Receives visible model-part geometry during native render-state extraction.
 * Implementations must copy the supplied pose immediately: the caller reuses its pose stack.
 * Replay calls {@link BasicModelPart#renderGeometry} with that frozen pose, without reading
 * the part's subsequently animated transform or visibility fields. Cube geometry remains static.
 */
public interface PartRenderCapture extends VertexConsumer {
    void capturePart(BasicModelPart part, PoseStack.Pose pose, int light, int overlay, int color);
}
