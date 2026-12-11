package com.github.alexthe666.citadel.client.port;

import com.github.alexthe666.citadel.client.model.TabulaModel;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.jetbrains.annotations.Nullable;

public record TabulaPreviewState(TabulaModel model, Identifier texture, Quaternionf rotation,
        int x0, int y0, int x1, int y1, float scale, Matrix3x2f pose,
        @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
    public TabulaPreviewState(TabulaModel model, Identifier texture, Quaternionf rotation,
            int x0, int y0, int x1, int y1, float scale, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea) {
        this(model, texture, new Quaternionf(rotation), x0, y0, x1, y1, scale, new Matrix3x2f(pose), scissorArea,
                bounds(x0, y0, x1, y1, pose, scissorArea));
    }
    private static ScreenRectangle bounds(int x0, int y0, int x1, int y1, Matrix3x2f pose, @Nullable ScreenRectangle scissor) {
        var bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(pose);
        return scissor == null ? bounds : bounds.intersection(scissor);
    }
}
