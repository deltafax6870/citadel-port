package com.github.alexthe666.citadel.client.gui;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.client.gui.data.*;
import com.github.alexthe666.citadel.client.model.TabulaModel;
import com.github.alexthe666.citadel.client.model.TabulaModelHandler;
import com.github.alexthe666.citadel.recipe.SpecialRecipeInGuideBook;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Axis;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.structures.SnbtToNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.apache.commons.io.IOUtils;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public abstract class GuiBasicBook extends Screen {

    private static final Identifier BOOK_PAGE_TEXTURE = Identifier.parse("citadel:textures/gui/book/book_pages.png");
    private static final Identifier BOOK_BINDING_TEXTURE = Identifier.parse("citadel:textures/gui/book/book_binding.png");
    private static final Identifier BOOK_WIDGET_TEXTURE = Identifier.parse("citadel:textures/gui/book/widgets.png");
    private static final Identifier BOOK_BUTTONS_TEXTURE = Identifier.parse("citadel:textures/gui/book/link_buttons.png");
    protected final List<LineData> lines = new ArrayList<>();
    protected final List<LinkData> links = new ArrayList<>();
    protected final List<ItemRenderData> itemRenders = new ArrayList<>();
    protected final List<RecipeData> recipes = new ArrayList<>();
    protected final List<TabulaRenderData> tabulaRenders = new ArrayList<>();
    protected final List<EntityRenderData> entityRenders = new ArrayList<>();
    protected final List<EntityLinkData> entityLinks = new ArrayList<>();
    protected final List<ImageData> images = new ArrayList<>();
    protected final List<Whitespace> yIndexesToSkip = new ArrayList<>();
    private final Map<Identifier, TabulaModel> renderedTabulaModels = new HashMap<>();
    private final Map<EntityType<?>, Entity> renderedEntities = new HashMap<>();
    protected ItemStack bookStack;
    protected int xSize = 390;
    protected int ySize = 320;
    protected int currentPageCounter = 0;
    protected int maxPagesFromPrinting = 0;
    protected int linesFromJSON = 0;
    protected int linesFromPrinting = 0;
    protected Identifier prevPageJSON;
    protected Identifier currentPageJSON;
    protected Identifier currentPageText = null;
    protected BookPageButton buttonNextPage;
    protected BookPageButton buttonPreviousPage;
    protected BookPage internalPage = null;
    protected Component writtenTitle = Component.empty();
    protected int preservedPageIndex = 0;
    protected Component entityTooltip;
    private int mouseX;
    private int mouseY;

    public GuiBasicBook(ItemStack bookStack, Component title) {
        super(title);
        this.bookStack = bookStack;
        this.currentPageJSON = getRootPage();
    }

    public static void drawTabulaModelOnScreen(GuiGraphicsExtractor guiGraphics, TabulaModel model, Identifier tex, int posX, int posY, float scale, boolean follow, double xRot, double yRot, double zRot, float mouseX, float mouseY) {
        float yaw = follow ? (float)Math.atan(mouseX / 40.0F) * 40 : 0;
        float pitch = follow ? (float)Math.atan(mouseY / 40.0F) * 20 : 0;
        Quaternionf rotation = new Quaternionf().rotateX((float)Math.toRadians(pitch))
                .rotateY((float)Math.toRadians(follow ? 180 + yaw : 0))
                .rotateX((float)Math.toRadians(-xRot)).rotateY((float)Math.toRadians(yRot)).rotateZ((float)Math.toRadians(zRot));
        int radius = Math.max(16, (int)Math.ceil(scale * 3));
        guiGraphics.submitPictureInPictureRenderState(new com.github.alexthe666.citadel.client.port.TabulaPreviewState(
                model, tex, rotation, posX - radius, posY - radius, posX + radius, posY + radius,
                scale, new org.joml.Matrix3x2f(guiGraphics.pose()), guiGraphics.peekScissorStack()));
    }

    public void drawEntityOnScreen(GuiGraphicsExtractor guiGraphics, MultiBufferSource bufferSource, int posX, int posY, float zOff, float scale, boolean follow, double xRot, double yRot, double zRot, float mouseX, float mouseY, Entity entity) {
        float yaw = follow ? (float)Math.atan((posX - mouseX) / 40.0) * 20 : 0;
        float pitch = follow ? (float)Math.atan((posY - mouseY) / 40.0) * 20 : 0;
        Quaternionf rotation = new Quaternionf().rotateZ((float)Math.PI)
                .rotateX((float)Math.toRadians(pitch - xRot))
                .rotateY((float)Math.toRadians(yRot)).rotateZ((float)Math.toRadians(zRot));
        com.github.alexthe666.citadel.client.port.CitadelGuiEntity.draw(guiGraphics, entity, posX, posY,
                scale, rotation, yaw, pitch);
    }

    protected void init() {
        super.init();
        playBookOpeningSound();
        addNextPreviousButtons();
        addLinkButtons();
    }

    private void addNextPreviousButtons() {
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize + 128) / 2;
        this.buttonPreviousPage = this.addRenderableWidget(new BookPageButton(this, k + 10, l + 180, false, (p_214208_1_) -> this.onSwitchPage(false), true));
        this.buttonNextPage = this.addRenderableWidget(new BookPageButton(this, k + 365, l + 180, true, (p_214205_1_) -> this.onSwitchPage(true), true));
    }

    private void addLinkButtons() {
        this.renderables.clear();
        this.clearWidgets();
        addNextPreviousButtons();
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize + 128) / 2;

        for (LinkData linkData : links) {
            if (linkData.page() == this.currentPageCounter) {
                int maxLength = Math.max(100, Minecraft.getInstance().font.width(linkData.titleText()) + 20);
                yIndexesToSkip.add(new Whitespace(linkData.page(), linkData.x() - maxLength / 2, linkData.y(), 100, 20));
                this.addRenderableWidget(new LinkButton(this, k + linkData.x() - maxLength / 2, l + linkData.y(), maxLength, 20, linkData.titleText(), linkData.displayItem(), (p_213021_1_) -> {
                    prevPageJSON = this.currentPageJSON;
                    currentPageJSON = getTextFileDirectory().withSuffix(linkData.linkedPage());
                    preservedPageIndex = this.currentPageCounter;
                    currentPageCounter = 0;
                    addNextPreviousButtons();
                }));
            }
            if (linkData.page() > this.maxPagesFromPrinting) {
                this.maxPagesFromPrinting = linkData.page();
            }
        }

        for (EntityLinkData linkData : entityLinks) {
            if (linkData.page() == this.currentPageCounter) {
                yIndexesToSkip.add(new Whitespace(linkData.page(), linkData.x() - 12, linkData.y(), 100, 20));
                this.addRenderableWidget(new EntityLinkButton(this, linkData, k, l, (p_213021_1_) -> {
                    prevPageJSON = this.currentPageJSON;
                    currentPageJSON = getTextFileDirectory().withSuffix(linkData.linkedPage());
                    preservedPageIndex = this.currentPageCounter;
                    currentPageCounter = 0;
                    addNextPreviousButtons();
                }));
            }
            if (linkData.page() > this.maxPagesFromPrinting) {
                this.maxPagesFromPrinting = linkData.page();
            }
        }
    }

    private void onSwitchPage(boolean next) {
        if (next) {
            if (currentPageCounter < maxPagesFromPrinting) {
                currentPageCounter++;
            }
        } else {
            if (currentPageCounter > 0) {
                currentPageCounter--;
            } else {
                if (this.internalPage != null && this.internalPage.parent().isPresent()) {
                    prevPageJSON = this.currentPageJSON;
                    currentPageJSON = getTextFileDirectory().withSuffix(this.internalPage.parent().orElseThrow());
                    currentPageCounter = preservedPageIndex;
                    preservedPageIndex = 0;
                }
            }
        }
        refreshSpacing();
    }

    /**
     * Override to disable the blur effect that was added in Minecraft 1.21
     * Without this override, the screen content appears blurry
     */
    @Override
    protected void extractBlurredBackground(GuiGraphicsExtractor graphics) {
        // Do nothing - this prevents the blur effect from being applied
    }

    /**
     * Override to disable the menu background that was added in Minecraft 1.21
     * Without this override, the book appears darker due to the overlay
     */
    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor guiGraphics) {
        // Do nothing - this prevents the dark menu background from being rendered
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int x, int y, float partialTicks) {
        this.mouseX = x;
        this.mouseY = y;
        int bindingColor = getBindingColor();
        int bindingR = bindingColor >> 16 & 255;
        int bindingG = bindingColor >> 8 & 255;
        int bindingB = bindingColor & 255;
        this.extractBackground(guiGraphics, x, y, partialTicks);
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize + 128) / 2;
        BookBlit.blitWithColor(guiGraphics, getBookBindingTexture(), k, l, 0, 0, xSize, ySize, xSize, ySize, bindingR, bindingG, bindingB, 255);
        BookBlit.blitWithColor(guiGraphics, getBookPageTexture(), k, l, 0, 0, xSize, ySize, xSize, ySize, 255, 255, 255, 255);
        if (internalPage == null || currentPageJSON != prevPageJSON || prevPageJSON == null) {
            internalPage = generatePage(currentPageJSON);
            if (internalPage != null) {
                refreshSpacing();
            }
        }
        if (internalPage != null) {
            writePageText(guiGraphics, x, y);
        }
        super.extractRenderState(guiGraphics, x, y, partialTicks);
        prevPageJSON = currentPageJSON;
        if (internalPage != null) {
            guiGraphics.pose().pushMatrix();
            renderOtherWidgets(guiGraphics, x, y, internalPage);
            guiGraphics.pose().popMatrix();
        }
        if (this.entityTooltip != null) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(0, 0);
            guiGraphics.setTooltipForNextFrame(font, Minecraft.getInstance().font.split(entityTooltip, Math.max(this.width / 2 - 43, 170)), x, y);
            entityTooltip = null;
            guiGraphics.pose().popMatrix();
        }
    }

    private void refreshSpacing() {
        if (internalPage != null) {
            String lang = Minecraft.getInstance().getLanguageManager().getSelected().toLowerCase();
            currentPageText = Identifier.parse(getTextFileDirectory() + lang + "/" + internalPage.textFileToReadFrom());
            boolean invalid = false;
            try {
                //test if it exists. if no exception, then the language is supported
                InputStream is = Minecraft.getInstance().getResourceManager().open(currentPageText);
                is.close();
            } catch (Exception e) {
                invalid = true;
                Citadel.LOGGER.warn("Could not find language file for translation, defaulting to english");
                currentPageText = Identifier.parse(getTextFileDirectory() + "en_us/" + internalPage.textFileToReadFrom());
            }

            readInPageWidgets(internalPage);
            addWidgetSpacing();
            addLinkButtons();
            readInPageText(currentPageText);
        }
    }

    private com.github.alexthe666.citadel.recipe.GuideRecipePreview getRecipeByName(Identifier id) {
        return com.github.alexthe666.citadel.client.port.GuideRecipeClientCache.get(id);
    }

    private void addWidgetSpacing() {
        yIndexesToSkip.clear();
        for (ItemRenderData itemRenderData : itemRenders) {
            yIndexesToSkip.add(new Whitespace(itemRenderData.page(), itemRenderData.x(), itemRenderData.y(), (int) (itemRenderData.scale() * 17), (int) (itemRenderData.scale() * 15)));

        }
        for (RecipeData recipeData : recipes) {
            var recipe = getRecipeByName(recipeData.recipe());
            yIndexesToSkip.add(new Whitespace(recipeData.page(), recipeData.x(), recipeData.y() - (int) (recipeData.scale() * 15), (int) (recipeData.scale() * 35), (int) (recipeData.scale() * 60), true));
        }
        for (ImageData imageData : images) {
            if (imageData != null) {
                yIndexesToSkip.add(new Whitespace(imageData.page(), imageData.x(), imageData.y(), (int) (imageData.scale() * imageData.width()), (int) (imageData.scale() * imageData.height() * 0.8F)));
            }
        }
        if (!writtenTitle.getString().isEmpty()) {
            yIndexesToSkip.add(new Whitespace(0, 20, 5, 70, 15));
        }
    }

    private void renderOtherWidgets(GuiGraphicsExtractor guiGraphics, int x, int y, BookPage page) {
        int color = getBindingColor();
        int r = (color & 0xFF0000) >> 16;
        int g = (color & 0xFF00) >> 8;
        int b = (color & 0xFF);

        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize + 128) / 2;

        for (ImageData imageData : images) {
            if (imageData.page() == this.currentPageCounter) {
                Identifier tex = imageData.texture();
                // yIndexesToSkip.put(imageData.getPage(), new Whitespace(imageData.getX(), imageData.getY(),(int) (imageData.getScale() * imageData.getWidth()), (int) (imageData.getScale() * imageData.getHeight() * 0.8F)));
                float scale = (float) imageData.scale();
                guiGraphics.pose().pushMatrix();
                guiGraphics.pose().translate(k + imageData.x(), l + imageData.y());
                guiGraphics.pose().scale(scale, scale);
                guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, 0, 0, imageData.u(), imageData.v(), imageData.width(), imageData.height(), 256, 256);
                guiGraphics.pose().popMatrix();
            }
        }
        for (RecipeData recipeData : recipes) {
            if (recipeData.page() == this.currentPageCounter) {
                guiGraphics.pose().pushMatrix();
                guiGraphics.pose().translate(k + recipeData.x(), l + recipeData.y());
                float scale = (float) recipeData.scale();
                guiGraphics.pose().scale(scale, scale);
                guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, getBookWidgetTexture(), 0, 0, 0, 88, 116, 53, 256, 256);
                guiGraphics.pose().popMatrix();
            }
        }

        for (TabulaRenderData tabulaRenderData : tabulaRenders) {
            if (tabulaRenderData.page() == this.currentPageCounter) {
                TabulaModel model = null;
                Identifier texture = tabulaRenderData.texture();
                if (renderedTabulaModels.get(tabulaRenderData.model()) != null) {
                    model = renderedTabulaModels.get(tabulaRenderData.model());
                } else {
                    try {
                        model = new TabulaModel(TabulaModelHandler.INSTANCE.loadTabulaModel("/assets/" + tabulaRenderData.model().getNamespace() + "/" + tabulaRenderData.model().getPath()));
                    } catch (Exception e) {
                        Citadel.LOGGER.warn("Could not load in tabula model for book at {}", tabulaRenderData.model());
                    }
                    renderedTabulaModels.put(tabulaRenderData.model(), model);
                }

                if (model != null && texture != null) {
                    float scale = (float) tabulaRenderData.scale();
                    drawTabulaModelOnScreen(guiGraphics, model, texture, k + tabulaRenderData.x(), l + tabulaRenderData.y(), 30 * scale, tabulaRenderData.followCursor(), tabulaRenderData.rotX(), tabulaRenderData.rotY(), tabulaRenderData.rotZ(), mouseX, mouseY);
                }
            }
        }
        for (EntityRenderData data : entityRenders) {
            if (data.page() == this.currentPageCounter) {
                Entity model;
                try {
                    model = renderedEntities.computeIfAbsent(data.entity(), entityType -> {
                        Entity entity = entityType.create(Minecraft.getInstance().level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
                        if (data.entityData().isPresent()) {
                            try {
                                CompoundTag tag = NbtUtils.snbtToStructure(data.entityData().orElseThrow());
                                entity.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, Minecraft.getInstance().level.registryAccess(), tag));
                            } catch (CommandSyntaxException e) {
                                e.printStackTrace();
                            }
                        }

                        return entity;
                    });
                } catch (Exception e) {
                    Citadel.LOGGER.warn("Failed to create entity '{}' for book rendering, skipping.", data.entity(), e);
                    continue;
                }
                if (model != null) {
                    float scale = (float) data.scale();
                    model.tickCount = Minecraft.getInstance().player.tickCount;
                    drawEntityOnScreen(guiGraphics, Minecraft.getInstance().renderBuffers().bufferSource(), k + data.x(), l + data.y(), 1050F, 30 * scale, data.followCursor(), data.rotX(), data.rotY(), data.rotZ(), mouseX, mouseY, model);
                }
            }
        }
        for (RecipeData recipeData : recipes) {
            if (recipeData.page() == this.currentPageCounter) {
                var recipe = getRecipeByName(recipeData.recipe());
                if (recipe != null) {
                    renderRecipe(guiGraphics, recipe, recipeData, k, l);
                }
            }
        }
        for (ItemRenderData itemRenderData : itemRenders) {
            if (itemRenderData.page() == this.currentPageCounter) {
                Holder<Item> item = itemRenderData.item();
                float scale = (float) itemRenderData.scale();
                ItemStack stack = new ItemStack(item, 1, itemRenderData.components());

                guiGraphics.pose().pushMatrix();
                guiGraphics.pose().translate(k, l);
                guiGraphics.pose().scale(scale, scale);
                guiGraphics.item(stack, itemRenderData.x(), itemRenderData.y());
                guiGraphics.pose().popMatrix();
            }
        }
    }

    protected void renderRecipe(GuiGraphicsExtractor graphics, com.github.alexthe666.citadel.recipe.GuideRecipePreview recipe, RecipeData data, int x, int y) {
        int phase = Minecraft.getInstance().player.tickCount / 20;
        float scale = (float)data.scale();
        NonNullList<ItemStack> displayed = NonNullList.create();
        for (int i = 0; i < recipe.slots().size(); i++) {
            var choices = recipe.slots().get(i);
            var stack = choices.isEmpty() ? ItemStack.EMPTY : choices.get(Math.floorMod(phase, choices.size()));
            displayed.add(stack);
            if (stack.isEmpty()) continue;
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(x + data.x() + i % recipe.columns() * 20 * scale,
                        y + data.y() + i / recipe.columns() * 20 * scale);
                graphics.pose().scale(scale, scale);
                graphics.item(stack, 0, 0);
            } finally { graphics.pose().popMatrix(); }
        }
        ItemStack result = recipe.results().isEmpty() ? ItemStack.EMPTY : recipe.results().get(Math.floorMod(phase, recipe.results().size()));
        if (recipe.special().isPresent() && recipe.special().get().value() instanceof SpecialRecipeInGuideBook special)
            result = special.getDisplayResultFor(displayed);
        graphics.pose().pushMatrix();
        try {
            float outputScale = scale * 1.5f;
            graphics.pose().translate(x + data.x() + 70 * outputScale, y + data.y() + 10 * outputScale);
            graphics.pose().scale(outputScale, outputScale);
            graphics.item(result, 0, 0);
        } finally { graphics.pose().popMatrix(); }
    }

    protected void writePageText(GuiGraphicsExtractor guiGraphics, int x, int y) {
        Font font = this.font;
        int k = (this.width - this.xSize) / 2;
        int l = (this.height - this.ySize + 128) / 2;
        for (LineData line : this.lines) {
            if (line.page() == this.currentPageCounter) {
                guiGraphics.text(font, line.text(), k + 10 + line.xIndex(), l + 10 + line.yIndex() * 12, getTextColor(), false);
            }
        }
        if (this.currentPageCounter == 0 && !writtenTitle.getString().isEmpty()) {
            guiGraphics.pose().pushMatrix();
            float scale = 2F;
            if (font.width(writtenTitle) > 80) {
                scale = 2.0F - Mth.clamp((font.width(writtenTitle) - 80) * 0.011F, 0, 1.95F);
            }
            guiGraphics.pose().translate(k + 10, l + 10);
            guiGraphics.pose().scale(scale, scale);
            guiGraphics.text(font, writtenTitle, 0, 0, getTitleColor(), false);
            guiGraphics.pose().popMatrix();
        }
        this.buttonNextPage.visible = currentPageCounter < maxPagesFromPrinting;
        this.buttonPreviousPage.visible = currentPageCounter > 0 || !currentPageJSON.equals(this.getRootPage());
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void playBookOpeningSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    protected void playBookClosingSound() {
    }

    protected abstract int getBindingColor();

    protected int getWidgetColor() {
        return getBindingColor();
    }

    protected int getTextColor() {
        return 0X303030;
    }

    protected int getTitleColor() {
        return 0XBAAC98;
    }

    public abstract Identifier getRootPage();

    public abstract Identifier getTextFileDirectory();

    protected Identifier getBookPageTexture() {
        return BOOK_PAGE_TEXTURE;
    }

    protected Identifier getBookBindingTexture() {
        return BOOK_BINDING_TEXTURE;
    }

    protected Identifier getBookWidgetTexture() {
        return BOOK_WIDGET_TEXTURE;
    }

    protected void playPageFlipSound() {
    }

    @Nullable
    protected BookPage generatePage(Identifier res) {
        Optional<Resource> resource;
        BookPage page = null;
        try {
            resource = Minecraft.getInstance().getResourceManager().getResource(res);
            if (resource.isPresent()) {
                BufferedReader inputstream = resource.get().openAsReader();
                page = BookPage.CODEC.decode(JsonOps.INSTANCE, JsonParser.parseReader(inputstream)).getOrThrow().getFirst();
            }

        } catch (Exception e1) {
            e1.printStackTrace();
            return null;
        }
        return page;
    }

    protected void readInPageWidgets(BookPage page) {
        links.clear();
        itemRenders.clear();
        recipes.clear();
        tabulaRenders.clear();
        entityRenders.clear();
        images.clear();
        entityLinks.clear();
        links.addAll(page.linkedButtons());
        entityLinks.addAll(page.linkedEntities());
        itemRenders.addAll(page.itemRenders());
        recipes.addAll(page.recipes());
        tabulaRenders.addAll(page.tabulaRenders());
        entityRenders.addAll(page.entityRenders());
        images.addAll(page.images());
        writtenTitle = page.title();
    }

    protected void readInPageText(Identifier res) {
        Resource resource = null;
        int xIndex = 0;
        int actualTextX = 0;
        int yIndex = 0;
        try {
            BufferedReader bufferedreader = Minecraft.getInstance().getResourceManager().openAsReader(res);
            try {
                List<String> readStrings = IOUtils.readLines(bufferedreader);
                this.linesFromJSON = readStrings.size();
                this.lines.clear();
                List<String> splitBySpaces = new ArrayList<>();
                for (String line : readStrings) {
                    splitBySpaces.addAll(Arrays.asList(line.split(" ")));
                }
                String lineToPrint = "";
                linesFromPrinting = 0;
                int page = 0;
                for (int i = 0; i < splitBySpaces.size(); i++) {
                    String word = splitBySpaces.get(i);
                    int cutoffPoint = xIndex > 100 ? 30 : 35;
                    boolean newline = word.equals("<NEWLINE>");
                    for (Whitespace indexes : yIndexesToSkip) {
                        int indexPage = indexes.page();
                        if (indexPage == page) {
                            int buttonX = indexes.x();
                            int buttonY = indexes.y();
                            int width = indexes.width();
                            int height = indexes.height();
                            if (indexes.down()) {
                                if (yIndex >= (buttonY) / 12F && yIndex <= (buttonY + height) / 12F) {
                                    if (buttonX < 90 && xIndex < 90 || buttonX >= 90 && xIndex >= 90) {
                                        yIndex += 2;
                                    }
                                }
                            } else {
                                if (yIndex >= (buttonY - height) / 12F && yIndex <= (buttonY + height) / 12F) {
                                    if (buttonX < 90 && xIndex < 90 || buttonX >= 90 && xIndex >= 90) {
                                        yIndex++;
                                    }
                                }
                            }
                        }
                    }
                    boolean last = i == splitBySpaces.size() - 1;
                    actualTextX += word.length() + 1;
                    if (lineToPrint.length() + word.length() + 1 >= cutoffPoint || newline) {
                        linesFromPrinting++;
                        if (yIndex > 13) {
                            if (xIndex > 0) {
                                page++;
                                xIndex = 0;
                                yIndex = 0;
                            } else {
                                xIndex = 200;
                                yIndex = 0;
                            }
                        }
                        if (last) {
                            lineToPrint = lineToPrint + " " + word;
                        }
                        this.lines.add(new LineData(xIndex, yIndex, lineToPrint, page));
                        yIndex++;
                        actualTextX = 0;
                        if (newline) {
                            yIndex++;
                        }
                        lineToPrint = word.equals("<NEWLINE>") ? "" : word;
                    } else {
                        lineToPrint = lineToPrint + " " + word;
                        if (last) {
                            linesFromPrinting++;
                            this.lines.add(new LineData(xIndex, yIndex, lineToPrint, page));
                            yIndex++;
                            actualTextX = 0;
                        }
                    }
                }
                maxPagesFromPrinting = page;
            } catch (Exception e1) {
                e1.printStackTrace();
            }
        } catch (Exception e) {
            Citadel.LOGGER.warn("Could not load in page .txt from json from page, page: {}", res);
        }
    }

    public void setEntityTooltip(Component hoverText) {
        this.entityTooltip = hoverText;
    }

    public Identifier getBookButtonsTexture() {
        return BOOK_BUTTONS_TEXTURE;
    }
}
