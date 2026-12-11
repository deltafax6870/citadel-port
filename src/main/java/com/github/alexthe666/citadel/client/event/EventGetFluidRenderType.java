package com.github.alexthe666.citadel.client.event;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.Event;
import net.minecraft.util.TriState;

public class EventGetFluidRenderType extends Event {
    private FluidState fluidState;
    private ChunkSectionLayer renderType;
    private TriState result = TriState.DEFAULT;

    public EventGetFluidRenderType(FluidState fluidState, ChunkSectionLayer renderType) {
        this.fluidState = fluidState;
        this.renderType = renderType;
    }

    public FluidState getFluidState() {
        return fluidState;
    }

    public ChunkSectionLayer getRenderType() {
        return renderType;
    }

    public void setRenderType(ChunkSectionLayer renderType) {
        this.renderType = renderType;
    }

    public void setResult(TriState result) {
        this.result = result;
    }

    public TriState getResult() {
        return result;
    }
}
