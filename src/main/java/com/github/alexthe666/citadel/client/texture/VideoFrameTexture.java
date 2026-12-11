package com.github.alexthe666.citadel.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ARGB;

import java.awt.image.BufferedImage;

public class VideoFrameTexture extends DynamicTexture {

    public VideoFrameTexture(NativeImage image) {
        super(() -> "Citadel video frame", image);
    }


    @Override
    public void setPixels(NativeImage image) {
        if (image == getPixels()) { upload(); return; }
        var oldTexture = this.texture;
        var oldView = this.textureView;
        boolean resize = oldTexture == null || oldTexture.getWidth(0) != image.getWidth() || oldTexture.getHeight(0) != image.getHeight();
        if (resize) {
            var device = com.mojang.blaze3d.systems.RenderSystem.getDevice();
            var replacement = device.createTexture(() -> "Citadel video frame", 5,
                    com.mojang.blaze3d.textures.TextureFormat.RGBA8, image.getWidth(), image.getHeight(), 1, 1);
            com.mojang.blaze3d.textures.GpuTextureView view;
            try { view = device.createTextureView(replacement); }
            catch (Throwable failure) { replacement.close(); throw failure; }
            super.setPixels(image);
            this.texture = replacement;
            this.textureView = view;
            if (oldView != null) oldView.close();
            if (oldTexture != null) oldTexture.close();
        } else {
            super.setPixels(image);
        }
        upload();
    }

    public void setPixelsFromBufferedImage(BufferedImage bufferedImage) {
        for(int i = 0; i < Math.min(this.getPixels().getWidth(), bufferedImage.getWidth()); i++){
            for(int j = 0; j < Math.min(this.getPixels().getHeight(), bufferedImage.getHeight()); j++){
                int color = bufferedImage.getRGB(i, j);
                int r = color >> 16 & 255;
                int g = color >> 8 & 255;
                int b = color & 255;
                this.getPixels().setPixel(i, j, 0xff000000 | color & 0x00ffffff);
            }
        }
        this.upload();
    }
}
