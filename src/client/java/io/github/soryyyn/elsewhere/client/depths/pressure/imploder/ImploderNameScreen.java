package io.github.soryyyn.elsewhere.client.depths.pressure.imploder;

import com.zurrtum.create.client.catnip.gui.AbstractSimiScreen;
import com.zurrtum.create.client.catnip.gui.element.GuiGameElement;
import com.zurrtum.create.client.catnip.gui.widget.AbstractSimiWidget;
import com.zurrtum.create.client.catnip.gui.widget.ElementWidget;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.client.foundation.gui.AllIcons;
import com.zurrtum.create.client.foundation.gui.widget.IconButton;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.NameImploderPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.item.ItemStack;

/** Where one types the name of an Imploder. As with a Frogport's, it counts however the screen is closed. */
public class ImploderNameScreen extends AbstractSimiScreen {
    private static final AllGuiTextures BACKGROUND = AllGuiTextures.SCHEMATIC_PROMPT;
    /** The schematic's prompt has slots for three buttons. A blank piece of its panel covers the two that nothing is in. */
    private static final int[] UNUSED = {7, 158};
    private static final int BUTTONS = 55, SLOT = 18, BLANK = 60;
    private final ImploderBlockEntity imploder;
    private final ItemStack item;
    private EditBox name;
    private ElementWidget shown;

    public ImploderNameScreen(ImploderBlockEntity imploder) {
        super(imploder.getBlockState().getBlock().getName());
        this.imploder = imploder;
        item = new ItemStack(imploder.getBlockState().getBlock());
    }

    @Override
    protected void init() {
        setWindowSize(BACKGROUND.getWidth(), BACKGROUND.getHeight());
        super.init();
        String typed = name == null ? imploder.name() : name.getValue();
        name = new EditBox(font, guiLeft + 49, guiTop + 28, 131, 10, CommonComponents.EMPTY);
        name.setTextColor(-1);
        name.setBordered(false);
        name.setMaxLength(ImploderBlockEntity.LONGEST);
        name.setValue(typed);
        setFocused(name);
        addRenderableWidget(name);
        IconButton confirm = new IconButton(guiLeft + 180, guiTop + BUTTONS, AllIcons.I_CONFIRM);
        confirm.withCallback(this::onClose);
        addRenderableWidget(confirm);
        shown = new ElementWidget(guiLeft + BACKGROUND.getWidth() + 6, guiTop + BACKGROUND.getHeight() - 38).showingElement(GuiGameElement.of(item).scale(3));
        addRenderableWidget(shown);
    }

    @Override
    public void tick() {
        super.tick();
        if (imploder.isRemoved())
            onClose();
    }

    @Override
    protected void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        BACKGROUND.render(graphics, guiLeft, guiTop);
        for (int slot : UNUSED)
            graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND.getLocation(), guiLeft + slot, guiTop + BUTTONS, BLANK, BUTTONS, SLOT, SLOT, 256, 256);
        graphics.text(font, title, guiLeft + (BACKGROUND.getWidth() - 8 - font.width(title)) / 2, guiTop + 4, 0xFF505050, false);
        graphics.item(item, guiLeft + 22, guiTop + 24);
        if (name.isHovered())
            graphics.setComponentTooltipForNextFrame(font, List.of(
                CreateLang.translate("gui.package_port.catch_packages").color(AbstractSimiWidget.HEADER_RGB).component(),
                CreateLang.translate("gui.package_port.catch_packages_empty").style(ChatFormatting.GRAY).component(),
                CreateLang.translate("gui.package_port.catch_packages_wildcard").style(ChatFormatting.GRAY).component()), mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!input.isConfirmation())
            return super.keyPressed(input);
        onClose();
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        shown.getRenderElement().clear();
        if (!imploder.isRemoved() && !name.getValue().equals(imploder.name()))
            ClientPlayNetworking.send(new NameImploderPayload(imploder.getBlockPos(), name.getValue()));
    }
}
