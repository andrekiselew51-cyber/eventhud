package dev.eventhud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** HUD карточками: полоска, координаты, цель, клавиши, перезарядка, эффекты, вещи рядом. */
class CardHud {
    private static final int BG = 0xE01E222B, WHITE = 0xFFFFFFFF, GRAY = 0xFF9AA0AD, GREEN = 0xFFA8CDB4;
    private static final float SCALE = 0.75f;
    static final String[] LOGOS = {"N", "Nori Visuals", "без значка"};
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};

    private record Row(String left, String right, int color, ItemStack icon) {}

    private static List<String> before;
    private static String note;
    private static boolean noteOn;
    private static long noteUntil, scanned;
    private static final ArrayList<Row> loot = new ArrayList<>();

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eventhud", "cards"), CardHud::draw);
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        var p = mc.player;
        if (!c.cardHud || p == null || mc.level == null || mc.options.hideGui
                || mc.getDebugOverlay().showDebugScreen()
                || mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        float part = delta.getGameTimeDeltaPartialTick(true);

        g.pose().pushMatrix();
        g.pose().scale(SCALE, SCALE);
        topBar(g, mc, c);
        coords(g, mc, c);
        refresh(mc, c, part);
        if (c.moduleList) modules(g, mc);
        int x = c.moduleList ? 130 : 4;
        int y = 58;
        y = card(g, mc, x, y, "Горячие клавиши", keyRows);
        y = card(g, mc, x, y, "Перезарядка", cooldownRows);
        card(g, mc, x, y, "Эффекты", effectRows);

        int right = x + 166, ry = 58;
        ry = target(g, mc, c, right, ry);
        if (System.currentTimeMillis() < noteUntil) ry = toast(g, mc, right, ry);
        scan(mc);
        card(g, mc, right, ry, "Предметы рядом", loot);
        g.pose().popMatrix();
    }

    private static List<Row> keyRows = List.of(), cooldownRows = List.of(), effectRows = List.of();
    private static List<String> sorted = List.of();
    private static long refreshed;

    private static void refresh(Minecraft mc, Config c, float part) {
        long now = System.currentTimeMillis();
        if (now - refreshed < 200) return;
        refreshed = now;
        List<String> on = CheatHud.enabled(c);
        notice(on);
        var list = new ArrayList<>(on);
        list.sort(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed());
        sorted = list;
        keyRows = keys(mc);
        cooldownRows = cooldowns(mc, part);
        effectRows = effects(mc);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h) {
        Glass.round(g, x, y, w, h, 8, BG);
    }

    private static void text(GuiGraphics g, Minecraft mc, String t, int x, int y, int color) {
        g.drawString(mc.font, t, x, y, color);
    }

    // значок нори, голова и ник, FPS, сервер
    private static void topBar(GuiGraphics g, Minecraft mc, Config c) {
        var p = mc.player;
        String nick = c.streamer ? "Игрок" : p.getName().getString();
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
        String fps = mc.getFps() + " FPS";
        String server = c.streamer ? "сервер скрыт"
                : mc.getCurrentServer() == null ? "одиночная игра" : mc.getCurrentServer().ip;
        server += "  " + (info == null ? 0 : info.getLatency()) + " мс";
        int style = Math.floorMod(c.cardLogo, LOGOS.length);
        String title = style == 1 ? "§lNori Visuals" : "§lN";
        int mark = style == 2 ? 0 : Math.max(14, mc.font.width(title) + 8);
        int w = (mark == 0 ? 6 : mark + 12) + 16 + mc.font.width(nick) + 14 + mc.font.width(fps) + 14 + mc.font.width(server) + 10;
        box(g, 4, 4, w, 22);
        if (mark > 0) {
            Glass.round(g, 10, 8, mark, 14, 3, 0xFF1F4A2C);
            g.drawCenteredString(mc.font, title, 10 + mark / 2, 11, GREEN);
        }
        int x = mark == 0 ? 10 : mark + 16;
        if (!c.streamer) PlayerFaceRenderer.draw(g, p.getSkin(), x, 9, 12);
        x += 16;
        text(g, mc, nick, x, 11, WHITE);
        x += mc.font.width(nick) + 5;
        text(g, mc, "•", x, 11, GRAY);
        x += 9;
        text(g, mc, fps, x, 11, WHITE);
        x += mc.font.width(fps) + 5;
        text(g, mc, "•", x, 11, GRAY);
        text(g, mc, server, x + 9, 11, WHITE);
    }

    private static void coords(GuiGraphics g, Minecraft mc, Config c) {
        var p = mc.player;
        String xyz = c.streamer ? "координаты скрыты"
                : "x" + p.getBlockX() + " y" + p.getBlockY() + " z" + p.getBlockZ();
        String speed = String.format("%.1f бл/с", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20);
        int w = mc.font.width(xyz) + mc.font.width(speed) + 34;
        box(g, 4, 30, w, 22);
        text(g, mc, xyz, 12, 37, WHITE);
        text(g, mc, "•", 16 + mc.font.width(xyz), 37, GRAY);
        text(g, mc, speed, 26 + mc.font.width(xyz), 37, WHITE);
    }

    // слева столбиком — что включено в моде
    private static void modules(GuiGraphics g, Minecraft mc) {
        int y = 58;
        for (String t : sorted) {
            g.fill(4, y, 6, y + 12, UI.accent());
            g.fill(6, y, mc.font.width(t) + 14, y + 12, BG);
            text(g, mc, t, 10, y + 2, WHITE);
            y += 12;
        }
    }

    /** Карточка с заголовком и строками. Пустая не рисуется. Возвращает y для следующей. */
    private static int card(GuiGraphics g, Minecraft mc, int x, int y, String title, List<Row> rows) {
        if (rows.isEmpty()) return y;
        int w = 150;
        for (Row r : rows) w = Math.max(w, mc.font.width(r.left()) + mc.font.width(r.right()) + 44);
        w = Math.min(w, 220);
        int h = 24 + rows.size() * 13;
        box(g, x, y, w, h);
        g.drawCenteredString(mc.font, title, x + w / 2, y + 7, WHITE);
        int line = y + 22;
        for (Row r : rows) {
            if (r.icon() == null) Glass.round(g, x + 10, line + 1, 6, 6, 3, r.color());
            else {
                g.pose().pushMatrix();
                g.pose().translate(x + 8, line - 1);
                g.pose().scale(0.65f, 0.65f);
                g.renderItem(r.icon(), 0, 0);
                g.pose().popMatrix();
            }
            String left = mc.font.plainSubstrByWidth(r.left(), w - 34 - mc.font.width(r.right()));
            text(g, mc, left, x + 22, line, r.icon() == null ? WHITE : r.color());
            text(g, mc, r.right(), x + w - 8 - mc.font.width(r.right()), line, WHITE);
            line += 13;
        }
        return y + h + 4;
    }

    private static List<Row> keys(Minecraft mc) {
        var rows = new ArrayList<Row>();
        for (KeyMapping key : mc.options.keyMappings) {
            if (key.getCategory() != EventHud.CAT || key.isUnbound()) continue;
            String name = net.minecraft.network.chat.Component.translatable(key.getName()).getString();
            rows.add(new Row(name, key.getTranslatedKeyMessage().getString(), GREEN, null));
            if (rows.size() == 5) break;
        }
        return rows;
    }

    private static List<Row> cooldowns(Minecraft mc, float part) {
        var rows = new ArrayList<Row>();
        var p = mc.player;
        var seen = new java.util.HashSet<net.minecraft.world.item.Item>();
        var inv = p.getInventory();
        for (int i = 0; i <= 9; i++) {
            ItemStack s = i == 9 ? p.getOffhandItem() : inv.getItem(i);
            if (s.isEmpty() || !seen.add(s.getItem())) continue;
            float left = p.getCooldowns().getCooldownPercent(s, part);
            if (left > 0) rows.add(new Row(s.getHoverName().getString(), Math.round(left * 100) + "%", WHITE, s));
        }
        return rows;
    }

    private static List<Row> effects(Minecraft mc) {
        var rows = new ArrayList<Row>();
        for (var e : mc.player.getActiveEffects()) {
            String name = e.getEffect().value().getDisplayName().getString();
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            int s = e.getDuration() / 20;
            String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
            rows.add(new Row(name, time, 0xFF000000 | e.getEffect().value().getColor(), null));
        }
        return rows;
    }

    // только игрок под прицелом: голова, ник, вещи и здоровье по кругу
    private static int target(GuiGraphics g, Minecraft mc, Config c, int x, int y) {
        if (!(mc.crosshairPickEntity instanceof Player t) || t.isInvisible()
                || !(t instanceof net.minecraft.client.player.AbstractClientPlayer seen)) return y;
        box(g, x, y, 170, 40);
        PlayerFaceRenderer.draw(g, seen.getSkin(), x + 7, y + 7, 26);
        text(g, mc, mc.font.plainSubstrByWidth(t.getName().getString(), 88), x + 39, y + 8, WHITE);
        int at = x + 38;
        for (EquipmentSlot slot : GEAR) {
            ItemStack s = t.getItemBySlot(slot);
            if (s.isEmpty()) continue;
            g.pose().pushMatrix();
            g.pose().translate(at, y + 21);
            g.pose().scale(0.75f, 0.75f);
            g.renderItem(s, 0, 0);
            g.pose().popMatrix();
            at += 14;
        }
        float hp = Math.max(0, Math.min(1, t.getHealth() / Math.max(1, t.getMaxHealth())));
        int cx = x + 149, cy = y + 20;
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            int px = cx + (int) Math.round(Math.sin(a) * 14), py = cy - (int) Math.round(Math.cos(a) * 14);
            g.fill(px - 1, py - 1, px + 1, py + 1, i < hp * 48 ? GREEN : 0xFF3A404C);
        }
        g.drawCenteredString(mc.font, "" + Math.round(t.getHealth()), cx, cy - 4, WHITE);
        return y + 44;
    }

    // «такая-то функция была включена»
    private static void notice(List<String> on) {
        if (before != null && !before.equals(on)) {
            for (String t : on) if (!before.contains(t)) show(t, true);
            for (String t : before) if (!on.contains(t)) show(t, false);
        }
        before = new ArrayList<>(on);
    }

    private static void show(String name, boolean enabled) {
        note = name;
        noteOn = enabled;
        noteUntil = System.currentTimeMillis() + 2500;
    }

    private static int toast(GuiGraphics g, Minecraft mc, int x, int y) {
        String tail = noteOn ? " включено" : " выключено";
        int w = 36 + mc.font.width(note + tail) + 8;
        box(g, x, y, w, 22);
        Glass.round(g, x + 8, y + 7, 22, 9, 4, noteOn ? GREEN : 0xFF555B68);
        Glass.round(g, x + (noteOn ? 22 : 9), y + 8, 7, 7, 3, WHITE);
        text(g, mc, note, x + 36, y + 7, WHITE);
        text(g, mc, tail, x + 36 + mc.font.width(note), y + 7, GRAY);
        return y + 26;
    }

    /** Редкие и переименованные вещи на земле: только те, что сейчас реально видно на экране. */
    private static void scan(Minecraft mc) {
        if (System.currentTimeMillis() - scanned < 250) return;
        scanned = System.currentTimeMillis();
        loot.clear();
        var me = mc.player;
        var look = me.getViewVector(1);
        var near = new ArrayList<ItemEntity>();
        for (var e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity item) || item.isInvisible() || me.distanceToSqr(item) > 16 * 16) continue;
            ItemStack s = item.getItem();
            if (s.getCustomName() == null && s.getRarity() == Rarity.COMMON) continue;
            var to = item.position().subtract(me.getEyePosition()).normalize();
            if (to.dot(look) < 0.6 || !me.hasLineOfSight(item)) continue;
            near.add(item);
        }
        near.sort(Comparator.comparingDouble(me::distanceToSqr));
        for (ItemEntity item : near) {
            ItemStack s = item.getItem();
            int color = s.getRarity() == Rarity.EPIC ? 0xFFE27BE8 : s.getRarity() == Rarity.RARE ? 0xFF6FD8D8 : 0xFFE8D95A;
            loot.add(new Row(s.getHoverName().getString(),
                    String.format("%.1f м", Math.sqrt(me.distanceToSqr(item))), color, s));
            if (loot.size() == 5) break;
        }
    }
}
