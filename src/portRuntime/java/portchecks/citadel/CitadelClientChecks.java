package portchecks.citadel;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@Mod(value = "citadel_port_checks", dist = Dist.CLIENT)
public final class CitadelClientChecks {
    private boolean requested, done;
    private int ticks, worldTicks;
    private CitadelPreviewScreen preview;
    private boolean recipeReceived, screenshotRequested;
    private volatile boolean screenshotSaved;
    public CitadelClientChecks() { NeoForge.EVENT_BUS.addListener(this::tick); }
    private void tick(ClientTickEvent.Post event) {
        if (done) return;
        var client = Minecraft.getInstance();
        if (++ticks > 2400) throw new AssertionError("Citadel client fixture timed out before completing");
        if (!requested) {
            if (!(client.screen instanceof TitleScreen) || client.getOverlay() != null) return;
            if (Boolean.getBoolean("citadel.packagedCheck") && !com.github.alexthe666.citadel.Citadel.class.getProtectionDomain().getCodeSource().getLocation().getPath().endsWith(".jar"))
                throw new AssertionError("Production Citadel JAR was not loaded");
            requested = true;
            var pipeline = com.github.alexthe666.citadel.client.shader.CitadelInternalShaders.getRenderTypeRainbowAura();
            if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(pipeline).isValid())
                throw new AssertionError("Native Citadel rainbow shader did not compile");
            CitadelTextureRuntimeChecks.verify();
            CitadelPaletteBenchmark.run();
            System.out.println("Full Citadel title screen and native rainbow pipeline initialized");
            var settings = new net.minecraft.world.level.LevelSettings("Citadel isolated validation", net.minecraft.world.level.GameType.CREATIVE,
                    new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL, false, false),
                    true, net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel("citadel-validation-" + System.currentTimeMillis(), settings,
                    new net.minecraft.world.level.levelgen.WorldOptions(12345L, false, false),
                    net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions, client.screen);
            return;
        }
        if (client.level == null || client.player == null || client.getOverlay() != null) return;
        worldTicks++;
        var recipe = com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.get(net.minecraft.resources.Identifier.parse("minecraft:oak_planks"));
        if (recipe != null) {
            if (recipe.results().stream().noneMatch(stack -> stack.is(net.minecraft.world.item.Items.OAK_PLANKS) && stack.getCount() == 4))
                throw new AssertionError("Native guide request returned incorrect recipe output");
            recipeReceived = true;
        }
        if (preview == null && worldTicks > 10) { preview = new CitadelPreviewScreen(); client.setScreen(preview); }
        if (recipeReceived && preview != null && preview.frames >= 30 && !screenshotRequested) {
            screenshotRequested = true;
            net.minecraft.client.Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
                try (image) { image.writeToFile(Path.of("citadel-preview.png")); screenshotSaved = true; }
                catch (Exception failure) { throw new RuntimeException(failure); }
            });
        }
        if (worldTicks >= 80 && recipeReceived && preview.frames >= 30 && screenshotSaved) {
            System.out.println("Native guide request/reply and " + preview.frames + " authored model/item preview frames passed");
            done = true;
            try {
                Files.writeString(Path.of("citadel-client-checks.passed"), "Full Citadel rendered a real isolated integrated world\n");
                System.out.println("Full Citadel client and integrated world startup checks passed");
            } catch (Exception failure) { throw new RuntimeException(failure); }
            finally { client.stop(); }
        }
    }
}
