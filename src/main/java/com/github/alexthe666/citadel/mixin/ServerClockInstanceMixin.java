package com.github.alexthe666.citadel.mixin;

import com.github.alexthe666.citadel.server.tick.ServerTickRateTracker;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Applies transient celestial scaling to clock ticks and packets, preserving the saved base rate. */
@Mixin(targets = "net.minecraft.world.clock.ServerClockManager$ClockInstance")
public class ServerClockInstanceMixin {
    @ModifyExpressionValue(method = {"tick(Z)V", "packNetworkState"}, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/world/clock/ServerClockManager$ClockInstance;rate:F"))
    private float citadel$effectiveClockRate(float baseRate) {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null || server.overworld() == null ? baseRate
                : baseRate * ServerTickRateTracker.getForServer(server).getCelestialMultiplier();
    }
}
