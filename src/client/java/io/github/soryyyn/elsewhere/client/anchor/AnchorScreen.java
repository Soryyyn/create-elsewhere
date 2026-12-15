package io.github.soryyyn.elsewhere.client.anchor;

import com.mojang.blaze3d.platform.InputConstants;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.anchor.AnchorNetwork;
import io.github.soryyyn.elsewhere.anchor.AnchorStock;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.ticker.RiftReach;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Rift Anchor's order screen, laid out like Create's Stock Keeper, with two tabs. Order: the stock behind all Rifts
 * on its frequency together ({@link AnchorStock}), what no Rift can bring greyed out with the reason, and the order.
 * Rifts: every Rift on the frequency, with where it is, its Gloam and why it can't send. Its art is
 * {@code create_elsewhere:textures/gui/rift_anchor.png}, screen at the top, sprites below.
 */
public class AnchorScreen extends Screen {
    public static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/rift_anchor.png");
    private static final int WIDTH = 256, HEIGHT = 196, TABS = 18;
    private static final int COLS = 9, ROWS = 4, ORDER_SLOTS = 9;
    private static final int GRID_X = 39, GRID_Y = 40, ORDER_Y = 123;
    private static final int SEND_X = 160, SEND_Y = 155, SEND_W = 70, SEND_H = 19;
    /** The plaque under Send to me where the screen says whether the order can come. */
    private static final int ETA_X = 161, ETA_Y = 178, ETA_W = 65;
    /** The cell with how many Rifts can send. */
    private static final int COUNT_X = 36, COUNT_Y = 156, COUNT_W = 38;
    /** The Rift list: its rows, a sprite each, and how many show at once. */
    private static final int LIST_X = 36, LIST_Y = 37, ROW_W = 184, ROW_H = 20, LIST_ROWS = 4;
    /** What the tank shows: Gloam, animated. */
    private static final SpriteId GLOAM = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create_elsewhere", "block/gloam_still"));
    private static final int TANK_X = 6, TANK_TOP = 38, TANK_BOTTOM = 114, TANK_W = 14;
    private static final int REFRESH_EVERY = 40;
    private static final int TITLE = 0xFFEDE8FA, DARK_TEXT = 0xFF231747, SOFT_TEXT = 0xFF5A4F78, RED_TEXT = 0xFFA8324E,
        EMPTY_TEXT = 0xFFB9B0D6;
    public static final int ORDER = 0, RIFTS = 1;
    private static final int TAB_COUNT = 2;

    /** The tab open last, opened again next time. */
    private static int lastTab = ORDER;

    private AnchorNetwork.@Nullable State state;
    private List<AnchorStock.Entry> stock = List.of();
    private final List<BigItemStack> order = new ArrayList<>();
    private int tab = lastTab;
    private @Nullable EditBox search;
    private int scroll, riftScroll, ticks, left, top;

    public AnchorScreen(AnchorNetwork.State state) {
        super(Component.translatable("item.create_elsewhere.rift_anchor"));
        accept(state);
    }

    /** Opens the screen for a state the server sent, or updates the open one. */
    public static void receive(AnchorNetwork.State state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof AnchorScreen screen)
            screen.accept(state);
        else if (state.open())
            mc.gui.setScreen(new AnchorScreen(state));
    }

    private void accept(AnchorNetwork.State state) {
        this.state = state;
        stock = AnchorStock.combined(state);
        order.removeIf(entry -> {
            entry.count = Math.min(entry.count, orderable(entry.stack));
            return entry.count <= 0;
        });
    }

    public AnchorNetwork.@Nullable State state() {
        return state;
    }

    public List<BigItemStack> order() {
        return order;
    }

    public int tab() {
        return tab;
    }

    public void showTab(int tab) {
        this.tab = tab;
        lastTab = tab;
        if (search != null)
            search.visible = tab == ORDER;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT + TABS) / 2;
        String text = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 78, top + 22, 112, 10, Component.translatable("create_elsewhere.anchor.search"));
        search.setBordered(false);
        search.setTextColor(0xFFEEEEEE);
        search.setMaxLength(50);
        search.setHint(Component.translatable("create_elsewhere.anchor.search").withStyle(ChatFormatting.GRAY));
        search.setValue(text);
        search.setResponder(value -> scroll = 0);
        search.visible = tab == ORDER;
        addRenderableWidget(search);
    }

    @Override
    public void tick() {
        super.tick();
        // soon after opening too: the Rifts' networks may have only just been loaded
        if (++ticks % REFRESH_EVERY == 0 || ticks == 10)
            ClientPlayNetworking.send(new AnchorNetwork.Refresh());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public List<AnchorNetwork.Rift> rifts() {
        return state == null ? List.of() : state.rifts();
    }

    /** The stock matching the search. */
    public List<AnchorStock.Entry> shown() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty())
            return stock;
        List<AnchorStock.Entry> shown = new ArrayList<>();
        for (AnchorStock.Entry entry : stock)
            if (entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
                shown.add(entry);
        return shown;
    }

    /** How many of {@code stack} can come. */
    private int orderable(ItemStack stack) {
        for (AnchorStock.Entry entry : stock)
            if (ItemStack.isSameItemSameComponents(entry.stack(), stack))
                return entry.orderable();
        return 0;
    }

    private @Nullable BigItemStack ordered(ItemStack stack) {
        for (BigItemStack entry : order)
            if (ItemStack.isSameItemSameComponents(entry.stack, stack))
                return entry;
        return null;
    }

    /** Changes how many of {@code stack} are ordered, within what can come and the order's slots. */
    public void changeOrder(ItemStack stack, int by) {
        BigItemStack entry = ordered(stack);
        if (entry == null) {
            if (by <= 0 || order.size() >= ORDER_SLOTS)
                return;
            entry = new BigItemStack(stack.copyWithCount(1), 0);
            order.add(entry);
        }
        entry.count = Math.max(0, Math.min(orderable(stack), entry.count + by));
        if (entry.count == 0)
            order.remove(entry);
    }

    private @Nullable Component cannotSend() {
        if (state == null)
            return Component.translatable("create_elsewhere.anchor.loading");
        if (state.rifts().isEmpty())
            return Component.translatable("create_elsewhere.anchor.no_rifts");
        if (!AnchorStock.canOrder(state))
            return hasNetwork() ? DeliverToMe.text(problem()) : Component.translatable(
                rifts().stream().anyMatch(AnchorNetwork.Rift::locked) ? "create_elsewhere.anchor.locked"
                    : "create_elsewhere.anchor.no_network");
        if (order.isEmpty())
            return Component.translatable("create_elsewhere.anchor.empty_order");
        return null;
    }

    private boolean hasNetwork() {
        return rifts().stream().anyMatch(rift -> !rift.networks().isEmpty());
    }

    public boolean send() {
        if (cannotSend() != null)
            return false;
        List<BigItemStack> items = new ArrayList<>();
        for (BigItemStack entry : order)
            items.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
        ClientPlayNetworking.send(new AnchorNetwork.Order(items));
        order.clear();
        return true;
    }

    /** What stops the Rift closest to sending, of those with a network. */
    private RiftReach.Problem problem() {
        return rifts().stream().filter(rift -> !rift.networks().isEmpty()).map(AnchorNetwork.Rift::problem)
            .max(Comparator.naturalOrder()).orElse(RiftReach.Problem.NO_RIFT);
    }

    /**
     * Whether {@code event} is the player's Use button (a right click unless they bound it elsewhere): it adds to the
     * order. Bound to a key instead, the left button does.
     */
    private static boolean adding(MouseButtonEvent event) {
        return pressed(Minecraft.getInstance().options.keyUse, event, 0);
    }

    /**
     * Whether {@code event} is the player's Attack button (a left click unless they bound it elsewhere): it takes away
     * from the order. Bound to a key instead, the right button does.
     */
    private static boolean removing(MouseButtonEvent event) {
        return pressed(Minecraft.getInstance().options.keyAttack, event, 1);
    }

    private static boolean pressed(KeyMapping mapping, MouseButtonEvent event, int fallback) {
        InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(mapping);
        return key.getType() == InputConstants.Type.MOUSE ? key.getValue() == event.button() : event.button() == fallback;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        boolean adding = adding(event), removing = !adding && removing(event);
        boolean pressing = adding || removing;
        if (pressing)
            for (int i = 0; i < TAB_COUNT; i++)
                if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                    showTab(i);
                    return true;
                }
        if (tab == RIFTS)
            return super.mouseClicked(event, doubleClick);
        boolean shift = event.hasShiftDown();
        AnchorStock.Entry entry = stockAt(mx, my);
        if (entry != null && pressing) {
            int step = shift ? entry.stack().getMaxStackSize() : 1;
            changeOrder(entry.stack(), removing ? -step : step);
            return true;
        }
        BigItemStack ordered = orderAt(mx, my);
        if (ordered != null && pressing) {
            int step = shift ? ordered.count : 1;
            changeOrder(ordered.stack, adding ? step : -step);
            return true;
        }
        if (pressing && in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H)) {
            send();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (tab == RIFTS) {
            riftScroll = Math.max(0, Math.min(Math.max(0, rifts().size() - LIST_ROWS),
                riftScroll - (int) Math.signum(scrollY)));
            return true;
        }
        BigItemStack ordered = orderAt(mx, my);
        if (ordered != null) {
            changeOrder(ordered.stack, scrollY > 0 ? 1 : -1);
            return true;
        }
        int rows = (shown().size() + COLS - 1) / COLS;
        scroll = Math.max(0, Math.min(Math.max(0, rows - ROWS), scroll - (int) Math.signum(scrollY)));
        return true;
    }

    private AnchorStock.@Nullable Entry stockAt(double mx, double my) {
        List<AnchorStock.Entry> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index < shown.size() && in(mx, my, left + GRID_X + 20 * c - 1, top + GRID_Y + 20 * r - 1, 18, 18))
                    return shown.get(index);
            }
        return null;
    }

    private @Nullable BigItemStack orderAt(double mx, double my) {
        for (int i = 0; i < order.size(); i++)
            if (in(mx, my, left + GRID_X + 20 * i - 1, top + ORDER_Y - 1, 18, 18))
                return order.get(i);
        return null;
    }

    private AnchorNetwork.@Nullable Rift riftAt(double mx, double my) {
        List<AnchorNetwork.Rift> rifts = rifts();
        for (int i = riftScroll; i < Math.min(rifts.size(), riftScroll + LIST_ROWS); i++)
            if (in(mx, my, left + LIST_X, rowY(i), ROW_W, ROW_H))
                return rifts.get(i);
        return null;
    }

    private int rowY(int index) {
        return top + LIST_Y + ROW_H * (index - riftScroll);
    }

    private int tabX(int index) {
        return left + 28 + 24 * index;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void sprite(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int w, int h) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, w, h, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        for (int i = 0; i < TAB_COUNT; i++)
            if (i != tab)
                tab(graphics, i, false);
        sprite(graphics, left, top, 0, 0, WIDTH, HEIGHT);
        tab(graphics, tab, true);

        List<AnchorNetwork.Rift> rifts = rifts();
        Component title = tab == RIFTS ? Component.translatable("create_elsewhere.anchor.rifts_title", rifts.size())
            : Component.translatable("item.create_elsewhere.rift_anchor");
        graphics.text(font, title.getVisualOrderText(), left + (WIDTH - font.width(title)) / 2, top + 6, TITLE, false);

        super.extractRenderState(graphics, mx, my, delta);
        if (state == null)
            return;

        sprite(graphics, left + 43, top + 23, hasNetwork() ? 164 : 170, 200, 6, 6);
        String waiting = String.valueOf(waiting());
        graphics.text(font, waiting, left + 210 - font.width(waiting) / 2, top + 22, TITLE, false);
        tank(graphics, rifts.isEmpty() ? 0 : Math.round((TANK_BOTTOM - TANK_TOP) * Math.min(1f, gloam() / (float) capacity())));

        if (tab == RIFTS)
            riftList(graphics, mx, my);
        else
            orderTab(graphics, mx, my);

        graphics.item(new ItemStack(ElsewhereItems.GLOAM_RIFT), left + COUNT_X + 4, top + COUNT_Y + 1);
        graphics.text(font, String.valueOf(sending()), left + COUNT_X + 23, top + COUNT_Y + 5, DARK_TEXT, false);

        Component blocked = cannotSend();
        boolean hover = in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H);
        if (hover && blocked == null)
            sprite(graphics, left + SEND_X, top + SEND_Y, 48, 200, SEND_W, 20);
        Component send = Component.translatable("create_elsewhere.anchor.send");
        graphics.text(font, send.getVisualOrderText(), left + SEND_X + 8, top + SEND_Y + 6,
            blocked == null ? DARK_TEXT : 0xFF8A84A0, false);
        Component reach = DeliverToMe.shortText(problem());
        graphics.text(font, reach.getVisualOrderText(), left + ETA_X + (ETA_W - font.width(reach)) / 2, top + ETA_Y + 2,
            problem() == RiftReach.Problem.NONE ? 0xFF81F7B0 : 0xFFF3AF7B, false);

        tooltips(graphics, blocked, mx, my);
    }

    private int waiting() {
        return rifts().stream().mapToInt(AnchorNetwork.Rift::waiting).sum();
    }

    private int gloam() {
        return rifts().stream().mapToInt(AnchorNetwork.Rift::gloamMb).sum();
    }

    private int capacity() {
        return rifts().size() * ElsewhereConfig.RIFT_TANK_MB;
    }

    private long sending() {
        return rifts().stream().filter(rift -> rift.problem() == RiftReach.Problem.NONE).count();
    }

    private void orderTab(GuiGraphicsExtractor graphics, int mx, int my) {
        List<AnchorStock.Entry> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index >= shown.size())
                    break;
                AnchorStock.Entry entry = shown.get(index);
                int x = left + GRID_X + 20 * c, y = top + GRID_Y + 20 * r;
                BigItemStack ordered = ordered(entry.stack());
                graphics.item(entry.stack(), x, y);
                graphics.itemDecorations(font, entry.stack(), x, y, "");
                if (entry.greyed()) {
                    drawCount(graphics, x, y, entry.total());
                    graphics.fill(x, y, x + 16, y + 16, 0xB00F0C18);
                } else
                    drawCount(graphics, x, y, entry.orderable() - (ordered == null ? 0 : ordered.count));
                if (in(mx, my, x - 1, y - 1, 18, 18))
                    graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
            }
        if (shown.isEmpty()) {
            Component empty = Component.translatable(rifts().isEmpty()
                ? "create_elsewhere.anchor.no_rifts.short" : hasNetwork() ? "create_elsewhere.anchor.nothing"
                : "create_elsewhere.anchor.no_network.short");
            graphics.text(font, empty.getVisualOrderText(), left + 128 - font.width(empty) / 2, top + 72, EMPTY_TEXT,
                false);
        }
        for (int i = 0; i < order.size(); i++) {
            BigItemStack entry = order.get(i);
            int x = left + GRID_X + 20 * i, y = top + ORDER_Y;
            graphics.item(entry.stack, x, y);
            graphics.itemDecorations(font, entry.stack, x, y, "");
            drawCount(graphics, x, y, entry.count);
            if (in(mx, my, x - 1, y - 1, 18, 18))
                graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
        }
    }

    private void riftList(GuiGraphicsExtractor graphics, int mx, int my) {
        List<AnchorNetwork.Rift> rifts = rifts();
        for (int i = riftScroll; i < Math.min(rifts.size(), riftScroll + LIST_ROWS); i++) {
            AnchorNetwork.Rift rift = rifts.get(i);
            int x = left + LIST_X, y = rowY(i);
            sprite(graphics, x, y, 0, 224, ROW_W, ROW_H);
            graphics.item(new ItemStack(ElsewhereItems.GLOAM_RIFT), x + 2, y + 2);
            graphics.text(font, font.plainSubstrByWidth(name(rift).getString(), 134), x + 22, y + 1, DARK_TEXT, false);
            boolean sends = rift.problem() == RiftReach.Problem.NONE;
            Component below = sends ? where(rift) : DeliverToMe.shortText(rift.problem());
            graphics.text(font, font.plainSubstrByWidth(below.getString(), 134), x + 22, y + 10,
                sends ? SOFT_TEXT : RED_TEXT, false);
            int gauge = Math.round(14 * Math.min(1f, rift.gloamMb() / (float) ElsewhereConfig.RIFT_TANK_MB));
            graphics.fill(x + 160, y + 3, x + 164, y + 17, 0xFF0F0C18);
            graphics.fill(x + 161, y + 17 - gauge, x + 163, y + 17, 0xFF6A48C4);
            String waiting = String.valueOf(rift.waiting());
            graphics.text(font, waiting, x + 174 - font.width(waiting) / 2, y + 6, DARK_TEXT, false);
            if (in(mx, my, x, y, ROW_W, ROW_H))
                graphics.fill(x + 1, y + 1, x + ROW_W - 1, y + ROW_H - 1, 0x20FFFFFF);
        }
    }

    private static Component name(AnchorNetwork.Rift rift) {
        BlockPos pos = rift.pos().pos();
        return Component.translatable("create_elsewhere.anchor.rift_at", pos.getX(), pos.getY(), pos.getZ());
    }

    /** How far the Rift is, or which dimension it is in. */
    private static Component where(AnchorNetwork.Rift rift) {
        return rift.distance() >= 0 ? Component.translatable("create_elsewhere.anchor.distance", rift.distance())
            : dimension(rift.pos());
    }

    /**
     * The Gloam in the tank, {@code filled} pixels high: Gloam itself, moving as it does in
     * the world, with the glass's light down its left, shade down its right and a bright surface. Then the marks.
     */
    private void tank(GuiGraphicsExtractor graphics, int filled) {
        int x0 = left + TANK_X, x1 = x0 + TANK_W, bottom = top + TANK_BOTTOM, surface = bottom - filled;
        if (filled > 0) {
            TextureAtlasSprite fluid = graphics.getSprite(GLOAM);
            graphics.enableScissor(x0, surface, x1, bottom);
            for (int y = bottom - 16; y > surface - 16; y -= 16)
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, fluid, x0 - 1, y, 16, 16);
            graphics.disableScissor();
            graphics.fill(x0, surface, x0 + 2, bottom, 0x28E8E0FF);
            graphics.fill(x0, surface, x0 + 1, bottom, 0x20FFFFFF);
            graphics.fill(x1 - 3, surface, x1, bottom, 0x500A0618);
            graphics.fill(x1 - 1, surface, x1, bottom, 0x400A0618);
            graphics.fill(x0, surface, x1, surface + 1, 0x809A7CFF);
            graphics.fill(x0, Math.max(surface + 1, bottom - 2), x1, bottom, 0x500A0618);
        }
        for (int y = TANK_TOP + 8; y < TANK_BOTTOM; y += 12)
            graphics.fill(x1 - 3, top + y, x1, top + y + 1, 0x66FFFFFF);
    }

    /** Order has the Anchor on it, Rifts a Gloam Rift. */
    private void tab(GuiGraphicsExtractor graphics, int index, boolean open) {
        int x = tabX(index), y = top - TABS - (open ? 1 : 0);
        sprite(graphics, x, y, open ? 22 : 0, 200, 22, 21);
        graphics.item(new ItemStack(index == ORDER ? ElsewhereItems.RIFT_ANCHOR : ElsewhereItems.GLOAM_RIFT), x + 3, y + 3);
    }

    private void tooltips(GuiGraphicsExtractor graphics, @Nullable Component blocked, int mx, int my) {
        for (int i = 0; i < TAB_COUNT; i++)
            if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                tooltip(graphics, List.of(Component.translatable(i == ORDER ? "create_elsewhere.anchor.tab_order"
                    : "create_elsewhere.anchor.tab_rifts")), mx, my);
                return;
            }
        AnchorNetwork.Rift rift = tab == RIFTS ? riftAt(mx, my) : null;
        AnchorStock.Entry entry = tab == ORDER ? stockAt(mx, my) : null;
        BigItemStack ordered = tab == ORDER ? orderAt(mx, my) : null;
        if (rift != null)
            tooltip(graphics, riftLines(rift), mx, my);
        else if (entry != null)
            tooltip(graphics, stockLines(entry), mx, my);
        else if (ordered != null) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, ordered.stack));
            lines.add(Component.translatable("create_elsewhere.anchor.ordered_count", ordered.count)
                .withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("create_elsewhere.anchor.order_hint").withStyle(ChatFormatting.DARK_GRAY));
            tooltip(graphics, lines, mx, my);
        } else if (in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H))
            tooltip(graphics, List.of(blocked != null ? blocked.copy().withStyle(ChatFormatting.RED)
                : DeliverToMe.text(RiftReach.Problem.NONE)), mx, my);
        else if (in(mx, my, left + 37, top + 17, 18, 18))
            tooltip(graphics, List.of(Component.translatable(hasNetwork() ? "create_elsewhere.anchor.network"
                : "create_elsewhere.anchor.no_network")), mx, my);
        else if (in(mx, my, left + 201, top + 19, 19, 14))
            tooltip(graphics, List.of(Component.translatable("create_elsewhere.anchor.waiting", waiting())), mx, my);
        else if (in(mx, my, left + TANK_X - 3, top + TANK_TOP - 2, TANK_W + 6, TANK_BOTTOM - TANK_TOP + 4))
            tooltip(graphics, List.of(Component.translatable("create_elsewhere.goggles.gloam", gloam(), capacity())), mx, my);
        else if (in(mx, my, left + COUNT_X, top + COUNT_Y, COUNT_W, 18))
            tooltip(graphics, List.of(Component.translatable("create_elsewhere.anchor.sending", sending(), rifts().size())),
                mx, my);
    }

    private List<Component> stockLines(AnchorStock.Entry entry) {
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, entry.stack()));
        lines.add(Component.translatable("create_elsewhere.anchor.in_stock", entry.orderable())
            .withStyle(ChatFormatting.GOLD));
        if (entry.blocked() != null) {
            lines.add(Component.translatable("create_elsewhere.anchor.more_blocked", entry.total() - entry.orderable(),
                name(entry.blocked())).withStyle(ChatFormatting.RED));
            lines.add(DeliverToMe.text(entry.blocked().problem()).copy().withStyle(ChatFormatting.GRAY));
        }
        if (!entry.greyed())
            lines.add(Component.translatable("create_elsewhere.anchor.stock_hint").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private static List<Component> riftLines(AnchorNetwork.Rift rift) {
        List<Component> lines = new ArrayList<>();
        lines.add(name(rift).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(where(rift).copy().withStyle(ChatFormatting.GRAY));
        lines.add(DeliverToMe.text(rift.problem()).copy()
            .withStyle(rift.problem() == RiftReach.Problem.NONE ? ChatFormatting.GREEN : ChatFormatting.RED));
        if (rift.locked() || rift.networks().isEmpty())
            lines.add(Component.translatable(rift.locked() ? "create_elsewhere.anchor.locked"
                : "create_elsewhere.anchor.no_network").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("create_elsewhere.goggles.gloam", rift.gloamMb(), ElsewhereConfig.RIFT_TANK_MB)
            .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("create_elsewhere.anchor.waiting", rift.waiting())
            .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines, int mx, int my) {
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }

    private static Component dimension(GlobalPos pos) {
        Identifier id = pos.dimension().identifier();
        return Component.translatableWithFallback("create_elsewhere.dimension." + id.getPath(), id.toString());
    }

    /** {@code count} in Create's small digits at the bottom right of the item at x, y, as its Stock Keeper shows it. */
    private static void drawCount(GuiGraphicsExtractor graphics, int x, int y, int count) {
        String text = count >= 1_000_000 ? count / 1_000_000 + "m"
            : count >= 10_000 ? count / 1000 + "k"
            : count >= 1000 ? count * 10 / 1000 / 10f + "k"
            : count >= 100 ? String.valueOf(count) : " " + count;
        AllGuiTextures numbers = AllGuiTextures.NUMBERS;
        int at = (int) Math.floor(-text.length() * 2.5);
        for (char c : text.toCharArray()) {
            int u = (c - '0') * 6, w = numbers.getWidth();
            switch (c) {
                case ' ' -> {
                    at += 4;
                    continue;
                }
                case '.' -> {
                    w = 3;
                    u = 60;
                }
                case 'k' -> u = 64;
                case 'm' -> {
                    w = 7;
                    u = 70;
                }
                default -> {
                }
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, numbers.location, x + 14 + at, y + 10,
                numbers.getStartX() + u, numbers.getStartY(), w, numbers.getHeight(), 256, 256);
            at += w - 1;
        }
    }
}
