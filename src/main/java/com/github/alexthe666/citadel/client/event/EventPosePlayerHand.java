package com.github.alexthe666.citadel.client.event;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.minecraft.util.TriState;

public class EventPosePlayerHand extends Event {
    private net.minecraft.client.renderer.entity.state.HumanoidRenderState renderState;
    private HumanoidModel model;
    private boolean left;
    private TriState result = TriState.DEFAULT;

    public EventPosePlayerHand(net.minecraft.client.renderer.entity.state.HumanoidRenderState state, HumanoidModel model, boolean left) {
        this.renderState = state;
        this.model = model;
        this.left = left;
    }

    public net.minecraft.client.renderer.entity.state.HumanoidRenderState getRenderState() {
        return renderState;
    }

    public HumanoidModel getModel() {
        return model;
    }

    public boolean isLeftHand() {
        return left;
    }

    public void setResult(TriState result) {
        this.result = result;
    }

    public TriState getResult() {
        return result;
    }
}
