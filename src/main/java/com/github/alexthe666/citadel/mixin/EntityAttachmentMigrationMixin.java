package com.github.alexthe666.citadel.mixin;

import com.github.alexthe666.citadel.Citadel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs after native attachment loading, so an old tag cannot overwrite newer attachment data. */
@Mixin(Entity.class)
public class EntityAttachmentMigrationMixin {
    @Inject(method = "load", at = @At("TAIL"))
    private void citadel$migrateTag(ValueInput input, CallbackInfo callback) {
        if (!((Object)this instanceof LivingEntity living) || living.hasData(Citadel.ENTITY_DATA)) return;
        input.read("CitadelData", CompoundTag.CODEC).filter(tag -> !tag.isEmpty())
                .ifPresent(tag -> living.setData(Citadel.ENTITY_DATA, tag.copy()));
    }
}
