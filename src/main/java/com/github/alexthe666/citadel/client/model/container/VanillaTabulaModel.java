package com.github.alexthe666.citadel.client.model.container;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.Collection;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** Tabula cubes baked through native materials, UVs and quad geometry. */
public class VanillaTabulaModel implements UnbakedModel {
    private static final ModelState IDENTITY = new ModelState() {};
    private final TabulaModelContainer model;
    private final @Nullable Material particle;
    private final List<Material> textures;
    private final ImmutableMap<ItemDisplayContext, Transformation> transforms;

    public VanillaTabulaModel(TabulaModelContainer model, @Nullable Material particle,
            ImmutableList<Material> textures, ImmutableMap<ItemDisplayContext, Transformation> transforms) {
        this.model = model;
        this.particle = particle;
        this.textures = List.copyOf(textures);
        this.transforms = transforms;
    }

    public Collection<Identifier> getDependencies() { return List.of(); }
    public Transformation getDisplayTransform(ItemDisplayContext context) {
        return transforms.getOrDefault(context, Transformation.IDENTITY);
    }
    @Override public Boolean ambientOcclusion() { return true; }
    @Override public GuiLight guiLight() { return GuiLight.FRONT; }
    @Override public TextureSlots.Data textureSlots() {
        return new TextureSlots.Data.Builder().addTexture("particle", particleMaterial()).build();
    }
    private Material particleMaterial() {
        return particle != null ? particle : textures.isEmpty()
                ? new Material(Identifier.parse("minecraft:missingno")) : textures.getFirst();
    }
    @Override public UnbakedGeometry geometry() {
        return (slots, baker, state, name) -> bakeGeometry(baker, state, name);
    }

    public QuadCollection bakeGeometry(ModelBaker baker, ModelState state, ModelDebugName name) {
        var output = new QuadCollection.Builder();
        Material selected = textures.isEmpty() ? particleMaterial() : textures.getFirst();
        Material.Baked material = baker.materials().get(selected, name);
        Matrix4f pose = new Matrix4f().translation(.5f, .5f, .5f)
                .mul(state.transformation().getMatrix()).translate(-.5f, -.5f, -.5f)
                .translate(.5f, 1.5f, .5f).scale(-1, -1, 1);
        bakeCubes(model.getCubes(), pose, material, baker, output);
        return output.build();
    }

    private void bakeCubes(List<TabulaCubeContainer> cubes, Matrix4f parent,
            Material.Baked material, ModelBaker baker, QuadCollection.Builder output) {
        for (var cube : cubes) {
            double[] p = cube.getPosition(), r = cube.getRotation(), scale = cube.getScale();
            Matrix4f pose = new Matrix4f(parent).translate((float)p[0] / 16, (float)p[1] / 16, (float)p[2] / 16)
                    .rotateZ((float)Math.toRadians(r[2])).rotateY((float)Math.toRadians(r[1])).rotateX((float)Math.toRadians(r[0]))
                    .scale((float)scale[0], (float)scale[1], (float)scale[2]);
            int[] size = cube.getDimensions();
            double[] off = cube.getOffset();
            float inflate = (float)cube.getMCScale();
            Vector3f from = new Vector3f((float)off[0] - inflate, (float)off[1] - inflate, (float)off[2] - inflate);
            Vector3f to = new Vector3f((float)off[0] + size[0] + inflate, (float)off[1] + size[1] + inflate, (float)off[2] + size[2] + inflate);
            if (!cube.isHidden() && cube.getOpacity() > 0 && Math.abs(pose.determinant3x3()) > 1e-12f) {
                Matrix4f geometryPose = new Matrix4f(pose);
                if (cube.isTextureMirrorEnabled()) geometryPose.translate((from.x + to.x) / 16, 0, 0).scale(-1, 1, 1);
                for (Direction direction : Direction.values()) {
                    CuboidFace.UVs uv = uvs(cube, direction);
                    var face = new CuboidFace(null, -1, "layer0", uv, Quadrant.R0);
                    var quad = FaceBakery.bakeQuad(baker, from, to, face, material, direction, IDENTITY, null, true, 0);
                    var transformed = transform(quad, geometryPose);
                    if (transformed != null) output.addUnculledFace(transformed);
                }
            }
            bakeCubes(cube.getChildren(), pose, material, baker, output);
        }
    }

    private CuboidFace.UVs uvs(TabulaCubeContainer cube, Direction side) {
        int[] d = cube.getDimensions(), uv = cube.getTextureOffset();
        float u = uv[0], v = uv[1], w = d[0], h = d[1], depth = d[2];
        float[] rect = switch(side) {
            case WEST -> new float[]{u, v + depth, u + depth, v + depth + h};
            case EAST -> new float[]{u + depth + w, v + depth, u + depth * 2 + w, v + depth + h};
            case DOWN -> new float[]{u + depth, v, u + depth + w, v + depth};
            case UP -> new float[]{u + depth + w, v + depth, u + depth + w * 2, v};
            case NORTH -> new float[]{u + depth, v + depth, u + depth + w, v + depth + h};
            case SOUTH -> new float[]{u + depth * 2 + w, v + depth, u + depth * 2 + w * 2, v + depth + h};
        };
        return new CuboidFace.UVs(rect[0] * 16 / model.getTextureWidth(), rect[1] * 16 / model.getTextureHeight(),
                rect[2] * 16 / model.getTextureWidth(), rect[3] * 16 / model.getTextureHeight());
    }

    private static @Nullable BakedQuad transform(BakedQuad source, Matrix4f pose) {
        Vector3fc[] positions = new Vector3fc[4];
        long[] uv = new long[4];
        boolean flip = pose.determinant3x3() < 0;
        for (int i = 0; i < 4; i++) {
            int index = flip ? (4 - i) % 4 : i;
            positions[i] = pose.transformPosition(source.position(index), new Vector3f());
            uv[i] = source.packedUV(index);
        }
        Vector3f normal = new Vector3f(positions[1]).sub(positions[0])
                .cross(new Vector3f(positions[2]).sub(positions[0]));
        if (normal.lengthSquared() < 1e-12f) return null;
        normal.normalize();
        Direction face = Direction.getApproximateNearest(normal.x, normal.y, normal.z);
        return new BakedQuad(positions[0], positions[1], positions[2], positions[3], uv[0], uv[1], uv[2], uv[3],
                face, source.materialInfo(), BakedNormals.of(BakedNormals.pack(normal)), source.bakedColors());
    }
}
