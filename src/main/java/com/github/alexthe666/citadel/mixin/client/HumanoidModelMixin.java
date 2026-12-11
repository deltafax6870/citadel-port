package com.github.alexthe666.citadel.mixin.client;

import com.github.alexthe666.citadel.client.event.EventPosePlayerHand;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    private void citadel$rightArm(HumanoidRenderState state, CallbackInfo callback) { pose(state, false, callback); }
    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    private void citadel$leftArm(HumanoidRenderState state, CallbackInfo callback) { pose(state, true, callback); }
    private void pose(HumanoidRenderState state, boolean left, CallbackInfo callback) {
        var event = new EventPosePlayerHand(state, (HumanoidModel<?>)(Object)this, left);
        NeoForge.EVENT_BUS.post(event);
        if (event.getResult() == TriState.TRUE) callback.cancel();
    }
}
