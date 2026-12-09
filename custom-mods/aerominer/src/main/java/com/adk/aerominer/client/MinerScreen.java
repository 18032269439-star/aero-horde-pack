package com.adk.aerominer.client;

import com.adk.aerominer.Actions;
import com.adk.aerominer.DigitalMinerBlockEntity;
import com.adk.aerominer.MinerConfig;
import com.adk.aerominer.MinerFilter;
import com.adk.aerominer.MinerMenu;
import com.adk.aerominer.network.MinerActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class MinerScreen extends AbstractContainerScreen<MinerMenu> {
    private static final int RX = 182; // 右侧面板起点
    private static final int ROWS = 6;
    private static final int GHOST_RX = 8, GHOST_RY = 90; // 替换为（幽灵格）
    private static final int SAMPLE_X = RX, SAMPLE_Y = 116; // 过滤样本（幽灵格，仅客户端）

    private EditBox radiusBox, minYBox, maxYBox, filterBox;
    private Button startBtn, stopBtn, resetBtn, applyBtn, silkBtn, inverseBtn, ejectBtn, chunkBtn, addBtn, nextTagBtn, oresBtn, clearBtn;
    private final List<Button> removeBtns = new ArrayList<>();
    private int scroll;
    private int tagCycle;

    public MinerScreen(MinerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 400;
        imageHeight = 236;
    }

    private DigitalMinerBlockEntity be() { return menu.be; }

    private void send(int action, String arg) {
        if (be() == null) return;
        PacketDistributor.sendToServer(new MinerActionPayload(be().getBlockPos(), action, arg == null ? "" : arg));
    }

    private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
        return Component.translatable("gui.aerominer." + key, args);
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        startBtn = addRenderableWidget(Button.builder(t("start"), b -> send(Actions.START, "")).bounds(x + RX, y + 62, 44, 14).build());
        stopBtn = addRenderableWidget(Button.builder(t("stop"), b -> send(Actions.STOP, "")).bounds(x + RX + 48, y + 62, 44, 14).build());
        resetBtn = addRenderableWidget(Button.builder(t("reset"), b -> send(Actions.RESET, "")).bounds(x + RX + 96, y + 62, 44, 14).build());
        resetBtn.setTooltip(Tooltip.create(t("reset.tip")));

        radiusBox = numberBox(x + RX + 26, y + 80);
        minYBox = numberBox(x + RX + 86, y + 80);
        maxYBox = numberBox(x + RX + 146, y + 80);
        radiusBox.setTooltip(Tooltip.create(t("radius.tip", MinerConfig.MAX_RADIUS.get())));
        if (be() != null) {
            radiusBox.setValue(String.valueOf(be().radius));
            minYBox.setValue(String.valueOf(be().minY));
            maxYBox.setValue(String.valueOf(be().maxY));
        }
        applyBtn = addRenderableWidget(Button.builder(t("apply"), b -> send(Actions.SET_RANGE,
                radiusBox.getValue() + "," + minYBox.getValue() + "," + maxYBox.getValue())).bounds(x + RX + 178, y + 79, 32, 14).build());

        silkBtn = addRenderableWidget(Button.builder(Component.empty(), b -> send(Actions.TOGGLE_SILK, "")).bounds(x + RX, y + 98, 51, 14).build());
        inverseBtn = addRenderableWidget(Button.builder(Component.empty(), b -> send(Actions.TOGGLE_INVERSE, "")).bounds(x + RX + 53, y + 98, 51, 14).build());
        ejectBtn = addRenderableWidget(Button.builder(Component.empty(), b -> send(Actions.TOGGLE_EJECT, "")).bounds(x + RX + 106, y + 98, 51, 14).build());
        chunkBtn = addRenderableWidget(Button.builder(Component.empty(), b -> send(Actions.TOGGLE_CHUNK, "")).bounds(x + RX + 159, y + 98, 51, 14).build());
        silkBtn.setTooltip(Tooltip.create(t("silk.tip")));
        inverseBtn.setTooltip(Tooltip.create(t("inverse.tip")));
        ejectBtn.setTooltip(Tooltip.create(t("eject.tip")));
        chunkBtn.setTooltip(Tooltip.create(t("chunk.tip")));

        filterBox = new EditBox(font, x + RX + 20, y + 118, 108, 12, t("filter"));
        filterBox.setMaxLength(128);
        filterBox.setHint(t("filter.hint").withStyle(ChatFormatting.DARK_GRAY));
        filterBox.setTooltip(Tooltip.create(t("filter.tip")));
        addRenderableWidget(filterBox);
        addBtn = addRenderableWidget(Button.builder(t("add"), b -> {
            if (!filterBox.getValue().isBlank()) { send(Actions.ADD_FILTER, filterBox.getValue()); filterBox.setValue(""); }
        }).bounds(x + RX + 132, y + 116, 36, 14).build());
        nextTagBtn = addRenderableWidget(Button.builder(t("next_tag"), b -> cycleTag()).bounds(x + RX + 172, y + 116, 38, 14).build());
        nextTagBtn.setTooltip(Tooltip.create(t("next_tag.tip")));
        oresBtn = addRenderableWidget(Button.builder(t("preset_ores"), b -> send(Actions.ADD_FILTER, "#c:ores")).bounds(x + RX, y + 134, 56, 14).build());
        oresBtn.setTooltip(Tooltip.create(t("preset_ores.tip")));
        clearBtn = addRenderableWidget(Button.builder(t("clear"), b -> send(Actions.CLEAR_FILTERS, "")).bounds(x + RX + 60, y + 134, 40, 14).build());

        removeBtns.clear();
        for (int i = 0; i < ROWS; i++) {
            final int row = i;
            Button rb = addRenderableWidget(Button.builder(Component.literal("×"), b -> send(Actions.REMOVE_FILTER, String.valueOf(scroll + row)))
                    .bounds(x + RX + 198, y + 153 + i * 13, 12, 12).build());
            rb.setTooltip(Tooltip.create(t("remove")));
            removeBtns.add(rb);
        }
        updateWidgets();
    }

    // ---- 样本格 / 替换格（幽灵格）：鼠标点击和 JEI 拖入都走这里 ----

    public int guiLeft() { return leftPos; }
    public int guiTop() { return topPos; }

    public static int sampleX() { return SAMPLE_X; }
    public static int sampleY() { return SAMPLE_Y; }
    public static int ghostReplaceX() { return GHOST_RX; }
    public static int ghostReplaceY() { return GHOST_RY; }

    public ItemStack sampleStack() {
        DigitalMinerBlockEntity be = be();
        return be != null && be.sampleItem != null ? new ItemStack(be.sampleItem) : ItemStack.EMPTY;
    }

    /** 设置样本格（空 = 清空），同步到服务端并保存 */
    public void setSample(ItemStack stack) {
        DigitalMinerBlockEntity be = be();
        if (be == null) return;
        if (stack == null || stack.isEmpty()) {
            be.sampleItem = null;
            send(Actions.SET_SAMPLE, "");
            return;
        }
        be.sampleItem = stack.getItem();
        tagCycle = -1;
        filterBox.setValue(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        send(Actions.SET_SAMPLE, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /** 设置「替换为」幽灵格（空 = 取消）；只接受能放置的方块物品 */
    public boolean setReplaceGhost(ItemStack stack) {
        DigitalMinerBlockEntity be = be();
        if (be == null) return false;
        if (stack == null || stack.isEmpty()) {
            be.replaceItem = null;
            send(Actions.SET_REPLACE, "");
            return true;
        }
        if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem)) return false;
        be.replaceItem = stack.getItem();
        send(Actions.SET_REPLACE, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return true;
    }

    private EditBox numberBox(int x, int y) {
        EditBox b = new EditBox(font, x, y, 30, 12, Component.empty());
        b.setMaxLength(5);
        b.setFilter(s -> s.isEmpty() || s.equals("-") || s.matches("-?\\d{1,4}"));
        addRenderableWidget(b);
        return b;
    }

    private void cycleTag() {
        ItemStack sample = sampleStack();
        if (sample.isEmpty()) return;
        List<TagKey<Item>> tags = sample.getTags().toList();
        if (tags.isEmpty()) return;
        tagCycle = (tagCycle + 1) % tags.size();
        filterBox.setValue("#" + tags.get(tagCycle).location());
    }

    private void updateWidgets() {
        DigitalMinerBlockEntity be = be();
        if (be == null) return;
        boolean running = menu.data.get(14) != 0;
        startBtn.active = !running;
        stopBtn.active = running;
        applyBtn.active = !running;
        inverseBtn.active = !running;
        addBtn.active = !running;
        oresBtn.active = !running;
        clearBtn.active = !running && !be.filters.isEmpty();
        silkBtn.setMessage(t("silk").append(onOff(be.silkTouch)));
        inverseBtn.setMessage(t("inverse").append(onOff(be.inverse)));
        ejectBtn.setMessage(t("eject").append(onOff(be.autoEject)));
        chunkBtn.setMessage(t("chunk").append(onOff(be.chunkLoad)));
        int n = be.filters.size();
        if (scroll > Math.max(0, n - ROWS)) scroll = Math.max(0, n - ROWS);
        for (int i = 0; i < ROWS; i++) {
            Button rb = removeBtns.get(i);
            rb.visible = scroll + i < n;
            rb.active = !running;
        }
    }

    private static Component onOff(boolean b) {
        return b ? Component.literal("开").withStyle(ChatFormatting.GREEN) : Component.literal("关").withStyle(ChatFormatting.RED);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateWidgets();
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        // 外框
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2B2B);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        g.fill(x + 178, y + 4, x + 179, y + imageHeight - 4, 0xFF8B8B8B);
        // 状态区底色
        g.fill(x + RX - 2, y + 3, x + imageWidth - 4, y + 59, 0xFF1E2A1E);
        // 槽位
        for (net.minecraft.world.inventory.Slot s : menu.slots) slotBg(g, x + s.x, y + s.y);
        slotBg(g, x + GHOST_RX, y + GHOST_RY);
        slotBg(g, x + SAMPLE_X, y + SAMPLE_Y);
        // 过滤列表底色
        g.fill(x + RX - 1, y + 151, x + RX + 196, y + 152 + ROWS * 13, 0xFF8B8B8B);
        g.fill(x + RX, y + 152, x + RX + 195, y + 151 + ROWS * 13, 0xFFE0E0E0);
        // 幽灵格物品
        DigitalMinerBlockEntity be = be();
        if (be != null && be.replaceItem != null) {
            g.renderFakeItem(new ItemStack(be.replaceItem), x + GHOST_RX, y + GHOST_RY);
            g.fill(x + GHOST_RX, y + GHOST_RY, x + GHOST_RX + 16, y + GHOST_RY + 16, 0x668B8B8B);
        }
        ItemStack sample = sampleStack();
        if (!sample.isEmpty()) {
            g.renderFakeItem(sample, x + SAMPLE_X, y + SAMPLE_Y);
            g.fill(x + SAMPLE_X, y + SAMPLE_Y, x + SAMPLE_X + 16, y + SAMPLE_Y + 16, 0x448B8B8B);
        }
    }

    private static void slotBg(GuiGraphics g, int sx, int sy) {
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF373737);
        g.fill(sx, sy, sx + 17, sy + 17, 0xFFFFFFFF);
        g.fill(sx, sy, sx + 16, sy + 16, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, 0x404040, false);
        g.drawString(font, t("replace"), GHOST_RX, 79, 0x404040, false);
        g.drawString(font, t("material"), MAT_LABEL_X, 79, 0x404040, false);
        g.drawString(font, t("replace.hint"), 70, 90, 0x606060, false);
        g.drawString(font, t("replace.hint2"), 70, 100, 0x606060, false);
        g.drawString(font, playerInventoryTitle, 8, 143, 0x404040, false);

        int status = menu.data.get(0);
        int power = menu.data.get(1);
        int rpm = menu.data.get(2);
        int toMine = menu.get32(3);
        long mined = menu.get32(5) & 0xFFFFFFFFL;
        int energy = menu.get32(7);
        int cap = menu.get32(9);
        int pct = menu.data.get(11);
        int skipped = menu.get32(12);

        Component st = Component.translatable("gui.aerominer.status." + status);
        if (status == DigitalMinerBlockEntity.ST_SEARCHING) st = st.copy().append(" " + pct + "%");
        g.drawString(font, t("status_line", st), RX, 6, statusColor(status), false);
        Component pw;
        if (power == DigitalMinerBlockEntity.PW_STRESS) {
            int full = MinerConfig.FULL_SPEED_RPM.get();
            int speedPct = (int) Math.round(100.0 * Math.min(rpm, full) / full);
            pw = t("power.stress", rpm, speedPct);
        } else if (power == DigitalMinerBlockEntity.PW_FE) {
            pw = t("power.fe", MinerConfig.FE_PER_BLOCK.get());
        } else {
            pw = t("power.none", rpm);
        }
        g.drawString(font, t("power_line", pw), RX, 17, 0xE0E0E0, false);
        g.drawString(font, t("count_line", toMine, mined), RX, 28, 0xE0E0E0, false);
        g.drawString(font, t("energy_line", energy, cap), RX, 39, 0x80D0FF, false);
        if (skipped > 0) g.drawString(font, t("skipped_line", skipped), RX, 50, 0xFFB060, false);
        else g.drawString(font, t("stress_line", fmt(MinerConfig.STRESS_IMPACT_PER_RPM.get())), RX, 50, 0xA0A0A0, false);

        g.drawString(font, t("radius"), RX, 82, 0x404040, false);
        g.drawString(font, t("miny"), RX + 58, 82, 0x404040, false);
        g.drawString(font, t("maxy"), RX + 118, 82, 0x404040, false);
        g.drawString(font, t("filters_hint"), RX + 104, 137, 0x606060, false);

        DigitalMinerBlockEntity be = be();
        if (be != null) {
            for (int i = 0; i < ROWS; i++) {
                int idx = scroll + i;
                if (idx >= be.filters.size()) break;
                g.drawString(font, describe(be.filters.get(idx)), RX + 2, 155 + i * 13, 0x202020, false);
            }
            if (be.filters.isEmpty()) g.drawString(font, t("no_filters"), RX + 2, 155, 0x707070, false);
            if (be.filters.size() > ROWS)
                g.drawString(font, (scroll + 1) + "-" + Math.min(be.filters.size(), scroll + ROWS) + "/" + be.filters.size(), RX + 150, 137, 0x606060, false);
        }
    }

    private static final int MAT_LABEL_X = MinerMenu.MAT_X - 4;

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    private int statusColor(int s) {
        return switch (s) {
            case DigitalMinerBlockEntity.ST_MINING, DigitalMinerBlockEntity.ST_SEARCHING -> 0x60FF60;
            case DigitalMinerBlockEntity.ST_FINISHED -> 0x60C0FF;
            case DigitalMinerBlockEntity.ST_IDLE -> 0xE0E0E0;
            default -> 0xFF6060;
        };
    }

    private Component describe(MinerFilter f) {
        String v = f.value;
        Component body;
        switch (f.type) {
            case ITEM -> {
                ResourceLocation id = ResourceLocation.tryParse(v);
                Item it = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
                body = it != null && it != net.minecraft.world.item.Items.AIR ? new ItemStack(it).getHoverName() : Component.literal(v);
                return t("ftype.item").append(body);
            }
            case TAG -> {
                String key = "tag.item." + v.replace(':', '.').replace('/', '.');
                Component name = net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key) : Component.literal("#" + v);
                return t("ftype.tag").append(name);
            }
            default -> {
                return t("ftype.mod").append(Component.literal(v));
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int x = leftPos, y = topPos;
        if (inSlot(mx, my, x + GHOST_RX, y + GHOST_RY)) {
            g.renderTooltip(font, List.of(t("replace.tip1"), t("replace.tip2")), java.util.Optional.empty(), mx, my);
        } else if (inSlot(mx, my, x + SAMPLE_X, y + SAMPLE_Y)) {
            g.renderTooltip(font, List.of(t("sample.tip1"), t("sample.tip2")), java.util.Optional.empty(), mx, my);
        }
    }

    private static boolean inSlot(double mx, double my, int sx, int sy) {
        return mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = leftPos, y = topPos;
        ItemStack carried = menu.getCarried();
        if (inSlot(mx, my, x + GHOST_RX, y + GHOST_RY)) {
            if (button == 1 || carried.isEmpty()) setReplaceGhost(ItemStack.EMPTY);
            else setReplaceGhost(carried);
            return true;
        }
        if (inSlot(mx, my, x + SAMPLE_X, y + SAMPLE_Y)) {
            if (button == 1 || carried.isEmpty()) setSample(ItemStack.EMPTY);
            else setSample(carried);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int x = leftPos, y = topPos;
        if (mx >= x + RX && mx < x + imageWidth && my >= y + 150 && my < y + 152 + ROWS * 13 && be() != null) {
            int max = Math.max(0, be().filters.size() - ROWS);
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
            updateWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) { onClose(); return true; }
        for (EditBox b : new EditBox[]{radiusBox, minYBox, maxYBox, filterBox}) {
            if (b != null && b.isFocused()) {
                if (key == 257 || key == 335) { // 回车
                    if (b == filterBox) addBtn.onPress(); else applyBtn.onPress();
                    return true;
                }
                return b.keyPressed(key, scan, mods) || b.canConsumeInput();
            }
        }
        return super.keyPressed(key, scan, mods);
    }
}
