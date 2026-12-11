package portchecks.citadel;

import com.github.alexthe666.citadel.client.texture.ColorMappedTexture;
import com.github.alexthe666.citadel.client.texture.VideoFrameTexture;

import com.mojang.blaze3d.platform.NativeImage;
import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;

/** Matched native-image microbenchmark; original linear search vs optimized lookup. */
public final class CitadelPaletteBenchmark {
    private static void original(NativeImage image, NativeImage ramp, int[] replacements) {
        int[] from = new int[ramp.getHeight()];
        for (int k = 0; k < from.length; k++) from[k] = ramp.getPixel(0,k);
        for (int x = 0; x < image.getWidth(); x++) for (int y = 0; y < image.getHeight(); y++) {
            int source = image.getPixel(x,y);
            if ((source >>> 24) == 0) continue;
            int index = -1;
            for (int k = 0; k < from.length; k++) if (source == from[k]) index = k;
            if (index >= 0 && index < replacements.length) image.setPixel(x,y, source & 0xff000000 | replacements[index] & 0xffffff);
        }
    }
    private static void fill(NativeImage image, int[] palette) {
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++)
            image.setPixel(x,y,palette[(x * 13 + y * 7) % palette.length]);
    }
    public static void run() {
        int[] palette = new int[64], replacements = new int[64];
        for (int k = 0; k < 64; k++) {palette[k] = 0x80000000 | k * 1777; replacements[k] = 0x112233 + k * 337;}
        var bean = (ThreadMXBean)ManagementFactory.getThreadMXBean();
        boolean allocations = bean.isThreadAllocatedMemorySupported();
        if (allocations && !bean.isThreadAllocatedMemoryEnabled()) bean.setThreadAllocatedMemoryEnabled(true);
        long thread = Thread.currentThread().threadId();
        StringBuilder csv = new StringBuilder("variant,sample,width,height,ramp_entries,elapsed_ns,allocated_bytes\n");
        try (NativeImage baseline = new NativeImage(256,256,true); NativeImage optimized = new NativeImage(256,256,true); NativeImage ramp = new NativeImage(1,64,true)) {
            for (int k = 0; k < 64; k++) ramp.setPixel(0,k,palette[k]);
            fill(baseline,palette); fill(optimized,palette);
            original(baseline,ramp,replacements); ColorMappedTexture.processColorMap(optimized,ramp,replacements);
            for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++)
                if (baseline.getPixel(x,y) != optimized.getPixel(x,y)) throw new AssertionError("Palette benchmark outputs differ");
            for (int sample = -20; sample < 30; sample++) for (int order = 0; order < 2; order++) {
                boolean fast = ((sample + order) & 1) != 0;
                NativeImage image = fast ? optimized : baseline;
                fill(image,palette);
                long before = allocations ? bean.getThreadAllocatedBytes(thread) : -1;
                long start = System.nanoTime();
                if (fast) ColorMappedTexture.processColorMap(image,ramp,replacements); else original(image,ramp,replacements);
                long elapsed = System.nanoTime() - start;
                long allocated = allocations ? bean.getThreadAllocatedBytes(thread) - before : -1;
                if (sample >= 0) csv.append(fast ? "optimized" : "original").append(',').append(sample).append(",256,256,64,").append(elapsed).append(',').append(allocated).append('\n');
            }
        }
        try { Files.writeString(Path.of("citadel-palette-benchmark.csv"), csv); }
        catch (Exception failure) {throw new RuntimeException(failure);}
        System.out.println("Citadel palette benchmark: exact 65536-pixel equivalence; 20 warmup and 30 alternating-order samples per variant recorded");
    }
}
