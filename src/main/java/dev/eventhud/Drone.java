package dev.eventhud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Rotations;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Эффект победы: на того, кого ты побил и кто погиб, пикирует дрон.
 * Это картинка только у тебя: невидимая стойка с моделью на голове, сервер о ней не знает.
 */
class Drone {
    private static final int FLIGHT = 24; // тиков

    private static final class Hit {
        final LivingEntity target;
        long at;
        Hit(LivingEntity target) { this.target = target; }
    }

    private static final class Flight {
        final ArmorStand stand;
        final Vec3 from, to;
        int age;
        Flight(ArmorStand stand, Vec3 from, Vec3 to) { this.stand = stand; this.from = from; this.to = to; }
    }

    private static final Map<Integer, Hit> hits = new HashMap<>();
    private static final ArrayList<Flight> flights = new ArrayList<>();
    private static ClientLevel world;
    private static int nextId = -77000; // таких номеров у сервера нет

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && Config.INSTANCE.droneKill && entity instanceof LivingEntity target
                    && !(target instanceof ArmorStand) && !player.isSpectator())
                hits.computeIfAbsent(target.getId(), id -> new Hit(target)).at = System.currentTimeMillis();
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(Drone::tick);
    }

    static void test() {
        var p = Minecraft.getInstance().player;
        if (p != null) launch(p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(8)));
    }

    private static void tick(Minecraft mc) {
        if (mc.level != world) { // другой мир: старое забываем
            world = mc.level;
            hits.clear();
            flights.clear();
        }
        if (mc.level == null || mc.isPaused()) return;
        long now = System.currentTimeMillis();
        var it = hits.values().iterator();
        while (it.hasNext()) {
            Hit h = it.next();
            if (h.target.isDeadOrDying()) {
                launch(h.target.position());
                it.remove();
            } else if (h.target.isRemoved() || now - h.at > 10_000) it.remove();
        }
        var flying = flights.iterator();
        while (flying.hasNext()) {
            Flight f = flying.next();
            if (++f.age < FLIGHT) {
                move(f);
                continue;
            }
            mc.level.removeEntity(f.stand.getId(), Entity.RemovalReason.DISCARDED);
            boom(mc.level, f.to);
            flying.remove();
        }
    }

    private static void launch(Vec3 target) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || flights.size() >= 3) return;
        // прилетает из-за твоей спины и чуть сбоку, чтобы его было видно
        var side = Vec3.directionFromRotation(0, mc.player.getYRot() + 140);
        Vec3 from = target.add(side.x * 24, 18, side.z * 24);
        Vec3 to = target.add(0, 0.8, 0);
        var stand = new ArmorStand(mc.level, from.x, from.y - 1.6, from.z) {
            @Override
            public boolean isPickable() { return false; } // не мешает целиться
        };
        stand.setId(nextId--);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.noPhysics = true;
        var model = new ItemStack(Items.STICK);
        model.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eventhud", "drone"));
        stand.setItemSlot(EquipmentSlot.HEAD, model);
        Vec3 way = to.subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float dive = (float) Math.toDegrees(Math.atan2(-way.y, Math.hypot(way.x, way.z)));
        stand.setYRot(yaw);
        stand.yRotO = yaw;
        stand.yBodyRot = stand.yBodyRotO = yaw;
        stand.yHeadRot = stand.yHeadRotO = yaw;
        stand.setHeadPose(new Rotations(dive, 0, 0));
        mc.level.addEntity(stand);
        flights.add(new Flight(stand, from, to));
        sound(mc.level, target, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3f, 0.5f);
    }

    private static void move(Flight f) {
        float t = f.age / (float) FLIGHT;
        Vec3 at = f.from.lerp(f.to, t * t * 0.4 + t * 0.6); // разгоняется к цели
        f.stand.setPos(at.x, at.y - 1.6, at.z);
        f.stand.level().addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0.02, 0);
    }

    private static void boom(ClientLevel level, Vec3 at) {
        level.addParticle(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 0, 0, 0);
        var random = level.getRandom();
        for (int i = 0; i < 40; i++)
            level.addParticle(i % 3 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, at.x, at.y, at.z,
                    random.nextGaussian() * 0.15, random.nextDouble() * 0.2, random.nextGaussian() * 0.15);
        sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 2f, 1f);
    }

    private static void sound(ClientLevel level, Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }
}
