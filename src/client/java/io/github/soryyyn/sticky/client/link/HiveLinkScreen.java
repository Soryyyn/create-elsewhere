package io.github.soryyyn.sticky.client.link;

import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.client.ticker.DeliverToMe;
import io.github.soryyyn.sticky.link.HiveLinkItem;
import io.github.soryyyn.sticky.link.HiveLinkNetwork;
import io.github.soryyyn.sticky.link.LinkedHive;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.ticker.HiveEta;
import io.github.soryyyn.sticky.ticker.StickyPackets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.entity.state.BeeRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The Hive Link's order screen, laid out like Create's Stock Keeper: tabs for the linked hives, the hive's network
 * stock to pick from, the order, the hive's honey and bees, and Send to me. Its art is
 * {@code create_sticky:textures/gui/hive_link.png}, screen at the top, sprites below it.
 */
public class HiveLinkScreen extends Screen {
    public static final Identifier TEXTURE = CreateSticky.asResource("textures/gui/hive_link.png");
    private static final int WIDTH = 256, HEIGHT = 196, TABS = 18;
    private static final int COLS = 9, ROWS = 4, ORDER_SLOTS = 9;
    private static final int GRID_X = 39, GRID_Y = 40, ORDER_Y = 123;
    private static final int SEND_X = 160, SEND_Y = 155, SEND_W = 70, SEND_H = 19;
    /** The plaque under Send to me where the flight time goes. */
    private static final int ETA_X = 161, ETA_Y = 178, ETA_W = 65;
    /** The bee cells, one per {@link BeeVariant.Kind}, each with a live bee of that kind buzzing in it. */
    private static final int BEES_X = 36, BEES_STEP = 40, BEES_W = 38;
    /**
     * The bees' size in the cells (pixels per block) and the height of their middle above their feet in blocks (a bee
     * hovers above its hitbox, wings and antennae higher still).
     */
    private static final float BEE_SCALE = 17, BEE_MIDDLE = 0.43F;
    /** What the tank shows: Create's honey, or the Royal Jelly recoloured from it, both animated. */
    private static final SpriteId HONEY = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/honey_still"));
    private static final SpriteId ROYAL_JELLY = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/honey_still_royal_jelly"));
    private static final int TANK_X = 6, TANK_TOP = 38, TANK_BOTTOM = 114, TANK_W = 14;
    private static final int REFRESH_EVERY = 40;
    private static final int TITLE = 0xFF3D3C48, DARK_TEXT = 0xFF4A3A2A;

    /** The hive picked last, opened again next time. */
    private static @Nullable GlobalPos lastHive;

    private final Map<GlobalPos, HiveLinkNetwork.State> states = new HashMap<>();
    private final List<BigItemStack> order = new ArrayList<>();
    private GlobalPos hive;
    private @Nullable EditBox search;
    private int scroll, ticks, left, top;
    /** The bees drawn in the bee cells, made on the client once per variant: never in the world. */
    private final Map<BeeVariant, Bee> beeModels = new EnumMap<>(BeeVariant.class);

    public HiveLinkScreen(HiveLinkNetwork.State state) {
        super(Component.translatable("item.create_sticky.hive_link"));
        hive = state.hive();
        states.put(hive, state);
        if (lastHive != null && !lastHive.equals(hive) && links().stream().anyMatch(l -> l.pos().equals(lastHive)))
            select(lastHive);
    }

    /** Opens the screen for a state the server sent, or updates the open one. */
    public static void receive(HiveLinkNetwork.State state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof HiveLinkScreen screen)
            screen.accept(state);
        else if (state.open())
            mc.gui.setScreen(new HiveLinkScreen(state));
    }

    private void accept(HiveLinkNetwork.State state) {
        states.put(state.hive(), state);
        if (!state.hive().equals(hive))
            return;
        // never order more than there is
        order.removeIf(entry -> {
            int stock = stockOf(entry.stack);
            entry.count = Math.min(entry.count, stock);
            return entry.count <= 0;
        });
    }

    public HiveLinkNetwork.@Nullable State state() {
        return states.get(hive);
    }

    public GlobalPos hive() {
        return hive;
    }

    public List<BigItemStack> order() {
        return order;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT + TABS) / 2;
        String text = search == null ? "" : search.getValue();
        search = new EditBox(font, left + 78, top + 22, 112, 10, Component.translatable("create_sticky.hive_link.search"));
        search.setBordered(false);
        search.setTextColor(0xFFEEEEEE);
        search.setMaxLength(50);
        search.setHint(Component.translatable("create_sticky.hive_link.search").withStyle(ChatFormatting.GRAY));
        search.setValue(text);
        search.setResponder(value -> scroll = 0);
        addRenderableWidget(search);
    }

    @Override
    public void tick() {
        super.tick();
        if (links().stream().noneMatch(link -> link.pos().equals(hive))) {
            onClose();
            return;
        }
        // soon after opening too: the hive's network may have only just been loaded
        if (++ticks % REFRESH_EVERY == 0 || ticks == 10)
            ClientPlayNetworking.send(new HiveLinkNetwork.Refresh(hive));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- what is linked and in stock ----

    /** The hives of the Hive Link in hand (main hand first). */
    public List<LinkedHive> links() {
        // the static instance: the field is still null in the constructor
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return List.of();
        for (InteractionHand hand : InteractionHand.values()) {
            List<LinkedHive> hives = HiveLinkItem.hives(mc.player.getItemInHand(hand));
            if (!hives.isEmpty())
                return hives;
        }
        return List.of();
    }

    public void select(GlobalPos pos) {
        if (pos.equals(hive))
            return;
        hive = pos;
        lastHive = pos;
        order.clear();
        scroll = 0;
        ClientPlayNetworking.send(new HiveLinkNetwork.Refresh(pos));
    }

    /** Takes {@code pos} off the Hive Link; the screen moves to another hive, or closes without one. */
    public void unlink(GlobalPos pos) {
        ClientPlayNetworking.send(new HiveLinkNetwork.Unlink(pos));
        states.remove(pos);
        if (!pos.equals(hive))
            return;
        links().stream().map(LinkedHive::pos).filter(other -> !other.equals(pos)).findFirst()
            .ifPresentOrElse(this::select, this::onClose);
    }

    /** The hive is gone, or carried (Carry On): no stock, a dark tab. */
    private boolean gone(HiveLinkNetwork.@Nullable State state) {
        return state != null && (state.problem() == HiveEta.Problem.NO_HIVE || state.problem() == HiveEta.Problem.CARRIED);
    }

    private static String goneKey(HiveLinkNetwork.State state) {
        return state.problem() == HiveEta.Problem.CARRIED ? "create_sticky.hive_link.carried" : "create_sticky.hive_link.gone";
    }

    /** The network stock matching the search. */
    public List<BigItemStack> shown() {
        HiveLinkNetwork.State state = state();
        if (state == null)
            return List.of();
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty())
            return state.stock();
        List<BigItemStack> shown = new ArrayList<>();
        for (BigItemStack entry : state.stock())
            if (entry.stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))
                shown.add(entry);
        return shown;
    }

    private int stockOf(ItemStack stack) {
        HiveLinkNetwork.State state = state();
        if (state != null)
            for (BigItemStack entry : state.stock())
                if (ItemStack.isSameItemSameComponents(entry.stack, stack))
                    return entry.count;
        return 0;
    }

    private @Nullable BigItemStack ordered(ItemStack stack) {
        for (BigItemStack entry : order)
            if (ItemStack.isSameItemSameComponents(entry.stack, stack))
                return entry;
        return null;
    }

    /** Changes how many of {@code stack} are ordered, within the stock and the order's slots. */
    public void changeOrder(ItemStack stack, int by) {
        BigItemStack entry = ordered(stack);
        if (entry == null) {
            if (by <= 0 || order.size() >= ORDER_SLOTS)
                return;
            entry = new BigItemStack(stack.copyWithCount(1), 0);
            order.add(entry);
        }
        entry.count = Math.max(0, Math.min(stockOf(stack), entry.count + by));
        if (entry.count == 0)
            order.remove(entry);
    }

    // ---- sending ----

    private @Nullable Component cannotSend() {
        HiveLinkNetwork.State state = state();
        if (state == null)
            return Component.translatable("create_sticky.hive_link.loading");
        if (!state.hasNetwork())
            return Component.translatable("create_sticky.hive_link.no_network");
        if (state.problem() == HiveEta.Problem.NO_BEE || gone(state))
            return eta(state);
        if (order.isEmpty())
            return Component.translatable("create_sticky.hive_link.empty_order");
        return null;
    }

    public boolean send() {
        if (cannotSend() != null)
            return false;
        List<BigItemStack> items = new ArrayList<>();
        for (BigItemStack entry : order)
            items.add(new BigItemStack(entry.stack.copyWithCount(1), entry.count));
        ClientPlayNetworking.send(new HiveLinkNetwork.Order(hive, items));
        order.clear();
        return true;
    }

    private static StickyPackets.EtaReply reply(HiveLinkNetwork.State state) {
        return new StickyPackets.EtaReply(state.seconds(), state.problem(), state.needed());
    }

    private static Component eta(HiveLinkNetwork.State state) {
        return DeliverToMe.text(reply(state));
    }

    /** What the screen says about the trip, empty without a state (for tests). */
    public String etaText() {
        HiveLinkNetwork.State state = state();
        return state == null ? "" : eta(state).getString();
    }

    // ---- input ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        boolean shift = event.hasShiftDown();
        List<LinkedHive> links = links();
        for (int i = 0; i < links.size(); i++)
            if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                if (event.button() == 1)
                    unlink(links.get(i).pos());
                else
                    select(links.get(i).pos());
                return true;
            }
        BigItemStack stock = stockAt(mx, my);
        if (stock != null) {
            int step = shift ? stock.stack.getMaxStackSize() : 1;
            changeOrder(stock.stack, event.button() == 1 ? -step : step);
            return true;
        }
        BigItemStack ordered = orderAt(mx, my);
        if (ordered != null) {
            int step = shift ? ordered.count : 1;
            changeOrder(ordered.stack, event.button() == 1 ? step : -step);
            return true;
        }
        if (in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H)) {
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
        int rows = (shown().size() + COLS - 1) / COLS;
        scroll = Math.max(0, Math.min(Math.max(0, rows - ROWS), scroll - (int) Math.signum(scrollY)));
        return true;
    }

    private @Nullable BigItemStack stockAt(double mx, double my) {
        List<BigItemStack> shown = shown();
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
        HiveLinkNetwork.State state = state();
        List<LinkedHive> links = links();
        // tabs behind the banner, the open one in front
        for (int i = 0; i < links.size(); i++)
            if (!links.get(i).pos().equals(hive))
                tab(graphics, i, false);
        sprite(graphics, left, top, 0, 0, WIDTH, HEIGHT);
        for (int i = 0; i < links.size(); i++)
            if (links.get(i).pos().equals(hive))
                tab(graphics, i, true);

        Component title = state == null || state.name().isBlank()
            ? Component.translatable("block.create_sticky.apiary")
            : Component.literal(state.name());
        graphics.text(font, title.getVisualOrderText(), left + (WIDTH - font.width(title)) / 2, top + 6, TITLE, false);
        honeyDrop(graphics, ticks + delta);

        super.extractRenderState(graphics, mx, my, delta);
        if (state == null)
            return;

        // network light and waiting packages
        sprite(graphics, left + 43, top + 23, state.hasNetwork() ? 164 : 170, 200, 6, 6);
        String waiting = String.valueOf(state.waiting());
        graphics.text(font, waiting, left + 210 - font.width(waiting) / 2, top + 22, 0xFFF0E6D2, false);

        // honey
        int tank = TANK_BOTTOM - TANK_TOP;
        int filled = state.capacityMb() <= 0 ? 0 : Math.round(tank * Math.min(1f, state.honeyMb() / (float) state.capacityMb()));
        tank(graphics, filled, state.royal());

        // stock
        List<BigItemStack> shown = shown();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int index = (scroll + r) * COLS + c;
                if (index >= shown.size())
                    break;
                BigItemStack entry = shown.get(index);
                int x = left + GRID_X + 20 * c, y = top + GRID_Y + 20 * r;
                BigItemStack ordered = ordered(entry.stack);
                int remaining = entry.count - (ordered == null ? 0 : ordered.count);
                graphics.item(entry.stack, x, y);
                graphics.itemDecorations(font, entry.stack, x, y, count(remaining));
                if (in(mx, my, x - 1, y - 1, 18, 18))
                    graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
            }
        if (shown.isEmpty()) {
            Component empty = Component.translatable(gone(state) ? goneKey(state)
                : state.hasNetwork() ? "create_sticky.hive_link.nothing" : "create_sticky.hive_link.no_network_short");
            graphics.text(font, empty.getVisualOrderText(), left + 128 - font.width(empty) / 2, top + 72, 0xFFD8C8B0, false);
        }

        // order
        for (int i = 0; i < order.size(); i++) {
            BigItemStack entry = order.get(i);
            int x = left + GRID_X + 20 * i, y = top + ORDER_Y;
            graphics.item(entry.stack, x, y);
            graphics.itemDecorations(font, entry.stack, x, y, count(entry.count));
            if (in(mx, my, x - 1, y - 1, 18, 18))
                graphics.fill(x, y, x + 16, y + 16, 0x60FFFFFF);
        }

        // bees at home, by kind (crimson and warped bees both count as Nether bees): a bee of the kind buzzes in its
        // cell, the variant the hive has most of; with none at home it sits still
        for (BeeVariant.Kind kind : BeeVariant.Kind.values()) {
            int k = kind.ordinal(), x = left + BEES_X + BEES_STEP * k, y = top + 156;
            int count = bees(state, kind);
            BeeVariant look = kind.variants().getFirst();
            for (BeeVariant variant : kind.variants())
                if (state.bees(variant) > state.bees(look))
                    look = variant;
            bee(graphics, look, count > 0, x + 2, y - 1, x + 22, y + 19, ticks + delta + k * 13, mx, my);
            graphics.text(font, String.valueOf(count), x + 23, y + 5, DARK_TEXT, false);
        }

        // send
        Component blocked = cannotSend();
        boolean hover = in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H);
        if (hover && blocked == null)
            sprite(graphics, left + SEND_X, top + SEND_Y, 48, 200, SEND_W, 20);
        Component send = Component.translatable("create_sticky.hive_link.send");
        graphics.text(font, send.getVisualOrderText(), left + SEND_X + 8, top + SEND_Y + 6,
            blocked == null ? 0xFF3E3E3E : 0xFF7A7A7A, false);
        Component eta = DeliverToMe.shortText(reply(state));
        graphics.text(font, eta.getVisualOrderText(), left + ETA_X + (ETA_W - font.width(eta)) / 2, top + ETA_Y + 2,
            state.problem() == HiveEta.Problem.NONE ? 0xFFB6E58A : 0xFFFF9A7A, false);

        tooltips(graphics, state, links, blocked, mx, my);
    }

    /**
     * A bee of {@code variant} in x0..x1, y0..y1, turned toward the mouse at mx, my (like the player in the
     * inventory): flying (wings beating, bobbing) when {@code home}, otherwise sitting still with its wings down.
     */
    private void bee(GuiGraphicsExtractor graphics, BeeVariant variant, boolean home, int x0, int y0, int x1, int y1,
                     float time, int mx, int my) {
        Bee bee = beeModels.computeIfAbsent(variant, v -> {
            Bee made = minecraft.level == null ? null : EntityTypes.BEE.create(minecraft.level, EntitySpawnReason.LOAD);
            if (made != null) {
                // never added to the level, but rendering asks for an id: one no real entity has
                made.setId(-4200 - v.ordinal());
                Bees.setVariant(made, v);
            }
            return made;
        });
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

    /**
     * The honey in the tank, {@code filled} pixels high: Create's honey itself (or Royal Jelly), moving as it does in
     * the world, with the glass's light down its left, shade down its right and a bright surface. Then the marks.
     */
    private void tank(GuiGraphicsExtractor graphics, int filled, boolean royal) {
        int x0 = left + TANK_X, x1 = x0 + TANK_W, bottom = top + TANK_BOTTOM, surface = bottom - filled;
        if (filled > 0) {
            TextureAtlasSprite fluid = graphics.getSprite(royal ? ROYAL_JELLY : HONEY);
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

    private void tab(GuiGraphicsExtractor graphics, int index, boolean open) {
        int x = tabX(index), y = top - TABS - (open ? 1 : 0);
        sprite(graphics, x, y, open ? 22 : 0, 200, 22, 21);
        graphics.item(new ItemStack(StickyItems.APIARY), x + 3, y + 3);
        List<LinkedHive> links = links();
        if (index < links.size() && gone(states.get(links.get(index).pos())))
            graphics.fill(x + 3, y + 3, x + 19, y + 19, 0xAA2A1A1A);
    }

    private void tooltips(GuiGraphicsExtractor graphics, HiveLinkNetwork.State state, List<LinkedHive> links,
                          @Nullable Component blocked, int mx, int my) {
        for (int i = 0; i < links.size(); i++)
            if (in(mx, my, tabX(i), top - TABS - 1, 22, 21)) {
                LinkedHive link = links.get(i);
                HiveLinkNetwork.State known = states.get(link.pos());
                List<Component> lines = new ArrayList<>();
                lines.add(known != null && !known.name().isBlank() ? Component.literal(known.name())
                    : HiveLinkItem.describe(link));
                BlockPos pos = link.pos().pos();
                lines.add(Component.translatable("create_sticky.hive_link.where", pos.getX(), pos.getY(), pos.getZ(),
                    dimension(link.pos())).withStyle(ChatFormatting.GRAY));
                if (gone(known))
                    lines.add(Component.translatable(goneKey(known)).withStyle(ChatFormatting.RED));
                lines.add(Component.translatable("create_sticky.hive_link.unlink_hint").withStyle(ChatFormatting.DARK_GRAY));
                tooltip(graphics, lines, mx, my);
                return;
            }
        BigItemStack stock = stockAt(mx, my);
        if (stock != null) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, stock.stack));
            lines.add(Component.translatable("create_sticky.hive_link.in_stock", stock.count).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("create_sticky.hive_link.stock_hint").withStyle(ChatFormatting.DARK_GRAY));
            tooltip(graphics, lines, mx, my);
            return;
        }
        BigItemStack ordered = orderAt(mx, my);
        if (ordered != null) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, ordered.stack));
            lines.add(Component.translatable("create_sticky.hive_link.ordered_count", ordered.count).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("create_sticky.hive_link.order_hint").withStyle(ChatFormatting.DARK_GRAY));
            tooltip(graphics, lines, mx, my);
            return;
        }
        if (in(mx, my, left + SEND_X, top + SEND_Y, SEND_W, SEND_H)) {
            tooltip(graphics, List.of(blocked != null ? blocked.copy().withStyle(ChatFormatting.RED) : eta(state)), mx, my);
            return;
        }
        if (in(mx, my, left + 37, top + 17, 18, 18)) {
            tooltip(graphics, List.of(Component.translatable(state.hasNetwork() ? "create_sticky.hive_link.network"
                : "create_sticky.hive_link.no_network")), mx, my);
            return;
        }
        if (in(mx, my, left + 201, top + 19, 19, 14)) {
            tooltip(graphics, List.of(Component.translatable("create_sticky.hive_link.waiting", state.waiting())), mx, my);
            return;
        }
        if (in(mx, my, left + TANK_X - 3, top + TANK_TOP - 2, TANK_W + 6, TANK_BOTTOM - TANK_TOP + 4)) {
            tooltip(graphics, List.of(Component.translatable(state.royal() ? "create_sticky.hive_link.royal_jelly"
                : "create_sticky.hive_link.honey", state.honeyMb(), state.capacityMb())), mx, my);
            return;
        }
        for (BeeVariant.Kind kind : BeeVariant.Kind.values())
            if (in(mx, my, left + BEES_X + BEES_STEP * kind.ordinal(), top + 156, BEES_W, 18)) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable("create_sticky.hive_link.bees", kind.displayName(), bees(state, kind)));
                if (kind.variants().size() > 1)
                    for (BeeVariant variant : kind.variants())
                        if (state.bees(variant) > 0)
                            lines.add(Component.translatable("create_sticky.hive_link.bees", variant.displayName(),
                                state.bees(variant)).withStyle(ChatFormatting.GRAY));
                if (state.out() > 0)
                    lines.add(Component.translatable("create_sticky.hive_link.out", state.out())
                        .withStyle(ChatFormatting.GRAY));
                tooltip(graphics, lines, mx, my);
                return;
            }
    }

    private static int bees(HiveLinkNetwork.State state, BeeVariant.Kind kind) {
        return kind.variants().stream().mapToInt(state::bees).sum();
    }

    private void tooltip(GuiGraphicsExtractor graphics, List<Component> lines, int mx, int my) {
        graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }

    private static Component dimension(GlobalPos pos) {
        Identifier id = pos.dimension().identifier();
        return Component.translatableWithFallback("create_sticky.dimension." + id.getPath(), id.toString());
    }

    private static String count(int count) {
        if (count < 1000)
            return String.valueOf(count);
        if (count < 1_000_000)
            return (count / 100) / 10f + "k";
        return (count / 100_000) / 10f + "m";
    }
}
