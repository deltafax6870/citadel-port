package com.github.alexthe666.citadel.client.port;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.jetbrains.annotations.Nullable;

public final class CitadelGuiGeometry {
    private CitadelGuiGeometry() { }
    public static void line(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, int color) {
        float dx = x1 - x0, dy = y1 - y0;
        float length = (float)Math.hypot(dx, dy);
        if (length == 0) { graphics.fill((int)x0, (int)y0, (int)x0 + 1, (int)y0 + 1, color); return; }
        var pose = new Matrix3x2f(graphics.pose());
        var scissor = graphics.peekScissorStack();
        var bounds = new ScreenRectangle((int)Math.floor(Math.min(x0, x1) - 1), (int)Math.floor(Math.min(y0, y1) - 1),
                (int)Math.ceil(Math.abs(dx) + 2), (int)Math.ceil(Math.abs(dy) + 2)).transformMaxBounds(pose);
        graphics.submitGuiElementRenderState(new Line(pose, x0, y0, x1, y1, -dy / length / 2, dx / length / 2,
                color, scissor, scissor == null ? bounds : bounds.intersection(scissor)));
    }
    private record Line(Matrix3x2f pose, float x0, float y0, float x1, float y1, float px, float py, int color,
                        @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public void buildVertices(VertexConsumer out) {
            out.addVertexWith2DPose(pose, x0 + px, y0 + py).setColor(color);
            out.addVertexWith2DPose(pose, x1 + px, y1 + py).setColor(color);
            out.addVertexWith2DPose(pose, x1 - px, y1 - py).setColor(color);
            out.addVertexWith2DPose(pose, x0 - px, y0 - py).setColor(color);
        }
    }
}
