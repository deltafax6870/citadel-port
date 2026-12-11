package com.github.alexthe666.citadel.client.shader;

import com.github.alexthe666.citadel.Citadel;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.*;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import java.util.*;

/** Native framegraph effects; ShaderManager owns chains and this registry owns its target textures. */
public final class PostEffectRegistry {
    private static final Identifier FINAL = Identifier.parse("citadel:final");
    private static final Set<Identifier> REGISTRY = new LinkedHashSet<>();
    private static final Map<Identifier, PostEffect> EFFECTS = new HashMap<>();
    private static final CrossFrameResourcePool POOL = new CrossFrameResourcePool(3);
    private static final RenderPipeline COMPOSITE = RenderPipeline.builder()
            .withLocation(Identifier.parse("citadel:post_composite"))
            .withVertexShader(RenderPipelines.ENTITY_OUTLINE_BLIT.getVertexShader())
            .withFragmentShader(RenderPipelines.ENTITY_OUTLINE_BLIT.getFragmentShader())
            .withSampler("InSampler").withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE, SourceFactor.ONE, DestFactor.ZERO))).build();
    private PostEffectRegistry() { }
    public static RenderPipeline compositePipeline() { return COMPOSITE; }
    public static void clear() {
        EFFECTS.values().forEach(effect -> effect.target.destroyBuffers());
        EFFECTS.clear();
        POOL.clear();
    }
    public static void registerEffect(Identifier id) { REGISTRY.add(id); }
    public static void onInitializeOutline() { clear(); }
    private static Identifier nativeId(Identifier id) {
        String path = id.getPath();
        if (path.startsWith("shaders/post/")) path = path.substring("shaders/post/".length());
        if (path.endsWith(".json")) path = path.substring(0, path.length() - 5);
        return id.withPath(path);
    }
    private static PostEffect effect(Identifier id) {
        if (!REGISTRY.contains(id)) return null;
        var minecraft = Minecraft.getInstance();
        var chain = minecraft.getShaderManager().getPostChain(nativeId(id), Set.of(FINAL));
        if (chain == null) return null;
        var previous = EFFECTS.get(id);
        if (previous == null || previous.chain != chain) {
            if (previous != null) previous.target.destroyBuffers();
            var main = minecraft.getMainRenderTarget();
            previous = new PostEffect(chain, new TextureTarget("Citadel post effect " + nativeId(id), main.width, main.height, true));
            clearTarget(previous.target);
            EFFECTS.put(id, previous);
        }
        var main = minecraft.getMainRenderTarget();
        if (previous.target.width != main.width || previous.target.height != main.height) {
            previous.target.resize(main.width, main.height);
            clearTarget(previous.target);
        }
        return previous;
    }
    public static void resize(int width, int height) {
        for (var effect : EFFECTS.values()) { effect.target.resize(width, height); clearTarget(effect.target); }
        POOL.clear();
    }
    public static RenderTarget getRenderTargetFor(Identifier id) { var effect = effect(id); return effect == null ? null : effect.target; }
    public static void renderEffectForNextTick(Identifier id) { var effect = effect(id); if (effect != null) effect.enabled = true; }
    private static void clearTarget(RenderTarget target) {
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), 0, target.getDepthTexture(), 1);
    }
    public static void clearAndBindWrite(RenderTarget main) {
        for (var effect : EFFECTS.values()) if (effect.enabled) clearTarget(effect.target);
    }
    public static void processEffects(RenderTarget main) {
        for (var effect : EFFECTS.values()) {
            if (!effect.enabled) continue;
            FrameGraphBuilder frame = new FrameGraphBuilder();
            var handle = frame.importExternal("Citadel final", effect.target);
            effect.chain.addToFrame(frame, effect.target.width, effect.target.height, PostChain.TargetBundle.of(FINAL, handle));
            frame.execute(POOL);
        }
        POOL.endFrame();
    }
    public static void blitEffects() {
        var main = Minecraft.getInstance().getMainRenderTarget();
        for (var effect : EFFECTS.values()) {
            if (!effect.enabled) continue;
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    () -> "Citadel aura composite", main.getColorTextureView(), OptionalInt.empty())) {
                pass.setPipeline(COMPOSITE);
                pass.bindTexture("InSampler", effect.target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.draw(0, 3);
            } finally {
                clearTarget(effect.target);
                effect.enabled = false;
            }
        }
    }
    private static final class PostEffect {
        final PostChain chain;
        final RenderTarget target;
        boolean enabled;
        PostEffect(PostChain chain, RenderTarget target) { this.chain = chain; this.target = target; }
    }
}
