package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventRenderSplashText;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SplashRenderer.class)
public class SplashRendererMixin {
    @Shadow @Final @Mutable private Component splash;
    @Unique private int citadel$textColor = -1;
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/network/chat/Component;)V"))
    private void citadel$splash(ActiveTextCollector collector, TextAlignment alignment, int x, int y,
            ActiveTextCollector.Parameters parameters, Component text, Operation<Void> original,
            @Local(argsOnly = true) GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        try {
            float delta = Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
            var event = new EventRenderSplashText.Pre(text.getString(), graphics, delta, 0xffffff);
            NeoForge.EVENT_BUS.post(event);
            if (event.getResult() == TriState.TRUE) {
                splash = Component.literal(event.getSplashText());
                text = splash;
                citadel$textColor = event.getSplashTextColor();
                x = -Minecraft.getInstance().font.width(text) / 2;
            }
            if (citadel$textColor != -1) {
                text = text.copy().withStyle(style -> style.withColor(citadel$textColor & 0xffffff));
                int customAlpha = citadel$textColor >>> 24;
                if (customAlpha != 0) parameters = parameters.withOpacity(parameters.opacity() * customAlpha / 255f);
            }
            original.call(collector, alignment, x, y, parameters, text);
            NeoForge.EVENT_BUS.post(new EventRenderSplashText.Post(text.getString(), graphics, delta));
        } finally { graphics.pose().popMatrix(); }
    }
}
