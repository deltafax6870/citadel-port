package portchecks.citadel;

import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@Mod(value = "citadel_port_checks", dist = Dist.DEDICATED_SERVER)
public final class CitadelServerChecks {
    public CitadelServerChecks() { NeoForge.EVENT_BUS.addListener(CitadelServerChecks::started); }
    private static void started(ServerStartedEvent event) {
        try {
            if (Boolean.getBoolean("citadel.packagedCheck") && !com.github.alexthe666.citadel.Citadel.class.getProtectionDomain().getCodeSource().getLocation().getPath().endsWith(".jar"))
                throw new AssertionError("Packaged Citadel verification did not load the production JAR");
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("citadel:citadel_book")) != com.github.alexthe666.citadel.Citadel.CITADEL_BOOK.get())
                throw new AssertionError("Citadel item registration failed");
            CitadelRuntimeDataChecks.verify(event.getServer());
            verifyDiskPhase(event.getServer());
            Files.writeString(Path.of("citadel-checks.passed"), "Full Citadel mod initialized and created an isolated world\n");
            System.out.println("Full Citadel dedicated server initialized with native registrations and production mixins");
        } catch (Exception failure) { throw new RuntimeException(failure); }
        finally { event.getServer().execute(() -> event.getServer().halt(false)); }
    }
    private static void verifyDiskPhase(net.minecraft.server.MinecraftServer server) {
        String phase = System.getProperty("citadel.checkPhase", "initial");
        if (phase.equals("initial")) return;
        var level = server.overworld();
        var pos = new net.minecraft.core.BlockPos(2, 4, 2);
        if (phase.equals("write")) {
            level.setBlockAndUpdate(pos, com.github.alexthe666.citadel.Citadel.LECTERN.get().defaultBlockState());
            var lectern = (com.github.alexthe666.citadel.server.block.CitadelLecternBlockEntity)level.getBlockEntity(pos);
            var book = new net.minecraft.world.item.ItemStack(com.github.alexthe666.citadel.Citadel.CITADEL_BOOK.get());
            book.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Persistent Citadel fixture"));
            lectern.setBook(book);
            com.github.alexthe666.citadel.server.world.CitadelServerData.get(server).getOrCreateTickRateTracker().tickRateModifierList.add(
                    new com.github.alexthe666.citadel.server.tick.modifier.CelestialTickRateModifier(100000, 2));
            System.out.println("Citadel disk fixture: lectern book and world data prepared for real server shutdown/save");
        } else if (phase.equals("reopen")) {
            var lectern = (com.github.alexthe666.citadel.server.block.CitadelLecternBlockEntity)level.getBlockEntity(pos);
            if (lectern == null || !lectern.getBook().is(com.github.alexthe666.citadel.Citadel.CITADEL_BOOK.get())
                    || !lectern.getBook().getHoverName().getString().equals("Persistent Citadel fixture"))
                throw new AssertionError("Lectern book/components did not survive a real server restart");
            if (com.github.alexthe666.citadel.server.world.CitadelServerData.get(server).getOrCreateTickRateTracker().getCelestialMultiplier() != 2)
                throw new AssertionError("Native world saved-data file did not survive a real server restart");
            System.out.println("Citadel disk fixture: authored lectern book components and native saved data survived server restart");
        } else throw new IllegalArgumentException("Unknown fixture phase " + phase);
    }

}
