package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventGetStarBrightness;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SkyRenderer.class)
public class SkyBrightnessMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/attribute/EnvironmentAttributeProbe;getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;F)Ljava/lang/Object;"))
    private Object citadel$starBrightness(EnvironmentAttributeProbe probe, EnvironmentAttribute<?> attribute, float partial,
                                         Operation<Object> original, @Local(argsOnly = true) ClientLevel level) {
        Object value = original.call(probe, attribute, partial);
        if (attribute != EnvironmentAttributes.STAR_BRIGHTNESS || !(value instanceof Float brightness)) return value;
        var event = new EventGetStarBrightness(level, brightness, partial);
        NeoForge.EVENT_BUS.post(event);
        return event.getResult() == TriState.TRUE ? event.getBrightness() : value;
    }
}
