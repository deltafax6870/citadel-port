package com.github.alexthe666.citadel.client.shader;

import com.github.alexthe666.citadel.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import java.util.function.Function;

public final class CitadelShaderRenderTypes {
    private CitadelShaderRenderTypes() { }
    private static final OutputTarget OUTPUT = new OutputTarget("citadel_rainbow_aura", () -> {
        var target = PostEffectRegistry.getRenderTargetFor(ClientProxy.RAINBOW_AURA_POST_SHADER);
        if (target != null) target.copyDepthFrom(Minecraft.getInstance().getMainRenderTarget());
        return target;
    });
    private static final Function<Identifier, RenderType> TYPES = net.minecraft.util.Util.memoize(texture -> RenderType.create("citadel_rainbow_aura",
            RenderSetup.builder(CitadelInternalShaders.getRenderTypeRainbowAura()).withTexture("Sampler0", texture)
                    .setOutputTarget(OUTPUT).bufferSize(256).sortOnUpload().createRenderSetup()));
    public static RenderType getRainbowAura(Identifier texture) { return TYPES.apply(texture); }
}
