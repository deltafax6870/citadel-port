package com.github.alexthe666.citadel.client.port;
public interface FollowerSnapshotHolder {
    float citadel$partialTick();
    void citadel$partialTick(float partialTick);
    net.minecraft.client.model.EntityModel<?> citadel$mainModel();
    void citadel$mainModel(net.minecraft.client.model.EntityModel<?> model);
    CitadelFollowerSnapshot citadel$follower();
    void citadel$follower(CitadelFollowerSnapshot snapshot);
}
