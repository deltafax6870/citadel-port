package com.github.alexthe666.citadel.client.shader;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Native reloadable pipeline using the game's real transform and global uniform buffers. */
public final class CitadelInternalShaders {
    private CitadelInternalShaders() { }
    private static final RenderPipeline RAINBOW = RenderPipeline.builder(
            RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.parse("citadel:rainbow_aura"))
            .withVertexShader(Identifier.parse("citadel:core/rendertype_rainbow_aura"))
            .withFragmentShader(Identifier.parse("citadel:core/rendertype_rainbow_aura"))
            .withSampler("Sampler0").withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            .withCull(false).withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(DepthStencilState.DEFAULT).build();
    public static RenderPipeline getRenderTypeRainbowAura() { return RAINBOW; }
}
