package com.github.alexthe666.citadel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Item geometry is now provided by the registered data-driven model codec. */
public class CitadelItemRenderProperties implements IClientItemExtensions {
    public ItemModel getCustomRenderer() {
        return Minecraft.getInstance().getModelManager().getItemModel(Identifier.parse("citadel:fancy_item"));
    }
}
