package com.github.alexthe666.citadel.mixin.client;
import com.github.alexthe666.citadel.client.port.CitadelFollowerSnapshot;
import com.github.alexthe666.citadel.client.port.FollowerSnapshotHolder;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
@Mixin(EntityRenderState.class)
public class FollowerSnapshotMixin implements FollowerSnapshotHolder {
    @Unique private CitadelFollowerSnapshot citadel$follower;
    @Unique private float citadel$partialTick;
    @Unique private net.minecraft.client.model.EntityModel<?> citadel$mainModel;
    @Override public float citadel$partialTick() { return citadel$partialTick; }
    @Override public void citadel$partialTick(float value) { citadel$partialTick = value; }
    @Override public net.minecraft.client.model.EntityModel<?> citadel$mainModel() { return citadel$mainModel; }
    @Override public void citadel$mainModel(net.minecraft.client.model.EntityModel<?> value) { citadel$mainModel = value; }
    @Override public CitadelFollowerSnapshot citadel$follower() { return citadel$follower; }
    @Override public void citadel$follower(CitadelFollowerSnapshot snapshot) { citadel$follower = snapshot; }
}
