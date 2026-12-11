package com.github.alexthe666.citadel.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

/** Immutable component data can initialize before registry-bound item components are available. */
public record CustomRenderDisplay(ItemStackTemplate template, boolean shake, boolean bob, boolean spin, boolean zoom, float scale) {
    public static final CustomRenderDisplay DEFAULT = new CustomRenderDisplay(new ItemStackTemplate(Items.BARRIER), false, false, false, false, 1);
    public CustomRenderDisplay(ItemStack item, boolean shake, boolean bob, boolean spin, boolean zoom, float scale) {
        this(ItemStackTemplate.fromNonEmptyStack(item), shake, bob, spin, zoom, scale);
    }
    public ItemStack item() { return template.create(); }
    public static final Codec<CustomRenderDisplay> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.orElseGet(() -> new ItemStackTemplate(Items.BARRIER)).fieldOf("item").forGetter(CustomRenderDisplay::template),
            Codec.BOOL.optionalFieldOf("shake", false).forGetter(CustomRenderDisplay::shake),
            Codec.BOOL.optionalFieldOf("bob", false).forGetter(CustomRenderDisplay::bob),
            Codec.BOOL.optionalFieldOf("spin", false).forGetter(CustomRenderDisplay::spin),
            Codec.BOOL.optionalFieldOf("zoom", false).forGetter(CustomRenderDisplay::zoom),
            Codec.FLOAT.optionalFieldOf("scale", 1f).forGetter(CustomRenderDisplay::scale)
    ).apply(instance, CustomRenderDisplay::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CustomRenderDisplay> STREAM_CODEC = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC, CustomRenderDisplay::template,
            ByteBufCodecs.BOOL, CustomRenderDisplay::shake,
            ByteBufCodecs.BOOL, CustomRenderDisplay::bob,
            ByteBufCodecs.BOOL, CustomRenderDisplay::spin,
            ByteBufCodecs.BOOL, CustomRenderDisplay::zoom,
            ByteBufCodecs.FLOAT, CustomRenderDisplay::scale, CustomRenderDisplay::new);
}
