package dev.eventhud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Стрелки локатора, компас и счётчики предметов. */
public class Hud {
    static void draw(GuiGraphics g, Minecraft mc, DeltaTracker delta) {
        Config c = Config.INSTANCE;
        if (c.seenModel) seenModel(g, mc, delta);
        if (c.arrows) arrows(g, mc, delta);
        if (c.compass) {
            Style.begin(g, "compass", g.guiWidth() / 2f, 3);
            compass(g, mc);
            Style.end(g);
        }
    }

    private static final java.util.HashSet<java.util.UUID> shownCache = new java.util.HashSet<>();

    // Только данные ванильной полосы локатора: сидящих, невидимых
    // и при выключенном локаторе сервер сюда не присылает
    private static void arrows(GuiGraphics g, Minecraft mc, DeltaTracker delta) {
        var me = mc.getCameraEntity();
        if (me == null || mc.level == null) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        var shown = shownCache;
        shown.clear();
        mc.player.connection.getWaypointManager().forEachWaypoint(me, point -> {
            var id = point.id().left();
            if (id.isEmpty() || id.get().equals(me.getUUID())) return;
            shown.add(id.get());
            double angle = point.yawAngleToCamera(mc.level, mc.gameRenderer.getMainCamera(),
                    e -> delta.getGameTimeDeltaPartialTick(true));
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) Math.toRadians(angle));
            arrow(g, ARROW);
            g.pose().popMatrix();
        });
        friendArrows(g, mc, delta, cx, cy, shown);
        seenArrows(g, mc, delta, shown);
    }

    /**
     * Стрелка только на того, что сейчас есть у тебя на экране: сам игрок или его ник, который игра
     * и так показывает сквозь стены. Не за спиной, не невидимый и не крадущийся.
     */
    private static void seenArrows(GuiGraphics g, Minecraft mc, DeltaTracker delta,
                                   java.util.Set<java.util.UUID> shown) {
        var me = mc.player;
        if (me == null || mc.level == null || mc.getCameraEntity() != me || !mc.options.getCameraType().isFirstPerson())
            return;
        float part = delta.getGameTimeDeltaPartialTick(true);
        var eye = mc.gameRenderer.getMainCamera().position();
        var forward = me.getViewVector(part);
        var right = forward.cross(new net.minecraft.world.phys.Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-6) return; // смотрим строго вверх или вниз
        right = right.normalize();
        var up = right.cross(forward);
        double tall = Math.tan(Math.toRadians(mc.options.fov().get()) / 2) * 0.95;
        double wide = tall * g.guiWidth() / g.guiHeight();
        for (var other : mc.level.players()) {
            if (other == me || other.isInvisible() || other.isSpectator() || other.isCrouching()) continue;
            if (shown.contains(other.getUUID())) continue; // стрелка на него уже есть
            var to = other.getPosition(part).add(0, other.getBbHeight() / 2, 0).subtract(eye);
            // дешёвая проверка «на экране ли» раньше дорогих лучей
            var head = to.add(0, other.getBbHeight() / 2 + 0.5, 0);
            if (!onScreen(to, forward, right, up, wide, tall) && !onScreen(head, forward, right, up, wide, tall)) continue;
            if (!bodySeen(me, other)) {
                if (!nameSeen(me, other)) continue;
                // за стеной виден только ник, поэтому целимся в него
                to = other.getPosition(part).add(0, other.getBbHeight() + 0.5, 0).subtract(eye);
            }
            double depth = to.dot(forward), x = to.dot(right), y = to.dot(up);
            if (depth <= 0 || Math.abs(x) > depth * wide || Math.abs(y) > depth * tall) continue;
            g.pose().pushMatrix();
            g.pose().translate(g.guiWidth() / 2, g.guiHeight() / 2);
            g.pose().rotate((float) Math.atan2(x, y));
            arrow(g, ARROW);
            g.pose().popMatrix();
        }
    }

    private static boolean onScreen(net.minecraft.world.phys.Vec3 to, net.minecraft.world.phys.Vec3 forward,
                                    net.minecraft.world.phys.Vec3 right, net.minecraft.world.phys.Vec3 up,
                                    double wide, double tall) {
        double depth = to.dot(forward);
        return depth > 0 && Math.abs(to.dot(right)) <= depth * wide && Math.abs(to.dot(up)) <= depth * tall;
    }

    // видно, если блоки не закрывают голову, тело или ноги (сквозь стекло тоже видно)
    private static boolean bodySeen(net.minecraft.world.entity.player.Player me,
                                    net.minecraft.world.entity.player.Player other) {
        double h = other.getBbHeight();
        for (double part : new double[]{0.9, 0.5, 0.15})
            if (me.hasLineOfSight(other, net.minecraft.world.level.ClipContext.Block.VISUAL,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, other.getY() + h * part)) return true;
        return false;
    }

    /** Те же правила, по которым игра рисует ник над игроком. */
    private static boolean nameSeen(net.minecraft.world.entity.player.Player me,
                                    net.minecraft.world.entity.player.Player other) {
        if (other.isVehicle() || me.distanceToSqr(other) > 64 * 64) return false;
        var team = other.getTeam();
        if (team == null) return true;
        boolean mates = me.getTeam() != null && me.getTeam().isAlliedTo(team);
        return switch (team.getNameTagVisibility()) {
            case ALWAYS -> true;
            case NEVER -> false;
            case HIDE_FOR_OTHER_TEAMS -> mates;
            case HIDE_FOR_OWN_TEAM -> !mates;
        };
    }

    // Моделька игрока, которого видно (или чей ник виден по ванильным правилам) — ближе всего к прицелу
    private static void seenModel(GuiGraphics g, Minecraft mc, DeltaTracker delta) {
        var me = mc.player;
        if (me == null || mc.level == null || mc.getCameraEntity() != me || !mc.options.getCameraType().isFirstPerson())
            return;
        float part = delta.getGameTimeDeltaPartialTick(true);
        var eye = mc.gameRenderer.getMainCamera().position();
        var forward = me.getViewVector(part);
        net.minecraft.client.player.AbstractClientPlayer best = null;
        double bestDot = 0.5; // только те, кто хотя бы примерно перед глазами
        for (var other : mc.level.players()) {
            if (other == me || other.isInvisible() || other.isSpectator() || other.isCrouching()) continue;
            var to = other.getPosition(part).add(0, other.getBbHeight() / 2, 0).subtract(eye);
            double len = to.length();
            if (len < 1.0E-3) continue;
            double dot = to.dot(forward) / len;
            if (dot > bestDot && (me.hasLineOfSight(other) || nameSeen(me, other))) { bestDot = dot; best = other; }
        }
        if (best == null) return;
        int x = 6, y = g.guiHeight() / 2 - 60, w = 70, h = 120;
        Style.begin(g, "model", x, y);
        UI.panel(g, x, y, w, h + 12);
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(
                g, x + 2, y + 2, x + w - 2, y + h - 2, 42, 0.0625f, x + w / 2f, y + h / 2f, best);
        String name = best.getName().getString();
        g.drawCenteredString(mc.font, name, x + w / 2, y + h, UI.accent());
        Style.end(g);
    }

    private static final int ARROW = 0xFFE6F4FF;

    // светящийся треугольник на кольце вокруг прицела, остриём наружу
    private static void arrow(GuiGraphics g, int color) {
        for (int i = 0; i < 9; i++) { // мягкое свечение
            int half = i * 2 / 3 + 2;
            g.fill(-half, -65 + i, half, -64 + i, 0x404FA8FF);
        }
        for (int i = 0; i < 7; i++) {
            int half = i * 2 / 3 + 1;
            g.fill(-half, -63 + i, half, -62 + i, color);
        }
    }

    /**
     * Друзья, которых ты сам добавил: зелёная стрелка и ник, даже если полоса локатора выключена.
     * Только те, кого клиент и так видит рядом; на остальных игроков такие стрелки не ставятся.
     */
    private static String friendsRaw;
    private static final java.util.HashSet<String> friendsCache = new java.util.HashSet<>();

    // Строка друзей разбирается заново только когда она реально поменялась,
    // а не на каждом кадре (раньше тут был split+HashSet при каждой отрисовке).
    private static java.util.Set<String> friendNames() {
        String raw = Config.INSTANCE.friends;
        if (!raw.equals(friendsRaw)) {
            friendsRaw = raw;
            friendsCache.clear();
            for (String name : raw.toLowerCase(java.util.Locale.ROOT).split("[, ]+"))
                if (!name.isBlank()) friendsCache.add(name);
        }
        return friendsCache;
    }

    private static void friendArrows(GuiGraphics g, Minecraft mc, DeltaTracker delta, int cx, int cy,
                                     java.util.Set<java.util.UUID> shown) {
        var friends = friendNames();
        var looks = Config.INSTANCE.friendLooks;
        if (friends.isEmpty() && looks.isEmpty()) return;
        float part = delta.getGameTimeDeltaPartialTick(true);
        var eye = mc.gameRenderer.getMainCamera().position();
        float yaw = mc.getCameraEntity().getViewYRot(part);
        for (var other : mc.level.players()) {
            String name = other.getName().getString().toLowerCase(java.util.Locale.ROOT);
            if (other == mc.player || other.isInvisible() || shown.contains(other.getUUID())
                    || !(friends.contains(name) || looks.containsKey(name))) continue;
            var at = other.getPosition(part);
            double angle = Math.toRadians(net.minecraft.util.Mth.wrapDegrees(
                    (float) Math.toDegrees(Math.atan2(-(at.x - eye.x), at.z - eye.z)) - yaw));
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) angle);
            arrow(g, 0xFF55FF7A);
            shown.add(other.getUUID());
            g.pose().popMatrix();
            g.drawCenteredString(mc.font, name + " " + (int) at.distanceTo(eye) + " м",
                    cx + (int) (Math.sin(angle) * 82), cy - 4 - (int) (Math.cos(angle) * 78), 0xFF55FF7A);
        }
    }

    private static void compass(GuiGraphics g, Minecraft mc) {
        int cx = g.guiWidth() / 2;
        int half = Config.INSTANCE.compassWidth;
        if (Style.current == null || !Style.current.noBg) UI.round(g, cx - half, 3, half * 2, 19, UI.BG);
        float yaw = mc.player.getYRot();
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        for (int a = 0; a < 360; a += 15) {
            float d = net.minecraft.util.Mth.wrapDegrees(a - yaw);
            if (Math.abs(d) > half - 8) continue;
            int x = cx + Math.round(d);
            int alpha = (int) (255 - Math.abs(d) * 200 / half) << 24;
            if (a % 45 == 0)
                g.drawCenteredString(mc.font, names[a / 45], x, 8, alpha | (a % 90 == 0 ? 0xFFFFFF : 0xA0A0B8));
            else g.fill(x, 10, x + 1, 14, alpha | 0x808098);
        }
        // метки прямо на компасе
        var p = mc.player;
        for (Config.Mark m : Config.INSTANCE.marks) {
            if (!Config.INSTANCE.compassMarks) break;
            if (!m.dim().equals(EventHud.dim(mc))) continue;
            double dx = m.x() + 0.5 - p.getX(), dz = m.z() + 0.5 - p.getZ();
            float d = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            if (Math.abs(d) < half - 5) g.fill(cx + (int) d - 1, 18, cx + (int) d + 2, 21, 0xFFFFFF55);
        }
        g.fill(cx - 1, 3, cx + 2, 6, UI.accent());
    }

    static int counters(GuiGraphics g, Minecraft mc, int y) {
        boolean refresh = System.currentTimeMillis() - counted > 250;
        if (refresh) counted = System.currentTimeMillis();
        Item[] items = COUNTED;
        for (int k = 0; k < items.length; k++) {
            Item item = items[k];
            if (refresh) cache[k] = count(mc, item);
            int n = cache[k];
            if (n == 0) continue;
            UI.panel(g, g.guiWidth() - 47, y, 42, 18);
            g.renderItem(new ItemStack(item), g.guiWidth() - 44, y + 1);
            g.drawString(mc.font, "" + n, g.guiWidth() - 25, y + 5, 0xFFFFFFFF);
            y += 20;
        }
        return y;
    }

    private static final Item[] COUNTED = {Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ARROW, Items.FIREWORK_ROCKET};
    private static final int[] cache = new int[COUNTED.length];
    private static long counted;

    private static int count(Minecraft mc, Item item) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
}
