package com.github.alexthe666.citadel.client.model.container;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import java.util.List;

/** Native immutable block model part; authored display transforms remain accessible to item adapters. */
public class BakedTabulaModel implements BlockStateModel, BlockStateModelPart {
    private final ImmutableList<BakedQuad> quads;
    private final Material.Baked particle;
    private final ImmutableMap<ItemDisplayContext, Transformation> transforms;
    private final int flags;

    public BakedTabulaModel(ImmutableList<BakedQuad> quads, TextureAtlasSprite particle,
                            ImmutableMap<ItemDisplayContext, Transformation> transforms) {
        this.quads = quads;
        this.particle = new Material.Baked(particle, false);
        this.transforms = transforms;
        int materialFlags = 0;
        for (BakedQuad quad : quads) materialFlags |= quad.materialInfo().flags();
        this.flags = materialFlags;
    }
    @Override public void collectParts(RandomSource random, List<BlockStateModelPart> output) { output.add(this); }
    @Override public List<BakedQuad> getQuads(@Nullable Direction direction) { return direction == null ? quads : List.of(); }
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction, RandomSource random) { return getQuads(direction); }
    @Override public boolean useAmbientOcclusion() { return true; }
    @Override public Material.Baked particleMaterial() { return particle; }
    @Override public int materialFlags() { return flags; }
    public TextureAtlasSprite getParticleIcon() { return particle.sprite(); }
    public ItemTransforms getTransforms() { return ItemTransforms.NO_TRANSFORMS; }
    public Transformation getDisplayTransform(ItemDisplayContext context) { return transforms.getOrDefault(context, Transformation.IDENTITY); }
    public boolean isGui3d() { return false; }
    public boolean usesBlockLight() { return false; }
}
