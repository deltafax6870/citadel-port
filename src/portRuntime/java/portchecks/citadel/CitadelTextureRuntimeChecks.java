package portchecks.citadel;

import com.github.alexthe666.citadel.client.texture.ColorMappedTexture;
import com.github.alexthe666.citadel.client.texture.VideoFrameTexture;

import com.mojang.blaze3d.platform.NativeImage;
import com.github.alexthe666.citadel.ClientProxy;
import com.github.alexthe666.citadel.client.shader.PostEffectRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

/** Runs against native CPU images, GPU textures and the game's shader manager. */
public final class CitadelTextureRuntimeChecks {
    private static int checks;
    private static void check(boolean pass, String label) { checks++; if (!pass) throw new AssertionError(label); }
    public static void verify() {
        try (NativeImage image = new NativeImage(4, 1, true); NativeImage ramp = new NativeImage(1, 3, true)) {
            ramp.setPixel(0, 0, 0x80112233); ramp.setPixel(0, 1, 0xff445566); ramp.setPixel(0, 2, 0x80112233);
            image.setPixel(0, 0, 0x80112233); image.setPixel(1, 0, 0x00445566);
            image.setPixel(2, 0, 0xff445566); image.setPixel(3, 0, 0xff778899);
            ColorMappedTexture.processColorMap(image, ramp, new int[]{0xaa0000, 0x00bb00, 0x0000cc});
            check(image.getPixel(0,0) == 0x800000cc, "Duplicate ramp entries use the last match and preserve source alpha");
            check(image.getPixel(1,0) == 0x00445566, "Fully transparent pixels remain unchanged");
            check(image.getPixel(2,0) == 0xff00bb00, "Palette replacement preserves RGB channel order");
            check(image.getPixel(3,0) == 0xff778899, "Unmapped pixels remain unchanged");
        }
        VideoFrameTexture texture = new VideoFrameTexture(new NativeImage(2, 2, true));
        try {
            var previous = texture.getTexture(); var view = texture.getTextureView();
            texture.setPixels(new NativeImage(3, 5, true));
            check(texture.getTexture().getWidth(0) == 3 && texture.getTexture().getHeight(0) == 5, "Video resize replaces GPU allocation dimensions");
            check(previous.isClosed() && view.isClosed(), "Video resize releases old GPU texture and view");
            var sameSize = texture.getTexture();
            texture.setPixels(new NativeImage(3, 5, true));
            check(texture.getTexture() == sameSize && !sameSize.isClosed(), "Equal-sized frame upload reuses GPU allocation");
        } finally { texture.close(); }
        var id = ClientProxy.RAINBOW_AURA_POST_SHADER;
        PostEffectRegistry.registerEffect(id);
        var target = PostEffectRegistry.getRenderTargetFor(id);
        check(target != null, "Native rainbow post-chain parses and creates a real target");
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), 0xff335577, target.getDepthTexture(), 1);
        PostEffectRegistry.renderEffectForNextTick(id);
        PostEffectRegistry.processEffects(Minecraft.getInstance().getMainRenderTarget());
        PostEffectRegistry.blitEffects();
        var old = target.getColorTexture();
        PostEffectRegistry.resize(64, 48);
        check(old.isClosed() && target.width == 64 && target.height == 48, "Post-effect resize releases old native target");
        var resized = target.getColorTexture();
        PostEffectRegistry.clear();
        check(resized.isClosed(), "Post-effect clear releases owned target");
        check(PostEffectRegistry.getRenderTargetFor(id) != null, "Clearing owned targets leaves the borrowed shader chain reusable");
        PostEffectRegistry.clear();
        System.out.println(checks + " native Citadel palette, video GPU ownership and post-chain lifecycle assertions passed");
    }
}
