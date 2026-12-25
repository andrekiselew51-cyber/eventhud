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
        boolean shadows, ao, vsync, menuAnim, halo, trail, swordTrail, beacon, noRain;
        ParticleStatus particles;
        CloudStatus clouds;
    }

    static void toggle(Minecraft mc) {
        Config c = Config.INSTANCE;
        var o = mc.options;
        if (c.turboSaved == null) {
            Saved s = new Saved();
            s.view = o.renderDistance().get();
            s.simulation = o.simulationDistance().get();
            s.blend = o.biomeBlendRadius().get();
            s.mipmaps = o.mipmapLevels().get();
            s.fps = o.framerateLimit().get();
            s.entities = o.entityDistanceScaling().get();
            s.fade = o.chunkSectionFadeInTime().get();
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
            c.turboSaved = s;

            o.renderDistance().set(5);
            o.simulationDistance().set(5);
            o.biomeBlendRadius().set(0);
            o.mipmapLevels().set(0);
            o.framerateLimit().set(260); // без ограничения
            o.entityDistanceScaling().set(0.5);
            o.chunkSectionFadeInTime().set(0.0);
            o.entityShadows().set(false);
            o.ambientOcclusion().set(false);
            o.enableVsync().set(false);
            o.particles().set(ParticleStatus.MINIMAL);
            o.cloudStatus().set(CloudStatus.OFF);
            c.menuTheme = 0;
            c.menuAnim = c.halo = c.trail = c.swordTrail = c.beacon = false;
            c.noRain = true;
        } else {
            Saved s = c.turboSaved;
            o.renderDistance().set(s.view);
            o.simulationDistance().set(s.simulation);
            o.biomeBlendRadius().set(s.blend);
            o.mipmapLevels().set(s.mipmaps);
            o.framerateLimit().set(s.fps);
            o.entityDistanceScaling().set(s.entities);
            o.chunkSectionFadeInTime().set(s.fade);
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
            c.turboSaved = null;
        }
        o.save();
        Config.save();
        // уровни текстур применяются после перезагрузки ресурсов
        mc.updateMaxMipLevel(o.mipmapLevels().get());
        mc.delayTextureReload();
    }
}
