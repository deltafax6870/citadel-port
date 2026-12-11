package com.github.alexthe666.citadel.mixin;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.server.entity.ICitadelDataEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Citadel's public tag API is backed by native lazy, persistent, synchronized attachments. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements ICitadelDataEntity {
    @Override public CompoundTag getCitadelEntityData() {
        return ((LivingEntity)(Object)this).getData(Citadel.ENTITY_DATA);
    }
    @Override public void setCitadelEntityData(CompoundTag tag) {
        ((LivingEntity)(Object)this).setData(Citadel.ENTITY_DATA, tag.copy());
    }
}
