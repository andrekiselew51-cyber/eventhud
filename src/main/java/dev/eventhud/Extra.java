package dev.eventhud;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Быстрые сообщения, эффекты удара и коды настроек. */
public class Extra {
    static final String[] HIT_COLORS = {"нет", "красный", "зелёный", "синий", "фиолетовый", "жёлтый", "розовый"};
    private static final int[] HIT_RGB = {0, 0xFF2020, 0x30E040, 0x3070FF, 0xA040FF, 0xFFD820, 0xFF70C0};
    static final String[] WORLD_FX = {"нет", "снег", "лепестки", "светлячки", "звёзды"};
    static final String[] EFFECTS = {"нет", "сердечки", "искры", "пламя", "снег", "ноты", "звёзды", "конфеты (пак)"};
    static final String[] SOUNDS = {"обычный", "монетка", "колокольчик", "наковальня", "пинг"};
    private static long sent;

    static void register(KeyMapping.Category cat) {
        KeyMapping[] keys = new KeyMapping[3];
        for (int i = 0; i < keys.length; i++)
            // по умолчанию не назначены, чтобы не отправить что-то случайно
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyMapping("Быстрое сообщение " + (i + 1),
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            for (int i = 0; i < keys.length; i++)
                while (keys[i].consumeClick()) send(mc, Config.INSTANCE.messages[i].trim());
        });
        // частицы в мире: снег, лепестки, светлячки — их видишь только ты
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            int mode = Config.INSTANCE.worldFx;
            if (mode <= 0 || mc.level == null || mc.player == null || mc.isPaused()) return;
            for (int i = 0; i < 3; i++) {
                double x = mc.player.getX() + (Math.random() - 0.5) * 24, z = mc.player.getZ() + (Math.random() - 0.5) * 24;
                double y = mc.player.getY() + (mode == 3 ? Math.random() * 3 : 2 + Math.random() * 7);
                switch (mode) {
                    case 1 -> mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.01, -0.04, 0.01);
                    case 2 -> mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, 0, 0, 0);
                    case 3 -> mc.level.addParticle(ParticleTypes.FIREFLY, x, y, z, 0, 0, 0);
                    default -> mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, -0.01, 0);
                }
            }
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, result) -> {
            if (!level.isClientSide()) return InteractionResult.PASS;
            Config c = Config.INSTANCE;
            SimpleParticleType effect = switch (c.hitEffect) {
                case 1 -> ParticleTypes.HEART;
                case 2 -> ParticleTypes.CRIT;
                case 3 -> ParticleTypes.FLAME;
                case 4 -> ParticleTypes.SNOWFLAKE;
                case 5 -> ParticleTypes.NOTE;
                case 6 -> ParticleTypes.END_ROD;
                case 7 -> entity instanceof net.minecraft.world.entity.player.Player ? ParticleTypes.HEART : null; // конфеты из пака — только при ударе по игроку
                default -> null;
            };
            if (effect != null)
                for (int i = 0; i < 8; i++)
                    level.addParticle(effect, entity.getX() + Math.random() - 0.5, entity.getY() + 0.5 + Math.random(),
                            entity.getZ() + Math.random() - 0.5, 0, 0.05, 0);
            double hx = entity.getX(), hy = entity.getY() + entity.getBbHeight() * 0.5, hz = entity.getZ();
            if (c.hitColor > 0 && c.hitColor < HIT_RGB.length)
                for (int i = 0; i < 12; i++)
                    level.addParticle(new DustParticleOptions(HIT_RGB[c.hitColor], 1.3f), hx + Math.random() - 0.5,
                            hy + Math.random() - 0.5, hz + Math.random() - 0.5, 0, 0, 0);
            if (c.hitBubble)
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    level.addParticle(ParticleTypes.BUBBLE_POP, hx + Math.cos(a) * 0.5, hy, hz + Math.sin(a) * 0.5,
                            Math.cos(a) * 0.06, 0.02, Math.sin(a) * 0.06);
                }
            SoundEvent sound = switch (c.hitSound) {
                case 1 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
                case 2 -> SoundEvents.AMETHYST_BLOCK_CHIME;
                case 3 -> SoundEvents.ANVIL_LAND;
                case 4 -> SoundEvents.NOTE_BLOCK_PLING.value();
                default -> null;
            };
            if (sound != null) player.playSound(sound, 0.6f, 1.2f);
            return InteractionResult.PASS;
        });
    }

    private static void send(Minecraft mc, String text) {
        // пауза, чтобы сервер не принял это за спам
        if (text.isEmpty() || System.currentTimeMillis() - sent < 2000) return;
        sent = System.currentTimeMillis();
        if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
        else mc.player.connection.sendChat(text);
    }

    // в код не входят метки, профили, друзья, сообщения и заметки: чужой код не должен ничего отправлять в чат
    private static final String[] PRIVATE = {"marks", "profiles", "messages", "notes", "turboSaved", "playSeconds",
            "deaths", "chatFilter", "friends", "friendLooks", "favorites", "lockedSlots", "outfit1", "outfit2"};
    static final String BEFORE = "до копирования"; // профиль с настройками до чужого конфига

    static void copyCode(Minecraft mc) {
        JsonObject json = new Gson().toJsonTree(Config.INSTANCE).getAsJsonObject();
        for (String key : PRIVATE) json.remove(key);
        try {
            var bytes = new ByteArrayOutputStream();
            try (var zip = new GZIPOutputStream(bytes)) { zip.write(json.toString().getBytes(StandardCharsets.UTF_8)); }
            mc.keyboardHandler.setClipboard("EH2:" + Base64.getEncoder().encodeToString(bytes.toByteArray()));
            mc.player.displayClientMessage(Component.literal("Код настроек скопирован"), false);
        } catch (Exception e) {
            mc.player.displayClientMessage(Component.literal("Не получилось сделать код"), false);
        }
    }

    /** Применяет чужие настройки; свои прежние сохраняет. false, если это не код настроек. */
    static boolean apply(String code) {
        try {
            code = code.trim();
            if (!code.startsWith("EH1:") && !code.startsWith("EH2:")) return false;
            byte[] data = Base64.getDecoder().decode(code.substring(4).replaceAll("\\s", ""));
            if (code.startsWith("EH2:"))
                try (var zip = new GZIPInputStream(new ByteArrayInputStream(data))) { data = zip.readNBytes(200_000); }
            JsonObject json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
            json.entrySet().removeIf(e -> e.getValue().isJsonNull());
            JsonObject mine = new Gson().toJsonTree(Config.INSTANCE).getAsJsonObject();
            for (String key : PRIVATE) {
                json.remove(key);
                if (mine.has(key)) json.add(key, mine.get(key));
            }
            Config next = new Gson().fromJson(json, Config.class);
            Config.saveProfile(BEFORE);
            next.profiles = Config.INSTANCE.profiles;
            Config.INSTANCE = next;
            Config.save();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
