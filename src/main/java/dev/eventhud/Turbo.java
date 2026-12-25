package dev.eventhud;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;

/** Всё ради FPS. При выключении прежние настройки возвращаются. */
public class Turbo {
    /** Что было до включения. */
    public static class Saved {
        int view, simulation, blend, mipmaps, fps, menuTheme;
        double entities, fade;
        boolean noGrass;
        boolean shadows, ao, vsync, menuAnim, halo, trail, swordTrail, beacon, noRain;
        ParticleStatus particles;
        CloudStatus clouds;
        // добавлено в 1.24
        boolean extra, leaves, vignette, transparency;
        int weather, blur;
        boolean extra2, flash;
        double glint;
    }

    static void toggle(Minecraft mc) {
        Config c = Config.INSTANCE;
        var o = mc.options;
        if (c.turboSaved == null) {
            Saved s = new Saved();
            s.blend = o.biomeBlendRadius().get();
            s.mipmaps = o.mipmapLevels().get();
            s.fps = o.framerateLimit().get();
            s.entities = o.entityDistanceScaling().get();
            s.shadows = o.entityShadows().get();
            s.ao = o.ambientOcclusion().get();
            s.vsync = o.enableVsync().get();
            s.particles = o.particles().get();
            s.clouds = o.cloudStatus().get();
            s.menuTheme = c.menuTheme;
            s.menuAnim = c.menuAnim;
            s.halo = c.halo;
            s.trail = c.trail;
            s.swordTrail = c.swordTrail;
            s.beacon = c.beacon;
            s.noRain = c.noRain;
            s.noGrass = c.noGrass;
            s.extra = true;
            s.leaves = o.cutoutLeaves().get();
            s.vignette = o.vignette().get();
            s.transparency = o.improvedTransparency().get();
            s.weather = o.weatherRadius().get();
            s.blur = o.menuBackgroundBlurriness().get();
            s.extra2 = true;
            s.glint = o.glintStrength().get();
            s.flash = o.hideLightningFlash().get();
            c.turboSaved = s;
            o.glintStrength().set(0.0); // без переливов на зачарованных вещах
            o.hideLightningFlash().set(true);

            o.cutoutLeaves().set(false); // листва без прозрачности
            o.vignette().set(false);
            o.improvedTransparency().set(false);
            o.weatherRadius().set(3);
            o.menuBackgroundBlurriness().set(0);

            o.biomeBlendRadius().set(0);
            o.mipmapLevels().set(0);
            o.framerateLimit().set(260); // без ограничения
            o.entityDistanceScaling().set(0.5);
            o.entityShadows().set(false);
            o.ambientOcclusion().set(false);
            o.enableVsync().set(false);
            o.particles().set(ParticleStatus.MINIMAL);
            o.cloudStatus().set(CloudStatus.OFF);
            c.menuTheme = 0;
            c.menuAnim = c.halo = c.trail = c.swordTrail = c.beacon = false;
            c.noRain = true;
            c.noGrass = true;
        } else {
            Saved s = c.turboSaved;
            if (s.view > 0) { // включали в версии 1.13, где дальность менялась
                o.renderDistance().set(s.view);
                o.simulationDistance().set(s.simulation);
                o.chunkSectionFadeInTime().set(s.fade);
            }
            if (s.extra) {
                o.cutoutLeaves().set(s.leaves);
                o.vignette().set(s.vignette);
                o.improvedTransparency().set(s.transparency);
                o.weatherRadius().set(s.weather);
                o.menuBackgroundBlurriness().set(s.blur);
            }
            if (s.extra2) {
                o.glintStrength().set(s.glint);
                o.hideLightningFlash().set(s.flash);
            }
            o.biomeBlendRadius().set(s.blend);
            o.mipmapLevels().set(s.mipmaps);
            o.framerateLimit().set(s.fps);
            o.entityDistanceScaling().set(s.entities);
            o.entityShadows().set(s.shadows);
            o.ambientOcclusion().set(s.ao);
            o.enableVsync().set(s.vsync);
            o.particles().set(s.particles);
            o.cloudStatus().set(s.clouds);
            c.menuTheme = s.menuTheme;
            c.menuAnim = s.menuAnim;
            c.halo = s.halo;
            c.trail = s.trail;
            c.swordTrail = s.swordTrail;
            c.beacon = s.beacon;
            c.noRain = s.noRain;
            c.noGrass = s.noGrass;
            c.turboSaved = null;
        }
        o.save();
        mc.levelRenderer.allChanged(); // перерисовать блоки без травы
        Config.save();
        // уровни текстур применяются после перезагрузки ресурсов
        mc.updateMaxMipLevel(o.mipmapLevels().get());
        mc.delayTextureReload();
    }
}
