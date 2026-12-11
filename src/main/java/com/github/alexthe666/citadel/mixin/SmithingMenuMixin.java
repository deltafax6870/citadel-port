package com.github.alexthe666.citadel.mixin;

import com.github.alexthe666.citadel.server.item.CitadelRecipes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.LinkedHashMap;

/** Custom smithing recipes join native reload, matching, placement properties and client displays. */
@Mixin(RecipeManager.class)
public class SmithingMenuMixin {
    @ModifyReturnValue(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/world/item/crafting/RecipeMap;", at = @At("RETURN"))
    private RecipeMap citadel$customSmithing(RecipeMap original) {
        if (CitadelRecipes.getSmithingRecipes().isEmpty()) return original;
        var recipes = new LinkedHashMap<ResourceKey<Recipe<?>>, RecipeHolder<?>>();
        for (var recipe : original.values()) recipes.put(recipe.id(), recipe);
        for (var recipe : CitadelRecipes.getSmithingRecipes()) recipes.putIfAbsent(recipe.id(), recipe);
        return RecipeMap.create(recipes.values());
    }
}
