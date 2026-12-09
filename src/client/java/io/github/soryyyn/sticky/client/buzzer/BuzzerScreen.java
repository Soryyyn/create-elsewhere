package io.github.soryyyn.sticky.client.buzzer;

import com.zurrtum.create.client.foundation.gui.AllGuiTextures;
import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.buzzer.BuzzerItem;
import io.github.soryyyn.sticky.buzzer.BuzzerNetwork;
import io.github.soryyyn.sticky.buzzer.BuzzerStock;
import io.github.soryyyn.sticky.buzzer.LinkedHive;
import io.github.soryyyn.sticky.client.ticker.DeliverToMe;
import io.github.soryyyn.sticky.flight.CourierBee;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.ticker.HiveEta;
import io.github.soryyyn.sticky.ticker.StickyPackets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The Buzzer's screen, laid out like Create's Stock Keeper, with two tabs. Order: one stock of all the linked hives
 * together ({@link BuzzerStock}), items no hive can fly to the player greyed out with the reason, the order, the
 * hives' honey and bees together, and Send to me. Hives: every linked hive with where it is, its upgrades, honey and
 * bees, to unlink from afar. Its art is {@code create_sticky:textures/gui/buzzer.png}, screen at the top, sprites below.
 */
public class BuzzerScreen extends Screen {
    public static final Identifier TEXTURE = CreateSticky.asResource("textures/gui/buzzer.png");
    private static final int WIDTH = 256, HEIGHT = 196, TABS = 18;
    private static final int COLS = 9, ROWS = 4, ORDER_SLOTS = 9;
    private static final int GRID_X = 39, GRID_Y = 40, ORDER_Y = 123;
    private static final int SEND_X = 160, SEND_Y = 155, SEND_W = 70, SEND_H = 19;
    /** The plaque under Send to me where the flight time goes. */
    private static final int ETA_X = 161, ETA_Y = 178, ETA_W = 65;
    /** The bee cell, with a Mechanical Bee buzzing in it, then the upgrades. */
    private static final int BEES_X = 36, BEES_STEP = 40, BEES_W = 38;
    /** The hive list: its rows (a sprite each), how many show at once, and the unlink button in a row. */
    private static final int LIST_X = 36, LIST_Y = 37, ROW_W = 184, ROW_H = 20, LIST_ROWS = 4, UNLINK_X = 172;
    /**
     * The bees' size in the cells (pixels per block) and the height of their middle above their feet in blocks (a bee
     * hovers above its hitbox, wings and antennae higher still).
     */
    private static final float BEE_SCALE = 17, BEE_MIDDLE = 0.43F;
    /** What the tank shows: Create's honey, animated. */
    private static final SpriteId HONEY = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/honey_still"));
    private static final int TANK_X = 6, TANK_TOP = 38, TANK_BOTTOM = 114, TANK_W = 14;
    private static final int REFRESH_EVERY = 40;
    private static final int TITLE = 0xFF3D3C48, DARK_TEXT = 0xFF4A3A2A, SOFT_TEXT = 0xFF7A5E40, RED_TEXT = 0xFFA8321E;
    public static final int ORDER = 0, HIVES = 1, FLIGHTS = 2;
    private static final int TAB_COUNT = 3;

    /** The tab open last, opened again next time. */
    private static int lastTab = ORDER;

    private BuzzerNetwork.@Nullable State state;
    private List<BuzzerStock.Entry> stock = List.of();
    private final List<BigItemStack> order = new ArrayList<>();
    private int tab = lastTab;
    private @Nullable EditBox search;
    private int scroll, hiveScroll, flightScroll, ticks, left, top;
    /** The tick the last state came in, to count the bees' time down between states. */
    private int stateTick;
    /** The bee drawn in the bee cell, made on the client once: never in the world. */
    private @Nullable CourierBee beeModel;

    public BuzzerScreen(BuzzerNetwork.State state) {
        super(Component.translatable("item.create_sticky.buzzer"));
        accept(state);
    }

    /** Opens the screen for a state the server sent, or updates the open one. */
    public static void receive(BuzzerNetwork.State state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof BuzzerScreen screen)
            screen.accept(state);
        else if (state.open())
            mc.gui.setScreen(new BuzzerScreen(state));
    }

    private void accept(BuzzerNetwork.State state) {
        this.state = state;
        stateTick = ticks;
        stock = BuzzerStock.combined(state);
        // never order more than can come
        order.removeIf(entry -> {
            entry.count = Math.min(entry.count, orderable(entry.stack));
            return entry.count <= 0;
        });
    }

    public BuzzerNetwork.@Nullable State state() {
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
        search = new EditBox(font, left + 78, top + 22, 112, 10, Component.translatable("create_sticky.buzzer.search"));
        search.setBordered(false);
        search.setTextColor(0xFFEEEEEE);
        search.setMaxLength(50);
        search.setHint(Component.translatable("create_sticky.buzzer.search").withStyle(ChatFormatting.GRAY));
        search.setValue(text);
        search.setResponder(value -> scroll = 0);
        search.visible = tab == ORDER;
        addRenderableWidget(search);
    }

    @Override
    public void tick() {
        super.tick();
        if (links().isEmpty()) {
            onClose();
            return;
        }
        // soon after opening too: the hives' networks may have only just been loaded
        if (++ticks % REFRESH_EVERY == 0 || ticks == 10)
            ClientPlayNetworking.send(new BuzzerNetwork.Refresh());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- what is linked and in stock ----

    /** The hives of the Buzzer in hand (main hand first). */
    public List<LinkedHive> links() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return List.of();
        for (InteractionHand hand : InteractionHand.values()) {
            List<LinkedHive> hives = BuzzerItem.hives(mc.player.getItemInHand(hand));
            if (!hives.isEmpty())
                return hives;
        }
        return List.of();
    }

    /** The linked hives as the server last told, in the order they were linked. */
    public List<BuzzerNetwork.Hive> hives() {
        return state == null ? List.of() : state.hives();
    }

    /** The linked hives' bees out, as the server last told: carrying something first, soonest there first. */
    public List<BuzzerNetwork.Flight> flights() {
        return state == null ? List.of() : state.flights();
    }

    /** Takes {@code pos} off the Buzzer; the screen closes when none is left. */
    public void unlink(GlobalPos pos) {
        ClientPlayNetworking.send(new BuzzerNetwork.Unlink(pos));
    }

    /** The stock matching the search: all hives together. */
    public List<BuzzerStock.Entry> shown() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty())
            return stock;
        List<BuzzerStock.Entry> shown = new ArrayList<>();
        for (BuzzerStock.Entry entry : stock)
            if (entry.stack().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
                shown.add(entry);
        return shown;
    }

    /** How many of {@code stack} hives that can reach the player have. */
    private int orderable(ItemStack stack) {
        for (BuzzerStock.Entry entry : stock)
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

    // ---- sending ----

    private @Nullable Component cannotSend() {
        if (state == null)
            return Component.translatable("create_sticky.buzzer.loading");
        if (state.hives().stream().allMatch(hive -> hive.network() < 0))
            return Component.translatable(state.hives().stream().anyMatch(BuzzerNetwork.Hive::locked)
                ? "create_sticky.buzzer.locked" : "create_sticky.buzzer.no_network");
        if (!BuzzerStock.anyReaches(state))
            return eta();
        if (order.isEmpty())
            return Component.translatable("create_sticky.buzzer.empty_order");
        return null;
    }

    public boolean send() {
        if (cannotSend() != null)
            return false;
        List<BigItemStack> items = new ArrayList<>();
        for (BigItemStack entry : order)
            items.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
        ClientPlayNetworking.send(new BuzzerNetwork.Order(items));
        order.clear();
        return true;
    }

    /**
     * How long the order takes (the slowest of the hives it comes from), or what stops it: the problem of the hive
     * nearest to making the trip when none can.
     */
    private StickyPackets.EtaReply reply() {
        if (state == null)
            return new StickyPackets.EtaReply(0, HiveEta.Problem.NO_HIVE, HiveUpgrade.COMPASS_FRAME);
        if (BuzzerStock.anyReaches(state)) {
            Map<Integer, List<BigItemStack>> parts = BuzzerStock.split(state, order);
            return new StickyPackets.EtaReply(BuzzerStock.seconds(state, parts), HiveEta.Problem.NONE,
                HiveUpgrade.COMPASS_FRAME);
        }
        BuzzerNetwork.Hive best = null;
        for (BuzzerNetwork.Hive hive : BuzzerStock.preferred(state.hives()))
            if (best == null || hive.problem().ordinal() > best.problem().ordinal())
                best = hive;
        return best == null ? new StickyPackets.EtaReply(0, HiveEta.Problem.NO_HIVE, HiveUpgrade.COMPASS_FRAME)
            : reply(best);
    }

    private static StickyPackets.EtaReply reply(BuzzerNetwork.Hive hive) {
        return new StickyPackets.EtaReply(hive.seconds(), hive.problem(), hive.needed());
    }

    private Component eta() {
        return DeliverToMe.text(reply());
    }

    /** What the screen says about the trip, empty without a state (for tests). */
    public String etaText() {
        return state == null ? "" : eta().getString();
    }

    // ---- input ----

    /**
     * Whether {@code event} is the player's Use button (a right click unless they bound it elsewhere): it adds to the
     * order. Bound to a key instead, the left button does.
     */
    private static boolean adding(MouseButtonEvent event) {
        return pressed(Minecraft.getInstance().options.keyUse, event, 0);
    }

    /**
     * Whether {@code event} is the player's Attack button (a left click unless they bound it elsewhere): it takes away
     * from the order and unlinks. Bound to a key instead, the right button does.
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
        // tabs and buttons take either
        boolean pressing = adding || removing;
        if (pressing)
            for (int i = 0; i < TAB_COUNT; i++)
                if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                    showTab(i);
                    return true;
                }
        if (tab == HIVES) {
            int row = hiveRowAt(mx, my);
            if (row >= 0) {
                BuzzerNetwork.Hive hive = hives().get(row);
                if (removing || pressing && in(mx, my, unlinkX(), rowY(row) + 5, 9, 9)) {
                    unlink(hive.pos());
                    return true;
                }
            }
            return super.mouseClicked(event, doubleClick);
        }
        boolean shift = event.hasShiftDown();
        BuzzerStock.Entry entry = stockAt(mx, my);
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
        if (tab == HIVES) {
            hiveScroll = Math.max(0, Math.min(Math.max(0, hives().size() - LIST_ROWS),
                hiveScroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (tab == FLIGHTS) {
            flightScroll = Math.max(0, Math.min(Math.max(0, flights().size() - LIST_ROWS),
                flightScroll - (int) Math.signum(scrollY)));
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

    private BuzzerStock.@Nullable Entry stockAt(double mx, double my) {
        List<BuzzerStock.Entry> shown = shown();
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

    /** The index of the linked hive whose row is under the mouse, or -1. */
    private int hiveRowAt(double mx, double my) {
        List<BuzzerNetwork.Hive> hives = hives();
        for (int i = hiveScroll; i < Math.min(hives.size(), hiveScroll + LIST_ROWS); i++)
            if (in(mx, my, left + LIST_X, rowY(i), ROW_W, ROW_H))
                return i;
        return -1;
    }

    /** The index of the bee out whose row is under the mouse, or -1. */
    private int flightRowAt(double mx, double my) {
        List<BuzzerNetwork.Flight> flights = flights();
        for (int i = flightScroll; i < Math.min(flights.size(), flightScroll + LIST_ROWS); i++)
            if (in(mx, my, left + LIST_X, top + LIST_Y + ROW_H * (i - flightScroll), ROW_W, ROW_H))
                return i;
        return -1;
    }

    private int rowY(int index) {
        return top + LIST_Y + ROW_H * (index - hiveScroll);
    }

    private int unlinkX() {
        return left + LIST_X + UNLINK_X;
    }

    private int tabX(int index) {
        return left + 28 + 24 * index;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---- drawing ----

    private void sprite(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int w, int h) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, w, h, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        // tabs behind the banner, the open one in front
        for (int i = 0; i < TAB_COUNT; i++)
            if (i != tab)
                tab(graphics, i, false);
        sprite(graphics, left, top, 0, 0, WIDTH, HEIGHT);
        tab(graphics, tab, true);

        List<BuzzerNetwork.Hive> hives = hives();
        Component title = tab == FLIGHTS
            ? Component.translatable("create_sticky.buzzer.flights_title", flights().size())
            : Component.translatable(tab == HIVES ? "create_sticky.buzzer.hives_title" : "item.create_sticky.buzzer",
                hives.size(), BuzzerItem.MAX_HIVES);
        graphics.text(font, title.getVisualOrderText(), left + (WIDTH - font.width(title)) / 2, top + 6, TITLE, false);
        honeyDrop(graphics, ticks + delta);

        super.extractRenderState(graphics, mx, my, delta);
        if (state == null)
            return;

        // network light and waiting packages, of all the hives
        boolean network = hives.stream().anyMatch(hive -> hive.network() >= 0);
        sprite(graphics, left + 43, top + 23, network ? 164 : 170, 200, 6, 6);
        String waiting = String.valueOf(hives.stream().mapToInt(BuzzerNetwork.Hive::waiting).sum());
        graphics.text(font, waiting, left + 210 - font.width(waiting) / 2, top + 22, 0xFFF0E6D2, false);

        // honey, all the hives' together
        int honey = hives.stream().mapToInt(BuzzerNetwork.Hive::honeyMb).sum();
        int capacity = hives.stream().mapToInt(BuzzerNetwork.Hive::capacityMb).sum();
        int tank = TANK_BOTTOM - TANK_TOP;
        tank(graphics, capacity <= 0 ? 0 : Math.round(tank * Math.min(1f, honey / (float) capacity)));

        if (tab == HIVES)
            hiveList(graphics, hives, mx, my);
        else if (tab == FLIGHTS)
            flightList(graphics, mx, my);
        else
            orderTab(graphics, mx, my);

        // Mechanical Bees at home in all the hives: one buzzes in the cell, or sits still with none home; then the
        // upgrades any hive has
        int bees = hives.stream().mapToInt(BuzzerNetwork.Hive::bees).sum();
        int bx = left + BEES_X, by = top + 156;
        bee(graphics, bees > 0, bx + 2, by - 1, bx + 22, by + 19, ticks + delta, mx, my);
        graphics.text(font, String.valueOf(bees), bx + 23, by + 5, DARK_TEXT, false);
        for (HiveUpgrade upgrade : HiveUpgrade.values()) {
            int ux = left + upgradeX(upgrade), uy = by + 1;
            graphics.item(new ItemStack(upgrade.item()), ux, uy);
            if (hives.stream().noneMatch(hive -> upgrade.in(hive.upgrades())))
                graphics.fill(ux, uy, ux + 16, uy + 16, 0xB0302418);
        }

        // send
        Component blocked = cannotSend();
        boolean hover = in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H);
        if (hover && blocked == null)
            sprite(graphics, left + SEND_X, top + SEND_Y, 48, 200, SEND_W, 20);
        Component send = Component.translatable("create_sticky.buzzer.send");
        graphics.text(font, send.getVisualOrderText(), left + SEND_X + 8, top + SEND_Y + 6,
            blocked == null ? 0xFF3E3E3E : 0xFF7A7A7A, false);
        StickyPackets.EtaReply reply = reply();
        Component eta = DeliverToMe.shortText(reply);
        graphics.text(font, eta.getVisualOrderText(), left + ETA_X + (ETA_W - font.width(eta)) / 2, top + ETA_Y + 2,
            reply.problem() == HiveEta.Problem.NONE ? 0xFFB6E58A : 0xFFFF9A7A, false);

        tooltips(graphics, hives, blocked, mx, my);
    }

    private void orderTab(GuiGraphicsExtractor graphics, int mx, int my) {
        List<BuzzerStock.Entry> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index >= shown.size())
                    break;
                BuzzerStock.Entry entry = shown.get(index);
                int x = left + GRID_X + 20 * c, y = top + GRID_Y + 20 * r;
                BigItemStack ordered = ordered(entry.stack());
                graphics.item(entry.stack(), x, y);
                graphics.itemDecorations(font, entry.stack(), x, y, "");
                if (entry.greyed()) {
                    // no hive that has it can fly here: dimmed, with how many there are
                    drawCount(graphics, x, y, entry.total());
                    graphics.fill(x, y, x + 16, y + 16, 0xB0302418);
                } else
                    drawCount(graphics, x, y, entry.orderable() - (ordered == null ? 0 : ordered.count));
                if (in(mx, my, x - 1, y - 1, 18, 18))
                    graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
            }
        if (shown.isEmpty()) {
            Component empty = Component.translatable(hives().stream().anyMatch(hive -> hive.network() >= 0)
                ? "create_sticky.buzzer.nothing" : "create_sticky.buzzer.no_network_short");
            graphics.text(font, empty.getVisualOrderText(), left + 128 - font.width(empty) / 2, top + 72, 0xFFD8C8B0,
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

    /**
     * Every bee out of the linked hives, a row each: what it carries (or a bee, flying empty), from which hive to where,
     * and when it gets there.
     */
    private void flightList(GuiGraphicsExtractor graphics, int mx, int my) {
        List<BuzzerNetwork.Flight> flights = flights();
        if (flights.isEmpty()) {
            Component none = Component.translatable("create_sticky.buzzer.no_flights");
            graphics.text(font, none.getVisualOrderText(), left + 128 - font.width(none) / 2, top + 72, 0xFFD8C8B0,
                false);
            return;
        }
        for (int i = flightScroll; i < Math.min(flights.size(), flightScroll + LIST_ROWS); i++) {
            BuzzerNetwork.Flight flight = flights.get(i);
            int x = left + LIST_X, y = top + LIST_Y + ROW_H * (i - flightScroll);
            sprite(graphics, x, y, 0, 224, ROW_W, ROW_H);
            boolean empty = flight.cargo().isEmpty();
            graphics.item(empty ? new ItemStack(StickyItems.MECHANICAL_BEE) : flight.cargo(), x + 2, y + 2);
            if (!empty)
                drawCount(graphics, x + 2, y + 2, flight.cargo().getCount());
            Component when = when(flight);
            int whenX = x + ROW_W - 5 - font.width(when);
            graphics.text(font, when.getVisualOrderText(), whenX, y + 6,
                flight.kind() == BuzzerNetwork.Flight.Kind.WAITING ? 0xFF4E7A1E : DARK_TEXT, false);
            int width = whenX - (x + 22) - 4;
            Component what = empty ? Component.translatable("create_sticky.buzzer.flight.empty")
                : flight.cargo().getHoverName();
            graphics.text(font, font.plainSubstrByWidth(what.getString(), width), x + 22, y + 1, DARK_TEXT, false);
            graphics.text(font, font.plainSubstrByWidth(route(flight).getString(), width), x + 22, y + 10, SOFT_TEXT,
                false);
            if (in(mx, my, x, y, ROW_W, ROW_H))
                graphics.fill(x + 1, y + 1, x + ROW_W - 1, y + ROW_H - 1, 0x20FFFFFF);
        }
    }

    /** From which hive to where: a hive's address, a player, a packager to fetch from, or home. */
    private static Component route(BuzzerNetwork.Flight flight) {
        return switch (flight.kind()) {
            case HOME -> Component.translatable("create_sticky.buzzer.flight.home", flight.hive());
            case FETCH -> Component.translatable("create_sticky.buzzer.flight.fetch", flight.hive());
            default -> Component.translatable("create_sticky.buzzer.flight.to", flight.hive(), flight.to());
        };
    }

    /** When it gets there (counted down since the server told), or that it waits there for its stack to be taken. */
    private Component when(BuzzerNetwork.Flight flight) {
        if (flight.kind() == BuzzerNetwork.Flight.Kind.WAITING)
            return Component.translatable("create_sticky.buzzer.flight.waiting");
        int seconds = flight.seconds() - (ticks - stateTick) / 20;
        return seconds <= 1 ? Component.translatable("create_sticky.buzzer.flight.now")
            : Component.literal(FlightTimes.format(seconds));
    }

    private List<Component> flightLines(BuzzerNetwork.Flight flight) {
        List<Component> lines = new ArrayList<>();
        lines.add(flight.cargo().isEmpty() ? Component.translatable("create_sticky.buzzer.flight.empty")
            : Component.literal(flight.cargo().getCount() + " ").append(flight.cargo().getHoverName()));
        lines.add(route(flight).copy().withStyle(ChatFormatting.GRAY));
        lines.add(when(flight).copy().withStyle(ChatFormatting.GOLD));
        return lines;
    }

    /** Every linked hive, a row each: what it is, where, its upgrades, honey and bees, and a button to unlink it. */
    private void hiveList(GuiGraphicsExtractor graphics, List<BuzzerNetwork.Hive> hives, int mx, int my) {
        for (int i = hiveScroll; i < Math.min(hives.size(), hiveScroll + LIST_ROWS); i++) {
            BuzzerNetwork.Hive hive = hives.get(i);
            int x = left + LIST_X, y = rowY(i);
            sprite(graphics, x, y, 0, 224, ROW_W, ROW_H);
            boolean over = in(mx, my, x, y, ROW_W, ROW_H);
            graphics.item(new ItemStack(StickyItems.APIARY), x + 2, y + 2);
            if (hive.isGone())
                graphics.fill(x + 2, y + 2, x + 18, y + 18, 0xAA2A1A1A);
            graphics.text(font, font.plainSubstrByWidth(name(hive), 74), x + 22, y + 1, DARK_TEXT, false);
            boolean reaches = BuzzerStock.reaches(hive);
            Component where = reaches ? whereShort(hive) : DeliverToMe.shortText(reply(hive));
            graphics.text(font, font.plainSubstrByWidth(where.getString(), 74), x + 22, y + 10,
                reaches ? SOFT_TEXT : RED_TEXT, false);
            for (HiveUpgrade upgrade : HiveUpgrade.values()) {
                int ux = x + 98 + 17 * upgrade.ordinal(), uy = y + 2;
                graphics.item(new ItemStack(upgrade.item()), ux, uy);
                if (!upgrade.in(hive.upgrades()))
                    graphics.fill(ux, uy, ux + 16, uy + 16, 0xB0D8B878);
            }
            // honey: a little gauge; then the bees at home
            int gauge = hive.capacityMb() <= 0 ? 0 : Math.round(14 * Math.min(1f, hive.honeyMb()
                / (float) hive.capacityMb()));
            graphics.fill(x + 150, y + 3, x + 154, y + 17, 0xFF5A3A1E);
            graphics.fill(x + 151, y + 17 - gauge, x + 153, y + 17, 0xFFF2A51F);
            String bees = String.valueOf(hive.bees());
            graphics.text(font, bees, x + 163 - font.width(bees) / 2, y + 6, DARK_TEXT, false);
            boolean overUnlink = in(mx, my, unlinkX(), y + 5, 9, 9);
            sprite(graphics, unlinkX(), y + 5, overUnlink ? 196 : 186, 224, 9, 9);
            if (over && !overUnlink)
                graphics.fill(x + 1, y + 1, x + ROW_W - 1, y + ROW_H - 1, 0x20FFFFFF);
        }
    }

    private static String name(BuzzerNetwork.Hive hive) {
        if (!hive.name().isBlank())
            return hive.name();
        BlockPos pos = hive.pos().pos();
        return Component.translatable("create_sticky.buzzer.at", pos.getX(), pos.getY(), pos.getZ()).getString();
    }

    /** How far the hive is, or which world it is in. */
    private static Component whereShort(BuzzerNetwork.Hive hive) {
        return hive.distance() >= 0 ? Component.translatable("create_sticky.buzzer.distance", hive.distance())
            : dimension(hive.pos());
    }

    /**
     * A Mechanical Bee in x0..x1, y0..y1, turned toward the mouse at mx, my (like the player in the inventory): flying
     * (wings beating, bobbing) when {@code home}, otherwise sitting still with its wings down.
     */
    private void bee(GuiGraphicsExtractor graphics, boolean home, int x0, int y0, int x1, int y1,
                     float time, int mx, int my) {
        if (beeModel == null && minecraft.level != null) {
            beeModel = StickyEntityTypes.COURIER_BEE.create(minecraft.level, EntitySpawnReason.LOAD);
            // never added to the level, but rendering asks for an id: one no real entity has
            if (beeModel != null) {
                beeModel.setId(-4200);
                beeModel.showcase();
            }
        }
        CourierBee bee = beeModel;
        if (bee == null)
            return;
        EntityRenderState render = minecraft.getEntityRenderDispatcher().getRenderer(bee).createRenderState(bee, 1);
        render.shadowPieces.clear();
        render.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        render.ageInTicks = time;
        float turn = (float) Math.atan(((x0 + x1) / 2F - mx) / 40F), lean = (float) Math.atan(((y0 + y1) / 2F - my) / 40F);
        if (render instanceof BeeRenderState state) {
            state.isOnGround = !home;
            state.bodyRot = 180 + turn * 50;
            state.yRot = 0;
            state.xRot = 0;
        }
        Quaternionf tilt = new Quaternionf().rotateX(lean * 25 * Mth.DEG_TO_RAD);
        Quaternionf rotation = new Quaternionf().rotateZ(Mth.PI).mul(tilt);
        graphics.entity(render, BEE_SCALE, new Vector3f(0, BEE_MIDDLE, 0), rotation, tilt,
            x0, y0, x1, y1);
    }

    /** Where an upgrade's icon sits: the Blaze and Chorus Frames side by side in the second cell, the Compass Frame in the third. */
    private static int upgradeX(HiveUpgrade upgrade) {
        return upgrade == HiveUpgrade.COMPASS_FRAME ? BEES_X + 2 * BEES_STEP + (BEES_W - 16) / 2
            : BEES_X + BEES_STEP + 2 + 18 * upgrade.ordinal();
    }

    /**
     * The honey in the tank, {@code filled} pixels high: Create's honey itself, moving as it does in
     * the world, with the glass's light down its left, shade down its right and a bright surface. Then the marks.
     */
    private void tank(GuiGraphicsExtractor graphics, int filled) {
        int x0 = left + TANK_X, x1 = x0 + TANK_W, bottom = top + TANK_BOTTOM, surface = bottom - filled;
        if (filled > 0) {
            TextureAtlasSprite fluid = graphics.getSprite(HONEY);
            graphics.enableScissor(x0, surface, x1, bottom);
            for (int y = bottom - 16; y > surface - 16; y -= 16)
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, fluid, x0 - 1, y, 16, 16);
            graphics.disableScissor();
            graphics.fill(x0, surface, x0 + 2, bottom, 0x38FFF4D8);
            graphics.fill(x0, surface, x0 + 1, bottom, 0x30FFFFFF);
            graphics.fill(x1 - 3, surface, x1, bottom, 0x40501800);
            graphics.fill(x1 - 1, surface, x1, bottom, 0x30501800);
            graphics.fill(x0, surface, x1, surface + 1, 0x80FFF6D0);
            graphics.fill(x0, Math.max(surface + 1, bottom - 2), x1, bottom, 0x40501800);
        }
        for (int y = TANK_TOP + 8; y < TANK_BOTTOM; y += 12)
            graphics.fill(x1 - 3, top + y, x1, top + y + 1, 0x66FFFFFF);
    }

    /** Now and then a drop of honey swells at the tip of the long drip on the left and runs down the frame. */
    private void honeyDrop(GuiGraphicsExtractor graphics, float time) {
        float round = (time % 140) / 140;
        int x = left + 26, tip = top + 29;
        if (round < 0.6F) {
            int size = 1 + Math.round(round / 0.6F * 2);
            graphics.fill(x + 1 - size / 2, tip, x + 2 + size / 2, tip + size, 0xFFF2A51F);
            graphics.fill(x + 1 - size / 2, tip, x + 1 - size / 2 + 1, tip + 1, 0xFFFFD45C);
        } else if (round < 0.8F) {
            float fall = (round - 0.6F) / 0.2F;
            int y = tip + Math.round(fall * fall * 84);
            graphics.fill(x, y, x + 3, y + 3, 0xFFF2A51F);
            graphics.fill(x, y, x + 1, y + 2, 0xFFFFD45C);
            graphics.fill(x + 2, y + 1, x + 3, y + 3, 0xFFC9700F);
        }
    }

    /** The Order tab (the Buzzer) and the Hives tab (an Apiary). */
    private void tab(GuiGraphicsExtractor graphics, int index, boolean open) {
        int x = tabX(index), y = top - TABS - (open ? 1 : 0);
        sprite(graphics, x, y, open ? 22 : 0, 200, 22, 21);
        graphics.item(new ItemStack(index == ORDER ? StickyItems.BUZZER : index == HIVES ? StickyItems.APIARY
            : StickyItems.MECHANICAL_BEE), x + 3, y + 3);
    }

    private void tooltips(GuiGraphicsExtractor graphics, List<BuzzerNetwork.Hive> hives,
                          @Nullable Component blocked, int mx, int my) {
        for (int i = 0; i < TAB_COUNT; i++)
            if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                tooltip(graphics, List.of(Component.translatable(i == ORDER ? "create_sticky.buzzer.tab_order"
                    : i == HIVES ? "create_sticky.buzzer.tab_hives" : "create_sticky.buzzer.tab_flights")), mx, my);
                return;
            }
        if (tab == FLIGHTS) {
            int row = flightRowAt(mx, my);
            if (row >= 0)
                tooltip(graphics, flightLines(flights().get(row)), mx, my);
            return;
        }
        if (tab == HIVES) {
            int row = hiveRowAt(mx, my);
            if (row >= 0) {
                hiveTooltip(graphics, hives.get(row), mx, my);
                return;
            }
        } else {
            BuzzerStock.Entry entry = stockAt(mx, my);
            if (entry != null) {
                List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, entry.stack()));
                lines.add(Component.translatable("create_sticky.buzzer.in_stock", entry.orderable())
                    .withStyle(ChatFormatting.GOLD));
                if (entry.blocked() != null) {
                    // some (or all) of it is at a hive that can't fly here: why
                    lines.add(Component.translatable(entry.greyed() ? "create_sticky.buzzer.cannot_reach"
                            : "create_sticky.buzzer.more_cannot_reach", entry.total() - entry.orderable(),
                        name(entry.blocked())).withStyle(ChatFormatting.RED));
                    lines.add(DeliverToMe.text(reply(entry.blocked())).copy().withStyle(ChatFormatting.GRAY));
                }
                if (!entry.greyed())
                    lines.add(Component.translatable("create_sticky.buzzer.stock_hint")
                        .withStyle(ChatFormatting.DARK_GRAY));
                tooltip(graphics, lines, mx, my);
                return;
            }
            BigItemStack ordered = orderAt(mx, my);
            if (ordered != null) {
                List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, ordered.stack));
                lines.add(Component.translatable("create_sticky.buzzer.ordered_count", ordered.count)
                    .withStyle(ChatFormatting.GOLD));
                lines.add(Component.translatable("create_sticky.buzzer.order_hint").withStyle(ChatFormatting.DARK_GRAY));
                tooltip(graphics, lines, mx, my);
                return;
            }
        }
        if (in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H)) {
            tooltip(graphics, List.of(blocked != null ? blocked.copy().withStyle(ChatFormatting.RED) : eta()), mx, my);
            return;
        }
        if (in(mx, my, left + 37, top + 17, 18, 18)) {
            boolean network = hives.stream().anyMatch(hive -> hive.network() >= 0);
            tooltip(graphics, List.of(Component.translatable(network ? "create_sticky.buzzer.network"
                : "create_sticky.buzzer.no_network")), mx, my);
            return;
        }
        if (in(mx, my, left + 201, top + 19, 19, 14)) {
            tooltip(graphics, List.of(Component.translatable("create_sticky.buzzer.waiting",
                hives.stream().mapToInt(BuzzerNetwork.Hive::waiting).sum())), mx, my);
            return;
        }
        if (in(mx, my, left + TANK_X - 3, top + TANK_TOP - 2, TANK_W + 6, TANK_BOTTOM - TANK_TOP + 4)) {
            tooltip(graphics, List.of(Component.translatable("create_sticky.buzzer.honey",
                hives.stream().mapToInt(BuzzerNetwork.Hive::honeyMb).sum(),
                hives.stream().mapToInt(BuzzerNetwork.Hive::capacityMb).sum())), mx, my);
            return;
        }
        if (in(mx, my, left + BEES_X, top + 156, BEES_W, 18)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("create_sticky.buzzer.bees",
                hives.stream().mapToInt(BuzzerNetwork.Hive::bees).sum()));
            int out = hives.stream().mapToInt(BuzzerNetwork.Hive::out).sum();
            if (out > 0)
                lines.add(Component.translatable("create_sticky.buzzer.out", out).withStyle(ChatFormatting.GRAY));
            tooltip(graphics, lines, mx, my);
            return;
        }
        for (HiveUpgrade upgrade : HiveUpgrade.values())
            if (in(mx, my, left + upgradeX(upgrade), top + 157, 16, 16)) {
                List<Component> lines = new ArrayList<>();
                lines.add(upgrade.displayName());
                List<String> fitted = hives.stream().filter(hive -> upgrade.in(hive.upgrades()))
                    .map(BuzzerScreen::name).toList();
                lines.add((fitted.isEmpty() ? Component.translatable("create_sticky.buzzer.not_fitted")
                    : Component.translatable("create_sticky.buzzer.fitted_in", String.join(", ", fitted)))
                    .withStyle(ChatFormatting.GRAY));
                tooltip(graphics, lines, mx, my);
                return;
            }
    }

    /** All that is known of a linked hive. */
    private void hiveTooltip(GuiGraphicsExtractor graphics, BuzzerNetwork.Hive hive, int mx, int my) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(name(hive)).withStyle(ChatFormatting.GOLD));
        BlockPos pos = hive.pos().pos();
        lines.add(Component.translatable("create_sticky.buzzer.where", pos.getX(), pos.getY(), pos.getZ(),
            dimension(hive.pos())).withStyle(ChatFormatting.GRAY));
        if (hive.isGone()) {
            lines.add(Component.translatable("create_sticky.buzzer.gone").withStyle(ChatFormatting.RED));
        } else {
            if (hive.distance() >= 0)
                lines.add(Component.translatable("create_sticky.buzzer.distance", hive.distance())
                    .withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(hive.locked() ? "create_sticky.buzzer.locked"
                    : hive.network() >= 0 ? "create_sticky.buzzer.network" : "create_sticky.buzzer.no_network")
                .withStyle(hive.network() >= 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
            lines.add(Component.translatable("create_sticky.buzzer.bees", hive.bees()));
            if (hive.out() > 0)
                lines.add(Component.translatable("create_sticky.buzzer.out", hive.out()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("create_sticky.buzzer.honey", hive.honeyMb(), hive.capacityMb()));
            lines.add(Component.translatable("create_sticky.buzzer.waiting", hive.waiting()));
            List<String> fitted = new ArrayList<>();
            for (HiveUpgrade upgrade : HiveUpgrade.values())
                if (upgrade.in(hive.upgrades()))
                    fitted.add(upgrade.displayName().getString());
            lines.add(Component.translatable("create_sticky.buzzer.upgrades",
                fitted.isEmpty() ? "-" : String.join(", ", fitted)).withStyle(ChatFormatting.GRAY));
            lines.add(DeliverToMe.text(reply(hive)).copy().withStyle(BuzzerStock.reaches(hive) ? ChatFormatting.GREEN
                : ChatFormatting.RED));
        }
        lines.add(Component.translatable("create_sticky.buzzer.unlink_hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip(graphics, lines, mx, my);
    }

    private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines, int mx, int my) {
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }

    private static Component dimension(GlobalPos pos) {
        Identifier id = pos.dimension().identifier();
        return Component.translatableWithFallback("create_sticky.dimension." + id.getPath(), id.toString());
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
