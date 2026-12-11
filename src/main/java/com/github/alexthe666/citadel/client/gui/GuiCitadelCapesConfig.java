package com.github.alexthe666.citadel.client.gui;

import com.github.alexthe666.citadel.ClientProxy;
import com.github.alexthe666.citadel.client.rewards.CitadelCapes;
import com.github.alexthe666.citadel.server.entity.CitadelEntityData;
import com.github.alexthe666.citadel.server.message.PropertiesMessage;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;

import javax.annotation.Nullable;

public class GuiCitadelCapesConfig extends OptionsSubScreen {

    @Nullable
    private String capeType;
    private Button button;


    public GuiCitadelCapesConfig(Screen parentScreenIn, Options gameSettingsIn) {
        super(parentScreenIn, gameSettingsIn, Component.translatable("citadel.gui.capes"));
        CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(Minecraft.getInstance().player);
        capeType = tag.contains("CitadelCapeType") && !tag.getStringOr("CitadelCapeType", "").isEmpty() ? tag.getStringOr("CitadelCapeType", "") : null;
    }


    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        this.extractBackground(guiGraphics, mouseX, mouseY, partialTicks);
        guiGraphics.centeredText(this.font, this.title, this.width / 2, 20, 16777215);
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        int i = this.width / 2;
        int j = this.height / 6;
        guiGraphics.pose().pushMatrix();
        ClientProxy.hideFollower = true;
        renderBackwardsEntity(guiGraphics, i, j + 144, 60, 0, 0, Minecraft.getInstance().player);
        ClientProxy.hideFollower = false;
        guiGraphics.pose().popMatrix();
    }

    public static void renderBackwardsEntity(GuiGraphicsExtractor graphics, int x, int y, int size, float angleXComponent, float angleYComponent, LivingEntity entity) {
        Quaternionf rotation = new Quaternionf().rotateZ((float)Math.PI)
                .rotateX((float)Math.toRadians(angleYComponent * 20)).rotateY((float)Math.PI);
        com.github.alexthe666.citadel.client.port.CitadelGuiEntity.draw(graphics, entity, x, y,
                size, rotation, 180 + angleXComponent * 20, -angleYComponent * 20);
    }


    protected void init() {
        super.init();
        int i = this.width / 2;
        int j = this.height / 6;
        Button doneButton = Button.builder(CommonComponents.GUI_DONE, (p_213079_1_) -> this.minecraft.setScreen(this.lastScreen)).size(200, 20).pos(i - 100, j + 160).build();
        this.addRenderableWidget(doneButton);
        button = Button.builder(getTypeText(), (p_213079_1_) -> {
            CitadelCapes.Cape nextCape = CitadelCapes.getNextCape(capeType, Minecraft.getInstance().player.getUUID());
            this.capeType = nextCape == null ? null : nextCape.getIdentifier();
            CompoundTag tag = CitadelEntityData.getOrCreateCitadelTag(Minecraft.getInstance().player);
            if (capeType == null) {
                tag.putString("CitadelCapeType", "");
                tag.putBoolean("CitadelCapeDisabled", true);
            } else {
                tag.putString("CitadelCapeType", capeType);
                tag.putBoolean("CitadelCapeDisabled", false);
            }
            CitadelEntityData.setCitadelTag(Minecraft.getInstance().player, tag);
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PropertiesMessage("CitadelTagUpdate", tag, Minecraft.getInstance().player.getId()));
            button.setMessage(getTypeText());
        }).size(200, 20).pos(i - 100, j).build();
        this.addRenderableWidget(button);

    }

    @Override
    protected void addOptions() {

    }

    private Component getTypeText() {
        Component suffix;

        if (capeType == null) {
            suffix = Component.translatable("citadel.gui.no_cape");
        } else {

            CitadelCapes.Cape cape = CitadelCapes.getById(capeType);
            if (cape == null) {
                suffix = Component.translatable("citadel.gui.no_cape");
            } else {
                suffix = Component.translatable("cape." + cape.getIdentifier());
            }
        }
        return Component.translatable("citadel.gui.cape_type").append(" ").append(suffix);
    }
}
