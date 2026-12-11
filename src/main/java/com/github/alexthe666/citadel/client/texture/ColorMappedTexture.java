package com.github.alexthe666.citadel.client.texture;

import com.github.alexthe666.citadel.Citadel;
import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.ResourceManager;
import java.io.IOException;

/** Reloadable palette texture; CPU image ownership passes to the native texture loader. */
public class ColorMappedTexture extends SimpleTexture {
    private static final MetadataSectionType<ColorsMetadataSection> COLORS = new MetadataSectionType<>("colors",
            Identifier.CODEC.fieldOf("color_ramp").xmap(ColorsMetadataSection::new, ColorsMetadataSection::colorRamp).codec());
    private final int[] colors;

    public ColorMappedTexture(Identifier location, int[] colors) {
        super(location);
        this.colors = colors.clone();
    }

    @Override
    public TextureContents loadContents(ResourceManager resources) throws IOException {
        TextureContents contents = super.loadContents(resources);
        try {
            var resource = resources.getResourceOrThrow(resourceId());
            var metadata = resource.metadata().getSection(COLORS);
            if (metadata.isPresent()) {
                try (var stream = resources.getResourceOrThrow(metadata.get().colorRamp()).open();
                     NativeImage ramp = NativeImage.read(stream)) {
                    processColorMap(contents.image(), ramp, colors);
                }
            }
            return contents;
        } catch (IOException | RuntimeException failure) {
            // The base image remains valid even if the optional authored palette is unavailable.
            Citadel.LOGGER.warn("Unable to apply color ramp for {}", resourceId(), failure);
            return contents;
        }
    }

    public static void processColorMap(NativeImage image, NativeImage ramp, int[] replacements) {
        Int2IntOpenHashMap indices = new Int2IntOpenHashMap(ramp.getHeight());
        indices.defaultReturnValue(-1);
        for (int y = 0; y < ramp.getHeight(); y++) indices.put(ramp.getPixel(0, y), y);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int source = image.getPixel(x, y);
                if ((source >>> 24) == 0) continue;
                int index = indices.get(source);
                if (index >= 0 && index < replacements.length)
                    image.setPixel(x, y, source & 0xff000000 | replacements[index] & 0x00ffffff);
            }
        }
    }
    private record ColorsMetadataSection(Identifier colorRamp) { }
}
