package com.github.alexthe666.citadel.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;
import io.netty.handler.codec.DecoderException;

/** Resolved item choices avoid sending unknown server-only recipe serializers to a client. */
public record GuideRecipePreview(List<List<ItemStack>> slots, List<ItemStack> results, int columns,
                                  Optional<RecipeHolder<?>> special) {
    private static final int MAX_SLOTS = 81, MAX_CHOICES = 4096;
    public GuideRecipePreview {
        slots = slots.stream().map(List::copyOf).toList();
        results = List.copyOf(results);
        if (slots.size() > MAX_SLOTS || results.size() > MAX_CHOICES || columns < 1 || columns > 9
                || slots.stream().anyMatch(slot -> slot.size() > MAX_CHOICES))
            throw new IllegalArgumentException("Guide recipe presentation exceeds supported limits");
    }
    public static GuideRecipePreview create(RecipeHolder<?> holder, Level level, Set<Identifier> clientSerializers) {
        Recipe<?> recipe = holder.value();
        var context = SlotDisplayContext.fromLevel(level);
        List<List<ItemStack>> slots = new ArrayList<>();
        var placement = recipe.placementInfo();
        if (recipe instanceof SpecialRecipeInGuideBook guide) {
            for (var ingredient : guide.getDisplayIngredients()) slots.add(ingredient.display().resolveForStacks(context));
        } else {
            for (int index : placement.slotsToIngredientIndex())
                slots.add(index < 0 ? List.of() : placement.ingredients().get(index).display().resolveForStacks(context));
        }
        List<ItemStack> results = new ArrayList<>();
        if (recipe instanceof SpecialRecipeInGuideBook guide) {
            NonNullList<ItemStack> chosen = NonNullList.create();
            for (var slot : slots) chosen.add(slot.isEmpty() ? ItemStack.EMPTY : slot.getFirst());
            var output = guide.getDisplayResultFor(chosen);
            if (!output.isEmpty()) results.add(output);
        } else if (!recipe.display().isEmpty()) results.addAll(recipe.display().getFirst().result().resolveForStacks(context));
        Identifier serializer = BuiltInRegistries.RECIPE_SERIALIZER.getKey(recipe.getSerializer());
        boolean shared = serializer.getNamespace().equals("minecraft") || clientSerializers.contains(serializer);
        return new GuideRecipePreview(slots, results, recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3,
                recipe instanceof SpecialRecipeInGuideBook && shared ? Optional.of(holder) : Optional.empty());
    }
    public static final StreamCodec<RegistryFriendlyByteBuf, GuideRecipePreview> STREAM_CODEC = StreamCodec.of(
            (buffer, value) -> value.write(buffer), GuideRecipePreview::read);
    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(columns);
        buffer.writeVarInt(slots.size());
        for (var slot : slots) writeStacks(buffer, slot);
        writeStacks(buffer, results);
        buffer.writeBoolean(special.isPresent());
        special.ifPresent(recipe -> RecipeHolder.STREAM_CODEC.encode(buffer, recipe));
    }
    private static GuideRecipePreview read(RegistryFriendlyByteBuf buffer) {
        int columns = count(buffer, 9);
        int size = count(buffer, MAX_SLOTS);
        List<List<ItemStack>> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) slots.add(readStacks(buffer));
        var results = readStacks(buffer);
        Optional<RecipeHolder<?>> special = buffer.readBoolean() ? Optional.of(RecipeHolder.STREAM_CODEC.decode(buffer)) : Optional.empty();
        return new GuideRecipePreview(slots, results, columns, special);
    }
    private static int count(RegistryFriendlyByteBuf buffer, int max) {
        int value = buffer.readVarInt();
        if (value < 0 || value > max) throw new DecoderException("Invalid guide recipe count");
        return value;
    }
    private static void writeStacks(RegistryFriendlyByteBuf buffer, List<ItemStack> values) {
        buffer.writeVarInt(values.size());
        for (var stack : values) ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
    }
    private static List<ItemStack> readStacks(RegistryFriendlyByteBuf buffer) {
        int size = count(buffer, MAX_CHOICES);
        List<ItemStack> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) result.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
        return result;
    }
}
