package com.github.alexthe666.citadel.client;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.item.component.CustomRenderDisplay;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.sprite.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.*;
import org.joml.*;
import java.lang.Math;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.concurrent.ThreadLocalRandom;

/** Captures nested items, icon sprites and animation before native deferred submission. */
public final class CitadelItemstackRenderer implements ItemModel {
    private static final Identifier DEFAULT_ICON = Identifier.parse("citadel:textures/gui/book/icon_default.png");
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final CapturedRenderer RENDERER = new CapturedRenderer();
    private static final Vector3fc[] EXTENTS = {new Vector3f(), new Vector3f(1), new Vector3f(1,0,0), new Vector3f(0,1,0),
            new Vector3f(0,0,1), new Vector3f(1,1,0), new Vector3f(1,0,1), new Vector3f(0,1,1)};
    private static final RenderPipeline ICON_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.parse("citadel:item_icon")).withDepthStencilState(DepthStencilState.DEFAULT).withCull(false).build();
    private static final Function<Identifier, RenderType> ICON_TYPES = Util.memoize(texture -> RenderType.create("citadel_item_icon",
            RenderSetup.builder(ICON_PIPELINE).withTexture("Sampler0", texture).bufferSize(256).createRenderSetup()));
    private final ModelRenderProperties properties;
    private final SpriteGetter sprites;
    private final Matrix4f transform;
    public CitadelItemstackRenderer(ModelRenderProperties properties, SpriteGetter sprites, Matrix4fc transform) {
        this.properties = properties; this.sprites = sprites; this.transform = new Matrix4f(transform);
    }
    public static RenderPipeline iconPipeline() { return ICON_PIPELINE; }

    @Override public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver,
            ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
        Captured captured;
        if (stack.is(Citadel.FANCY_ITEM.get())) {
            int depth = DEPTH.get();
            var display = stack.getOrDefault(Citadel.CUSTOM_RENDER_DISPLAY, CustomRenderDisplay.DEFAULT);
            var inner = new ItemStackRenderState();
            DEPTH.set(depth + 1);
            try {
                resolver.updateForTopItem(inner, depth >= 16 ? new ItemStack(Items.BARRIER) : display.item(), context, level, owner, seed);
            } finally { if (depth == 0) DEPTH.remove(); else DEPTH.set(depth); }
            double ticks = Util.getMillis() / 50.0 + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            boolean defaults = !stack.has(Citadel.CUSTOM_RENDER_DISPLAY);
            float x = 0, y = 0, z = 0;
            if (display.shake()) {
                var random = ThreadLocalRandom.current();
                x = (random.nextFloat() - .5f) * .1f; y = (random.nextFloat() - .5f) * .1f; z = (random.nextFloat() - .5f) * .1f;
            }
            if (defaults || display.bob()) y += .05f + .1f * (float)Math.sin(.3 * ticks);
            float zoom = defaults || display.zoom() ? (float)(1 + .15 * (Math.sin(ticks * .3) + 1)) : 1;
            captured = new Fancy(inner, x, y, z, display.spin() ? (float)Math.toRadians((6 * ticks) % 360) : 0, zoom * display.scale());
            output.setAnimated();
        } else if (stack.is(Citadel.EFFECT_ITEM.get())) {
            Identifier id;
            var selected = stack.get(Citadel.DISPLAY_EFFECT);
            if (selected != null) id = selected.identifier();
            else {
                int size = BuiltInRegistries.MOB_EFFECT.size();
                var effect = size == 0 ? null : BuiltInRegistries.MOB_EFFECT.byId((int)Math.floorMod(Util.getMillis() / 500, size));
                id = effect == null ? Identifier.parse("minecraft:speed") : BuiltInRegistries.MOB_EFFECT.getKey(effect);
                output.setAnimated();
            }
            var sprite = sprites.get(new SpriteId(net.minecraft.client.renderer.Sheets.GUI_SHEET, id.withPrefix("mob_effect/")));
            captured = new Icon(sprite.atlasLocation(), sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1());
        } else {
            captured = new Icon(stack.getOrDefault(Citadel.ICON_LOCATION, DEFAULT_ICON), 0, 1, 0, 1);
        }
        var layer = output.newLayer();
        layer.setExtents(() -> EXTENTS);
        layer.setLocalTransform(transform);
        layer.setupSpecialModel(RENDERER, captured);
        properties.applyToLayer(layer, context);
        output.appendModelIdentityElement(this);
        output.appendModelIdentityElement(captured);
    }
    private sealed interface Captured permits Fancy, Icon { }
    private record Fancy(ItemStackRenderState inner, float x, float y, float z, float spin, float scale) implements Captured { }
    private record Icon(Identifier texture, float u0, float u1, float v0, float v1) implements Captured { }
    private static final class CapturedRenderer implements SpecialModelRenderer<Captured> {
        @Override public Captured extractArgument(ItemStack stack) { throw new IllegalStateException("Citadel items must be extracted through their native item model"); }
        @Override public void getExtents(Consumer<Vector3fc> output) { for (var point : EXTENTS) output.accept(point); }
        @Override public void submit(Captured argument, PoseStack pose, SubmitNodeCollector output, int light, int overlay, boolean foil, int outline) {
            if (argument instanceof Fancy fancy) {
                pose.pushPose();
                try {
                    pose.translate(.5 + fancy.x, .5 + fancy.y, .5 + fancy.z);
                    pose.mulPose(new Quaternionf().rotateY(fancy.spin));
                    pose.scale(fancy.scale, fancy.scale, fancy.scale);
                    fancy.inner.submit(pose, output, light, overlay, outline);
                } finally { pose.popPose(); }
            } else if (argument instanceof Icon icon) {
                output.submitCustomGeometry(pose, ICON_TYPES.apply(icon.texture), (matrix, vertices) -> {
                    vertices.addVertex(matrix.pose(), 1, 1, .5f).setUv(icon.u1, icon.v0).setColor(-1);
                    vertices.addVertex(matrix.pose(), 0, 1, .5f).setUv(icon.u0, icon.v0).setColor(-1);
                    vertices.addVertex(matrix.pose(), 0, 0, .5f).setUv(icon.u0, icon.v1).setColor(-1);
                    vertices.addVertex(matrix.pose(), 1, 0, .5f).setUv(icon.u1, icon.v1).setColor(-1);
                });
            }
        }
    }
    public record Unbaked(Identifier base) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = Identifier.CODEC.fieldOf("base").xmap(Unbaked::new, Unbaked::base);
        @Override public MapCodec<Unbaked> type() { return MAP_CODEC; }
        @Override public void resolveDependencies(ResolvableModel.Resolver resolver) { resolver.markDependency(base); }
        @Override public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
            var baker = context.blockModelBaker();
            var model = baker.getModel(base);
            return new CitadelItemstackRenderer(ModelRenderProperties.fromResolvedModel(baker, model, model.getTopTextureSlots()), context.sprites(), transform);
        }
    }
}
