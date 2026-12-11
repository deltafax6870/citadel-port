package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventGetFluidRenderType;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shared native model lookup preserves the layer event for vanilla and compatible alternate meshers. */
@Mixin(FluidStateModelSet.class)
public class ItemBlockRenderTypesMixin {
    @ModifyReturnValue(method = "get", at = @At("RETURN"))
    private FluidModel citadel$fluidLayer(FluidModel model, @Local(argsOnly = true) FluidState state) {
        var event = new EventGetFluidRenderType(state, model.layer());
        NeoForge.EVENT_BUS.post(event);
        return event.getResult() == TriState.TRUE && event.getRenderType() != model.layer()
                ? new FluidModel(event.getRenderType(), model.stillMaterial(), model.flowingMaterial(), model.overlayMaterial(),
                        model.fluidTintSource(), model.customRenderer()) : model;
    }
}
