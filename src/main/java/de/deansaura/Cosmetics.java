package de.deansaura;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Flügel, Kreise und Pets. Nur du siehst sie. */
public final class Cosmetics {
    public static final String[] WINGS = {"Engel", "Hasen-Rosa", "Minze", "Sonnengelb", "Lavendel", "Himmel",
        "Feuer", "Drache", "Smaragd", "Gold", "Galaxie", "Regenbogen"};
    public static final String[] RINGS = {"Heiligenschein", "Bodenring", "Doppelring", "Spirale", "Atom", "Welle",
        "Puls", "Eierkranz", "Tornado", "Saturn", "Sterne", "Regenbogen"};
    public static final String[] PETS = {"Hase", "Küken", "Lamm", "Ferkel", "Kalb", "Fuchs"};
    private static final int[][] COLORS = {{0xFFFFFF, 0xBFD8FF}, {0xFF8FC7, 0xFFD6EA}, {0x6FF0C0, 0xD5FFF0},
        {0xFFE14D, 0xFFF6B0}, {0xB48CFF, 0xE6D6FF}, {0x55BFFF, 0xCBEDFF}, {0xFF4A1C, 0xFFC21C}, {0x8A1FB0, 0x2B0B3A},
        {0x1FCB6B, 0xA6FF9E}, {0xFFB300, 0xFFE680}, {0x5B3DF5, 0xF06BFF}, {0, 0}};

    /** -1 = aus */
    public static int wing = -1, ring = -1, pet = -1;

    private static int age;
    private static MobEntity companion;
    private static ClientWorld companionWorld;
    private static int companionKind = -1;

    public static void tick(MinecraftClient mc) {
        age++;
        updatePet(mc);
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || p.isInvisible()) return;
        if (wing >= 0) wings(mc.world, p);
        if (ring >= 0) rings(mc.world, p);
    }

    private static int rainbow(double t) {
        return java.awt.Color.HSBtoRGB((float) (t - Math.floor(t)), 0.75f, 1f) & 0xFFFFFF;
    }

    /** Kurzlebige Partikel: dadurch ist die Bewegung scharf und verschmiert nicht. */
    private static void dot(ClientWorld w, int color, double x, double y, double z, float size) {
        var particle = MinecraftClient.getInstance().particleManager
            .addParticle(new DustParticleEffect(color, size * 1.5f), x, y, z, 0, 0, 0);
        if (particle != null) particle.setMaxAge(3);
    }

    private static void dot(ClientWorld w, int color, double x, double y, double z) {
        dot(w, color, x, y, z, 0.55f);
    }

    /** Farbe eines Flügelpixels: Umriss, Füllung oder Muster. */
    static int wingColor(int index, char pixel, double pos) {
        if (index == 11) return rainbow(pos - age * 0.015 + (pixel == '3' ? 0.08 : 0));
        return Art.WING_COLORS[index][pixel == '2' ? 0 : pixel == '1' ? 1 : 2];
    }

    private static void wings(ClientWorld w, ClientPlayerEntity p) {
        double yaw = Math.toRadians(p.bodyYaw);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        String[] shape = Art.WINGS[wing];
        for (int col = 0; col < 20; col++) {
            // Außen schwingt der Flügel etwas später
            double phase = age * 0.22 - col * 0.06;
            double beat = Math.sin(phase + 0.5 * Math.sin(phase));
            double fold = 0.55 + 0.4 * beat;
            double out = 0.12 + col * 0.075;
            for (int row = 0; row < shape.length; row++) {
                char pixel = shape[row].charAt(col);
                if (pixel == '.') continue;
                int color = wingColor(wing, pixel, col / 22.0);
                double h = (7 - row) * 0.08 - beat * col * 0.01;
                for (int side = -1; side <= 1; side += 2) {
                    double across = out * Math.cos(fold) * side;
                    double back = 0.22 + out * Math.sin(fold);
                    dot(w, color, p.getX() + fz * across - fx * back, p.getY() + 1.15 + h,
                        p.getZ() - fx * across - fz * back, 0.7f);
                }
            }
        }
        if (age % 4 == 0) {
            double a = age * 0.4;
            extra(WING_EXTRA[wing], p.getX() + Math.cos(a) * 0.9, p.getY() + 1.6, p.getZ() + Math.sin(a) * 0.9);
        }
    }

    /** n Lichtpunkte mit Schweif, die um den Spieler kreisen. */
    private static void circle(ClientWorld w, ClientPlayerEntity p, int color, double r, double y, double spin,
                               int n, double wave, double tilt) {
        int heads = Math.max(2, n / 4), tail = 9;
        double dir = spin < 0 ? -1 : 1;
        for (int i = 0; i < heads; i++) {
            for (int j = 0; j < tail; j++) {
                double a = spin + i * Math.PI * 2 / heads - dir * j * 0.13;
                int c = color < 0 ? rainbow(a / (Math.PI * 2) + age * 0.02) : color;
                dot(w, c, p.getX() + Math.cos(a) * r,
                    p.getY() + y + Math.sin(a * 3 + age * 0.2) * wave + Math.sin(a) * tilt,
                    p.getZ() + Math.sin(a) * r, 0.8f - j * 0.065f);
            }
        }
    }

    /** Passendes Minecraft-Partikel zu jedem Kreis. */
    private static final ParticleEffect[] RING_EXTRA = {ParticleTypes.END_ROD, ParticleTypes.HAPPY_VILLAGER,
        ParticleTypes.HEART, ParticleTypes.WAX_ON, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SNOWFLAKE,
        ParticleTypes.HEART, ParticleTypes.CHERRY_LEAVES, ParticleTypes.SNOWFLAKE, ParticleTypes.FLAME,
        ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.NOTE};
    private static final ParticleEffect[] WING_EXTRA = {ParticleTypes.END_ROD, ParticleTypes.HEART,
        ParticleTypes.HAPPY_VILLAGER, ParticleTypes.WAX_ON, ParticleTypes.END_ROD, ParticleTypes.SNOWFLAKE,
        ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.WAX_ON,
        ParticleTypes.END_ROD, ParticleTypes.NOTE};

    private static void extra(ParticleEffect effect, double x, double y, double z) {
        var particle = MinecraftClient.getInstance().particleManager.addParticle(effect, x, y, z, 0, 0, 0);
        if (particle != null) particle.setMaxAge(14);
    }

    private static void rings(ClientWorld w, ClientPlayerEntity p) {
        double s = age * 0.15;
        if (age % 4 == 0) {
            double a = s * 1.7;
            extra(RING_EXTRA[ring], p.getX() + Math.cos(a) * 0.95, p.getY() + 0.3 + (age % 32) / 24.0,
                p.getZ() + Math.sin(a) * 0.95);
        }
        // aufsteigende Funken bei jedem Kreis
        for (int i = 0; i < 4; i++) {
            double rise = (age * 0.03 + i * 0.25) % 1.0;
            double a = i * Math.PI / 2 + age * 0.05;
            dot(w, rainbow(ring / 12.0), p.getX() + Math.cos(a) * 0.65, p.getY() + rise * 2.2,
                p.getZ() + Math.sin(a) * 0.65, (float) (0.5 * (1 - rise) + 0.15));
        }
        switch (ring) {
            case 0 -> circle(w, p, 0xFFE14D, 0.4, 2.15, s, 8, 0, 0);
            case 1 -> circle(w, p, 0x6FF0C0, 0.9, 0.08, s, 14, 0, 0);
            case 2 -> {
                circle(w, p, 0xFF8FC7, 0.85, 0.3, s, 10, 0, 0);
                circle(w, p, 0x55BFFF, 0.85, 1.6, -s, 10, 0, 0);
            }
            case 3 -> {
                for (int k = 0; k < 3; k++) {
                    double a = s * 2 + k * Math.PI * 2 / 3;
                    dot(w, 0xB48CFF, p.getX() + Math.cos(a) * 0.8, p.getY() + (age % 40) / 20.0,
                        p.getZ() + Math.sin(a) * 0.8);
                }
            }
            case 4 -> {
                circle(w, p, 0x55BFFF, 0.9, 1.0, s * 2, 5, 0, 0.7);
                circle(w, p, 0xFF4A1C, 0.9, 1.0, -s * 2, 5, 0, -0.7);
            }
            case 5 -> circle(w, p, 0x55BFFF, 0.9, 1.0, s, 16, 0.25, 0);
            case 6 -> circle(w, p, 0xFF4A8D, 0.4 + (age % 20) / 16.0, 0.1, 0, 14, 0, 0);
            case 7 -> {
                int[] eggs = {0xFF8FC7, 0x6FF0C0, 0xFFE14D, 0xB48CFF, 0x55BFFF, 0xFFA050};
                for (int i = 0; i < 6; i++) {
                    double a = s * 0.6 + i * Math.PI / 3;
                    for (int k = 0; k < 3; k++) {
                        dot(w, eggs[i], p.getX() + Math.cos(a), p.getY() + 0.9 + k * 0.09 + Math.sin(s + i) * 0.15,
                            p.getZ() + Math.sin(a));
                    }
                }
            }
            case 8 -> {
                for (int k = 0; k < 5; k++) circle(w, p, 0xDDE6F5, 0.3 + k * 0.18, k * 0.45, s * 2 + k, 4, 0, 0);
            }
            case 9 -> circle(w, p, 0xFFB300, 1.1, 1.0, s, 18, 0, 0.35);
            case 10 -> circle(w, p, 0xFFF6B0, 0.95, 1.2, s * 0.5, 7, 0.6, 0);
            default -> circle(w, p, -1, 0.95, 0.9, s, 18, 0.1, 0);
        }
    }

    private static void updatePet(MinecraftClient mc) {
        boolean stale = companion != null && (pet != companionKind || mc.world != companionWorld || companion.isRemoved());
        if (stale) {
            if (mc.world == companionWorld) mc.world.removeEntity(companion.getId(), Entity.RemovalReason.DISCARDED);
            companion = null;
        }
        if (companion != null || pet < 0 || mc.world == null || mc.player == null) return;
        companion = create(mc.world, pet);
        companionKind = pet;
        companionWorld = mc.world;
        companion.setId(-7777);
        companion.setSilent(true);
        companion.setNoGravity(true);
        var scale = companion.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) scale.setBaseValue(1.0);
        companion.setBaby(true);
        companion.refreshPositionAndAngles(mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0, 0);
        mc.world.addEntity(companion);
    }

    /** Läuft neben dir her. */
    private static void follow(MobEntity m) {
        ClientPlayerEntity p = MinecraftClient.getInstance().player;
        if (p == null) return;
        double yaw = Math.toRadians(p.bodyYaw);
        double tx = p.getX() - Math.cos(yaw) * 1.1, tz = p.getZ() - Math.sin(yaw) * 1.1;
        double dx = tx - m.getX(), dz = tz - m.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double step = dist > 8 ? 1 : 0.3;
        float face = p.bodyYaw;
        if (dist > 0.15) {
            boolean hopper = pet == 0 || pet == 1; // nur Hase und Küken hüpfen
            double hop = hopper ? Math.abs(Math.sin(age * 0.6)) * 0.18 : 0;
            m.setPosition(m.getX() + dx * step, p.getY() + hop, m.getZ() + dz * step);
            face = (float) Math.toDegrees(Math.atan2(-dx, dz));
            // Leuchtspur hinter dem laufenden Tier
            ParticleEffect[] trail = {ParticleTypes.HEART, ParticleTypes.END_ROD, ParticleTypes.HAPPY_VILLAGER,
                ParticleTypes.SNOWFLAKE, ParticleTypes.NOTE, ParticleTypes.FLAME};
            if (pet >= 0 && age % 5 == 0) {
                extra(trail[pet], m.getX() - dx / dist * 0.4, p.getY() + 0.2, m.getZ() - dz / dist * 0.4);
            }
        } else {
            // Im Stehen: ab und zu ein Freudensprung und zu dir schauen
            int beat = age % 60;
            double jump = (pet == 0 || pet == 1) && beat < 10 ? Math.sin(beat / 10.0 * Math.PI) * 0.35 : 0;
            m.setPosition(m.getX(), p.getY() + jump, m.getZ());
            if (beat == 5) extra(ParticleTypes.HEART, m.getX(), m.getY() + 0.9, m.getZ());
            if (beat >= 10 && beat < 35) face = (float) Math.toDegrees(Math.atan2(m.getX() - p.getX(), p.getZ() - m.getZ()));
        }
        m.setYaw(face);
        m.setBodyYaw(face);
        m.setHeadYaw(face);
    }

    // canHit = false: Pets blockieren keine Schläge
    private static MobEntity create(ClientWorld w, int kind) {
        return switch (kind) {
            case 0 -> new RabbitEntity(EntityType.RABBIT, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
            case 1 -> new ChickenEntity(EntityType.CHICKEN, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
            case 2 -> new SheepEntity(EntityType.SHEEP, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
            case 3 -> new PigEntity(EntityType.PIG, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
            case 4 -> new CowEntity(EntityType.COW, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
            default -> new FoxEntity(EntityType.FOX, w) {
                @Override public void tick() { follow(this); super.tick(); }
                @Override public boolean canHit() { return false; }
            };
        };
    }
}
