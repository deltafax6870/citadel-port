package portchecks.citadel;

import com.github.alexthe666.citadel.Citadel;
import com.github.alexthe666.citadel.ClientProxy;
import com.github.alexthe666.citadel.client.gui.GuiBasicBook;
import com.github.alexthe666.citadel.item.component.CustomRenderDisplay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.resources.Identifier;

public final class CitadelPreviewScreen extends Screen {
    private final ItemStack fancy = new ItemStack(Citadel.FANCY_ITEM.get());
    private final ItemStack icon = new ItemStack(Citadel.ICON_ITEM.get());
    private final ItemStack effect = new ItemStack(Citadel.EFFECT_ITEM.get());
    int frames;
    CitadelPreviewScreen() {
        super(Component.literal("Citadel isolated rendering verification"));
        fancy.set(Citadel.CUSTOM_RENDER_DISPLAY, new CustomRenderDisplay(new ItemStack(Items.DIAMOND), true, true, true, true, 1));
        icon.set(Citadel.ICON_LOCATION, Identifier.parse("minecraft:textures/block/stone.png"));
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.item(fancy, 20, 20); graphics.item(icon, 50, 20); graphics.item(effect, 80, 20);
        if (ClientProxy.CITADEL_MODEL == null) throw new AssertionError("Citadel authored Tabula model was not loaded");
        GuiBasicBook.drawTabulaModelOnScreen(graphics, ClientProxy.CITADEL_MODEL,
                Identifier.parse("citadel:textures/patreon/citadel_model.png"), 150, 100, 30, false, 0, 0, 0, mouseX, mouseY);
        graphics.text(font, "Native fancy item, raw icon, effect icon and authored Tabula preview", 20, 140, -1);
        frames++;
    }
}
