package io.github.soryyyn.elsewhere.client.tether;

import com.mojang.blaze3d.platform.InputConstants;
import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import io.github.soryyyn.elsewhere.tether.TetherNetwork;
import io.github.soryyyn.elsewhere.tether.TetherStock;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The Gloam Tether's order screen: the stock behind all Gullets on its links together ({@link TetherStock}), what no
 * Gullet can bring greyed out with the reason, and the order below. A button opens the page with the links
 * ({@link TetherLinksScreen}).
 */
public class TetherScreen extends Screen {
    static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/gloam_tether.png");
    static final int TITLE = 0xFF9B7BEF, LABEL = 0xFF8A82A0, TURN_X = 152, TURN_Y = 16;
    private static final int WIDTH = 178, HEIGHT = 191;
    private static final int COLS = 9, ROWS = 5, ORDER_SLOTS = 9, SLOT = 18;
    private static final int GRID_X = 9, GRID_Y = 39, LABEL_Y = 131, ORDER_Y = 141;
    private static final int SEND_X = 8, SEND_Y = 163, SEND_W = 162, SEND_V = 194;
    private static final int FAINT = 0xFF55505F, WHITE = 0xFFFFFFFF;
    private static final int REFRESH_EVERY = 40, RESULT_TICKS = 80;

    private TetherNetwork.State state;
    private TetherNetwork.Result result = TetherNetwork.Result.NONE;
    private int resultTicks;
    private List<TetherStock.Entry> stock = List.of();
    private final List<BigItemStack> order = new ArrayList<>();
    private @Nullable EditBox search;
    private int scroll, ticks, left, top;

    public TetherScreen(TetherNetwork.State state) {
        super(Component.translatable("item.create_elsewhere.gloam_tether"));
        accept(state);
    }

    /** Opens the screen for a state the server sent, or updates the open one. */
    public static void receive(TetherNetwork.State state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof TetherScreen screen)
            screen.accept(state);
        else if (state.open()) {
            // the server has closed the links page without telling, so that this replaces it
            mc.player.containerMenu = mc.player.inventoryMenu;
            mc.gui.setScreen(new TetherScreen(state));
        }
    }

    private void accept(TetherNetwork.State state) {
        this.state = state;
        stock = TetherStock.combined(state);
        if (state.result() != TetherNetwork.Result.NONE) {
            result = state.result();
            resultTicks = RESULT_TICKS;
        }
        order.removeIf(entry -> {
            entry.count = Math.min(entry.count, orderable(entry.stack));
            return entry.count <= 0;
        });
    }

    public TetherNetwork.State state() {
        return state;
    }

    public List<BigItemStack> order() {
        return order;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        String text = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 15, top + 21, 128, 10, Component.translatable("create_elsewhere.tether.search"));
        search.setBordered(false);
        search.setTextColor(0xFFEEEEEE);
        search.setMaxLength(50);
        search.setHint(Component.translatable("create_elsewhere.tether.search").withStyle(ChatFormatting.GRAY));
        search.setValue(text);
        search.setResponder(value -> scroll = 0);
        addRenderableWidget(search);
        addRenderableWidget(new TetherButton(left + TURN_X, top + TURN_Y, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (resultTicks > 0 && --resultTicks == 0)
            result = TetherNetwork.Result.NONE;
        // soon after opening too: the Gullets' networks may have only just been loaded
        if (++ticks % REFRESH_EVERY == 0 || ticks == 10)
            ClientPlayNetworking.send(new TetherNetwork.Refresh());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public List<TetherNetwork.Gullet> gullets() {
        return state.gullets();
    }

    /** The stock matching the search. */
    public List<TetherStock.Entry> shown() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty())
            return stock;
        List<TetherStock.Entry> shown = new ArrayList<>();
        for (TetherStock.Entry entry : stock)
            if (entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
                shown.add(entry);
        return shown;
    }

    /** How many of {@code stack} can come. */
    private int orderable(ItemStack stack) {
        for (TetherStock.Entry entry : stock)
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

    /** What stops every order, by the key of its text, or null. */
    private @Nullable String blocked() {
        if (GloamTetherItem.links(GloamTetherItem.held(minecraft.player)).isEmpty())
            return "create_elsewhere.tether.no_links";
        if (gullets().isEmpty())
            return "create_elsewhere.tether.no_gullets";
        if (!hasNetwork())
            return gullets().stream().anyMatch(TetherNetwork.Gullet::locked) ? "create_elsewhere.tether.locked"
                : "create_elsewhere.tether.no_network";
        return TetherStock.canOrder(state) ? null : DeliverToMe.key(problem());
    }

    /** What came of the last order, else what stops one or that one can come. Its text in the corner is {@code .short}. */
    public String status() {
        if (result != TetherNetwork.Result.NONE)
            return "create_elsewhere.tether.result." + result.name().toLowerCase(Locale.ROOT);
        String blocked = blocked();
        return blocked == null ? DeliverToMe.key(GulletReach.Problem.NONE) : blocked;
    }

    private ChatFormatting statusColour() {
        return switch (result) {
            case ORDERED -> ChatFormatting.GREEN;
            case NONE -> blocked() == null ? ChatFormatting.GREEN : ChatFormatting.RED;
            default -> ChatFormatting.RED;
        };
    }

    private Component brief() {
        return Component.translatable(status() + ".short").withStyle(statusColour());
    }

    private boolean canSend() {
        return blocked() == null && !order.isEmpty();
    }

    private boolean hasNetwork() {
        return gullets().stream().anyMatch(gullet -> !gullet.networks().isEmpty());
    }

    public boolean send() {
        if (!canSend())
            return false;
        List<BigItemStack> items = new ArrayList<>();
        for (BigItemStack entry : order)
            items.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
        ClientPlayNetworking.send(new TetherNetwork.Order(items));
        order.clear();
        return true;
    }

    /** What stops the Gullet closest to sending, of those with a network. */
    private GulletReach.Problem problem() {
        return gullets().stream().filter(gullet -> !gullet.networks().isEmpty()).map(TetherNetwork.Gullet::problem)
            .max(Comparator.naturalOrder()).orElse(GulletReach.Problem.NO_GULLET);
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
        boolean shift = event.hasShiftDown();
        TetherStock.Entry entry = stockAt(mx, my);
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
        if (pressing && overSend(mx, my)) {
            send();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        BigItemStack ordered = orderAt(mx, my);
        if (ordered != null) {
            changeOrder(ordered.stack, scrollY > 0 ? 1 : -1);
            return true;
        }
        scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, rows() - ROWS));
        return true;
    }

    private int rows() {
        return (shown().size() + COLS - 1) / COLS;
    }

    private boolean overSend(double mx, double my) {
        return in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SLOT);
    }

    private TetherStock.@Nullable Entry stockAt(double mx, double my) {
        List<TetherStock.Entry> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index < shown.size() && in(mx, my, left + GRID_X + SLOT * c - 1, top + GRID_Y + SLOT * r - 1, SLOT, SLOT))
                    return shown.get(index);
            }
        return null;
    }

    private @Nullable BigItemStack orderAt(double mx, double my) {
        for (int i = 0; i < order.size(); i++)
            if (in(mx, my, left + GRID_X + SLOT * i - 1, top + ORDER_Y - 1, SLOT, SLOT))
                return order.get(i);
        return null;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void sprite(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int w, int h) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, w, h, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        sprite(graphics, left, top, 0, 0, WIDTH, HEIGHT);
        super.extractRenderState(graphics, mx, my, delta);
        graphics.text(font, title, left + 10, top + 8, TITLE, false);
        Component brief = brief();
        graphics.text(font, brief, briefX(brief), top + 8, WHITE, false);
        graphics.text(font, Component.translatable("create_elsewhere.tether.order"), left + GRID_X, top + LABEL_Y, LABEL,
            false);
        stock(graphics, mx, my);
        order(graphics, mx, my);

        boolean canSend = canSend();
        sprite(graphics, left + SEND_X, top + SEND_Y, 0, SEND_V + SLOT * (!canSend ? 2 : overSend(mx, my) ? 1 : 0), SEND_W,
            SLOT);
        Component send = Component.translatable("create_elsewhere.tether.send");
        graphics.text(font, send, left + (WIDTH - font.width(send)) / 2, top + SEND_Y + 5, canSend ? WHITE : FAINT, false);
        tooltips(graphics, brief, mx, my);
    }

    private int briefX(Component brief) {
        return left + WIDTH - 10 - font.width(brief);
    }

    private void stock(GuiGraphicsExtractor graphics, int mx, int my) {
        List<TetherStock.Entry> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index >= shown.size())
                    break;
                TetherStock.Entry entry = shown.get(index);
                int x = left + GRID_X + SLOT * c, y = top + GRID_Y + SLOT * r;
                BigItemStack ordered = ordered(entry.stack());
                graphics.item(entry.stack(), x, y);
                graphics.itemDecorations(font, entry.stack(), x, y, "");
                if (entry.greyed()) {
                    drawCount(graphics, x, y, entry.total());
                    graphics.fill(x, y, x + 16, y + 16, 0xB00F0C18);
                } else
                    drawCount(graphics, x, y, entry.orderable() - (ordered == null ? 0 : ordered.count));
                if (in(mx, my, x - 1, y - 1, SLOT, SLOT))
                    graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
            }
        if (shown.isEmpty()) {
            String blocked = blocked();
            Component empty = Component.translatable(blocked == null ? "create_elsewhere.tether.nothing" : blocked);
            int y = top + GRID_Y + SLOT * ROWS / 2 - 9;
            for (FormattedCharSequence line : font.split(empty, WIDTH - 40)) {
                graphics.text(font, line, left + (WIDTH - font.width(line)) / 2, y, WHITE, true);
                y += 10;
            }
        }
        int rows = rows();
        if (rows > ROWS) {
            int track = SLOT * ROWS, bar = Math.max(8, track * ROWS / rows), y = top + GRID_Y - 1
                + (track - bar) * Math.min(scroll, rows - ROWS) / (rows - ROWS);
            graphics.fill(left + WIDTH - 7, y, left + WIDTH - 6, y + bar, TITLE);
        }
    }

    private void order(GuiGraphicsExtractor graphics, int mx, int my) {
        for (int i = 0; i < order.size(); i++) {
            BigItemStack entry = order.get(i);
            int x = left + GRID_X + SLOT * i, y = top + ORDER_Y;
            graphics.item(entry.stack, x, y);
            graphics.itemDecorations(font, entry.stack, x, y, "");
            drawCount(graphics, x, y, entry.count);
            if (in(mx, my, x - 1, y - 1, SLOT, SLOT))
                graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
        }
    }

    private static Component name(TetherNetwork.Gullet gullet) {
        BlockPos pos = gullet.pos().pos();
        return Component.translatable("create_elsewhere.tether.gullet_at", pos.getX(), pos.getY(), pos.getZ());
    }

    private void tooltips(GuiGraphicsExtractor graphics, Component brief, int mx, int my) {
        TetherStock.Entry entry = stockAt(mx, my);
        BigItemStack ordered = orderAt(mx, my);
        if (entry != null)
            tooltip(graphics, stockLines(entry), mx, my);
        else if (ordered != null) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, ordered.stack));
            lines.add(Component.translatable("create_elsewhere.tether.ordered_count", ordered.count)
                .withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("create_elsewhere.tether.order_hint").withStyle(ChatFormatting.DARK_GRAY));
            tooltip(graphics, lines, mx, my);
        } else if (in(mx, my, briefX(brief), top + 8, font.width(brief), 8))
            tooltip(graphics, List.of(Component.translatable(status()).withStyle(statusColour())), mx, my);
        else if (overSend(mx, my) && blocked() == null && order.isEmpty())
            tooltip(graphics, List.of(Component.translatable("create_elsewhere.tether.empty_order")), mx, my);
    }

    private List<Component> stockLines(TetherStock.Entry entry) {
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, entry.stack()));
        lines.add(Component.translatable("create_elsewhere.tether.in_stock", entry.orderable())
            .withStyle(ChatFormatting.GOLD));
        if (entry.blocked() != null) {
            lines.add(Component.translatable("create_elsewhere.tether.more_blocked", entry.total() - entry.orderable(),
                name(entry.blocked())).withStyle(ChatFormatting.RED));
            lines.add(DeliverToMe.text(entry.blocked().problem()).copy().withStyle(ChatFormatting.GRAY));
        }
        if (!entry.greyed())
            lines.add(Component.translatable("create_elsewhere.tether.stock_hint").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines, int mx, int my) {
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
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
