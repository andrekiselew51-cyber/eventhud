package dev.eventhud;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public double rightX, rightY, rightZ, leftX, leftY, leftZ;
    public double swingSpeed = 1, brightness = 1;
    public boolean noSwing, noEquip;
    public boolean fps = true, armor = true, keys = true, crosshair, halo, trail, swordFx;
    public double swordSize = 1, handSize = 1;
    public boolean beacon = true, deathMark = true, effects = true, armorWarn = true, clock = true;
    public java.util.Map<String, String> profiles = new java.util.HashMap<>();
    public int crosshairStyle;
    public boolean staticHands, wings, swordTrail, autoSprint, cps = true, timer = true;
    public int color, timerMinutes;
    public int sky, swordSkin, wingStyle;
    public boolean toggleSneak, noHurtCam, noFire, noRain, ram, light, server;
    public int arrowStyle, arrowColor, arrowMemory = 8;
    public boolean unitPrice = true, cheapGreen = true, itemTimers = true;
    public int cheapPercent = 20, trapSeconds, layerSeconds, dustSeconds, disorientSeconds;
    public boolean arrows = true, compass = true, counters = true, smoothZoom = true;
    public double zoomPower = 4;
    public boolean lowHp = true, hitMarker = true, blockName = true, netherCoords = true, freeSlots, session;
    public int outline = 1;
    public double outlineWidth = 1;
    public boolean combo = true, reach = true;
    public int swingStyle;
    public boolean swordFloat;
    public double wingSize = 1;
    public boolean saturation = true, attackBar, itemCooldown = true, heldItem, hungerWarn = true;
    public boolean targetInfo, gameTime, weather, date, xp, online, height, fall = true, elytra = true;
    public boolean air = true, bowPower = true, inventory, hideScoreboard, hideBossBar, hideEffectIcons;
    public java.util.Map<String, Style.S> styles = new java.util.HashMap<>();
    public boolean gps = true, gpsXyz = true, gpsDir = true, gpsBiome = true, gpsMarks = true, compassMarks = true;
    public int compassWidth = 100;
    public boolean noSky, wexMenu = true, seenModel, clickGui = true, moduleList, targetRing, jumpCircles;
    public int ringStyle, circleStyle;
    public int pickSkin, shovelSkin, axeSkin, maceSkin;
    public double swingPower = 1, wingSpeed = 1, wingHeight;
    public int menuTheme = 4;
    public double menuOpacity = 0.75;
    public boolean menuAnim = true;
    public boolean gpsArrow = true, totemWarn, fullWarn = true;
    public int mask, hat, backpack;
    public boolean eventSound = true, eventTitle = true, eventTimer = true, labels = true, showNotes = true, chatTime;
    public String[] messages = {"", "", ""}, notes = {"", "", ""};
    public int hitEffect, hitSound, hitColor, worldFx;
    public boolean hitBubble, streamer;
    public int menuPalette, menuSize = 1;
    public boolean breakReminder = true, nightWarn = true, stackTotal = true;
    public Turbo.Saved turboSaved; // не null, пока включён турбо-режим
    public boolean noGrass;
    public int hudStyle;
    public boolean watermark = true, cardHud = true;
    public int cardLogo;
    public double menuText = 0.9;
    public boolean noSwordSkin, noGlint;
    public boolean shiftSweep = true;
    public boolean droneKill = true;
    public boolean bindsOffhand = true;
    public boolean bigTextApplied;
    public boolean glassApplied; // один раз включить жидкое стекло
    public java.util.Map<String, int[]> friendLooks = new java.util.LinkedHashMap<>();
    public boolean damageNumbers = true, shieldTimer = true, crosshairPanel = true, fightSummary = true;
    public boolean menuIcons = true;
    public java.util.Set<String> favorites = new java.util.LinkedHashSet<>();
    public int[] outfit1, outfit2;
    public int glasses, scarf, tail, lockedSlots;
    public boolean shulkerView = true, pickups = true, tntTimer = true, sessionInfo;
    public long playSeconds;
    public int deaths;
    public String chatFilter = "";
    public boolean frostApplied; // один раз включить морозный вид
    public boolean wheelZoom = true, potions, foodInfo = true, totemShow = true;
    public boolean[] pixels = new boolean[225];
    public int bowSkin, shieldSkin, totemSkin;
    public String friends = "";
    public boolean depthApplied; // один раз включить объёмное меню
    public boolean winterApplied; // один раз включить новогоднее меню
    public float infoX, infoY, marksX, marksY, keysX, keysY;
    public static final int[] COLORS = {0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55, 0xFFFF55FF, 0xFFFFAA00};
    public List<Mark> marks = new ArrayList<>();
    public record Mark(String name, int x, int y, int z, String dim) {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("eventhud.json");
    public static Config INSTANCE = load();

    private static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (c != null) return c;
        } catch (Exception ignored) {}
        return new Config();
    }

    public static void saveProfile(String id) {
        var marks = INSTANCE.marks;
        var profiles = INSTANCE.profiles;
        INSTANCE.marks = null;
        INSTANCE.profiles = null;
        String json = new Gson().toJson(INSTANCE);
        INSTANCE.marks = marks;
        INSTANCE.profiles = profiles;
        profiles.put(id, json);
        save();
    }

    public static void loadProfile(String id) {
        String json = INSTANCE.profiles.get(id);
        if (json == null) return;
        Config c = new Gson().fromJson(json, Config.class);
        c.marks = INSTANCE.marks;
        c.friendLooks = INSTANCE.friendLooks;
        c.playSeconds = INSTANCE.playSeconds;
        c.deaths = INSTANCE.deaths;
        c.turboSaved = INSTANCE.turboSaved;
        c.profiles = INSTANCE.profiles;
        INSTANCE = c;
        save();
    }

    public static void save() {
        try { Files.writeString(FILE, new Gson().toJson(INSTANCE)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
