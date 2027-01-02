package dev.eventhud;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Лента ивентов, шахт и маяков по анархиям. Мод знает только то, что сервер пишет в чат,
 * пока ты на нём, — про другие анархии он узнать не может, поэтому лента копится по мере игры.
 */
final class Feed {
    static final String[] KINDS = {"Все", "Ивент", "Шахта", "Маяк"};
    record Entry(String time, int kind, String anarchy, String text, int[] at, String dim) {}

    static final List<Entry> LIST = new ArrayList<>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern NUM = Pattern.compile("(?i)анарх\\p{L}*\\D{0,6}(\\d{1,4})|(?:^|\\D)(\\d{3,4})(?:\\D|$)");
    private static String lastText = "";
    private static long lastAt;

    /** 1 = ивент, 2 = шахта, 3 = маяк, 0 = не про это. */
    static int kind(String low) {
        if (low.contains("маяк") || low.contains("beacon")) return 3;
        if (low.contains("шахт")) return 2;
        if (low.contains("ивент") || low.contains("event") || low.contains("аирдроп") || low.contains("airdrop")
                || low.contains("гейзер") || low.contains("кладбищ") || low.contains("дед мороз")) return 1;
        return 0;
    }

    static void on(String raw) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        String text = raw.replaceAll("§.", "").trim();
        int kind = kind(text.toLowerCase(java.util.Locale.ROOT));
        if (kind == 0 || text.length() > 300) return;
        long now = System.currentTimeMillis();
        if (text.equals(lastText) && now - lastAt < 10_000) return; // одно и то же сообщение дважды
        lastText = text;
        lastAt = now;
        LIST.add(0, new Entry(LocalTime.now().format(TIME), kind, anarchy(mc), text, Gps.find(text), EventHud.dim(mc)));
        while (LIST.size() > 100) LIST.remove(LIST.size() - 1);
    }

    /** Номер анархии из таблицы справа на экране; если не нашли — адрес сервера или «?». */
    static String anarchy(Minecraft mc) {
        try {
            var board = mc.level.getScoreboard();
            var obj = board.getDisplayObjective(DisplaySlot.SIDEBAR);
            if (obj != null) {
                StringBuilder all = new StringBuilder(obj.getDisplayName().getString()).append('\n');
                for (var entry : board.listPlayerScores(obj)) {
                    String owner = entry.owner();
                    all.append(PlayerTeam.formatNameForTeam(board.getPlayersTeam(owner), Component.literal(owner))
                            .getString()).append('\n');
                }
                for (String line : all.toString().replaceAll("§.", "").split("\n")) {
                    if (!line.toLowerCase(java.util.Locale.ROOT).contains("анарх")) continue;
                    Matcher m = NUM.matcher(line);
                    if (m.find() && m.group(1) != null) return m.group(1);
                }
            }
        } catch (RuntimeException ignored) {
            // таблица на сервере устроена по-своему — ничего страшного
        }
        var server = mc.getCurrentServer();
        return server == null ? "?" : server.ip;
    }

    static List<String> anarchies() {
        var out = new ArrayList<String>();
        for (var e : LIST) if (!out.contains(e.anarchy())) out.add(e.anarchy());
        return out;
    }
}
