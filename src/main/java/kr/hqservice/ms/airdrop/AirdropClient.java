package kr.hqservice.ms.airdrop;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class AirdropClient {
    private static final double SMOKE_RANGE_SQR = 256 * 256;
    private static final double HISS_RANGE_SQR = 32 * 32;
    private static final int SMOKE_INTERVAL = 4;
    private static final int SMOKE_COUNT = 6;
    private static final Map<UUID, AirdropDrop> DROPS = new LinkedHashMap<>();

    private AirdropClient() {}

    public static Collection<AirdropDrop> drops() {
        return DROPS.values();
    }

    static void receive(byte[] data) {
        try {
            apply(AirdropMessage.parse(data));
        } catch (Exception error) {
            LogUtils.getLogger().warn("Ignored a malformed airdrop message", error);
        }
    }

    private static void apply(AirdropMessage message) {
        var level = Minecraft.getInstance().level;
        switch (message) {
            case AirdropMessage.Start start -> {
                if (level == null) return;
                var existing = DROPS.get(start.id());
                if (existing != null && existing.level() == level) {
                    existing.synchronize(start.age());
                    return;
                }
                if (existing != null) existing.remove();
                var drop = new AirdropDrop(start.id(), level, start.ground(), start.heading(), start.age(), AirdropKind.byId(start.kind()));
                DROPS.put(start.id(), drop);
                if (drop.flying()) Minecraft.getInstance().getSoundManager().play(new AirdropSounds.Engine(drop));
            }
            case AirdropMessage.Landed landed -> {
                var drop = DROPS.get(landed.id());
                if (drop != null) drop.land();
            }
            case AirdropMessage.Stop stop -> {
                var drop = DROPS.remove(stop.id());
                if (drop != null) drop.remove();
            }
            case AirdropMessage.Clear clear -> clear();
        }
    }

    static void clear() {
        DROPS.values().forEach(AirdropDrop::remove);
        DROPS.clear();
    }

    static void tick() {
        if (DROPS.isEmpty()) return;
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null) {
            clear();
            return;
        }
        if (client.isPaused()) return;
        DROPS.values().removeIf(drop -> {
            if (drop.level() == level) return false;
            drop.remove();
            return true;
        });
        for (var drop : DROPS.values()) {
            drop.advance();
            emitFlares(level, drop);
            descend(client, level, drop);
            smoke(client, level, drop);
        }
    }

    private static void emitFlares(ClientLevel level, AirdropDrop drop) {
        int age = drop.age();
        if (age % 2 != 0) return;
        double angle = Math.toRadians(drop.heading());
        for (int round = 0; round < AirdropTimeline.FLARES; round++) {
            int emittedAt = AirdropTimeline.flareTick(round);
            int elapsed = age - emittedAt;
            if (elapsed < 0 || elapsed > AirdropTimeline.FLARE_LIFETIME) continue;
            Vec3 origin = drop.planePosition(emittedAt);
            if (elapsed == 0) {
                level.playLocalSound(origin.x, origin.y, origin.z, AirdropSounds.FLARE, SoundSource.AMBIENT, 16F, 0.8F, false);
            }
            for (int side : new int[]{-1, 1}) {
                for (int fan = 0; fan < 3; fan++) {
                    double outward = side * (2 + elapsed * (0.25 + fan * 0.12));
                    double x = origin.x + Math.cos(angle) * outward;
                    double z = origin.z - Math.sin(angle) * outward;
                    double y = origin.y - elapsed * 0.12 - elapsed * elapsed * 0.006;
                    var random = level.random;
                    for (int count = 0; count < 2; count++) {
                        level.addAlwaysVisibleParticle(ParticleTypes.FLAME, true,
                                x + random.nextGaussian() * 0.08, y + random.nextGaussian() * 0.08, z + random.nextGaussian() * 0.08,
                                random.nextGaussian() * 0.005, random.nextGaussian() * 0.005, random.nextGaussian() * 0.005);
                    }
                    level.addAlwaysVisibleParticle(ParticleTypes.SMOKE, true,
                            x + random.nextGaussian() * 0.12, y + 0.15 + random.nextGaussian() * 0.1, z + random.nextGaussian() * 0.12,
                            random.nextGaussian() * 0.01, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01);
                }
            }
        }
    }

    private static void descend(Minecraft client, ClientLevel level, AirdropDrop drop) {
        if (!drop.released()) return;
        int fallAge = drop.fallAge();
        if (fallAge > AirdropTimeline.FALL_TICKS) return;
        Vec3 position = drop.cratePosition(drop.age());
        if (fallAge == AirdropTimeline.FALL_TICKS) {
            level.playLocalSound(position.x, position.y, position.z, AirdropSounds.LANDING, SoundSource.BLOCKS, 3F, 1F, false);
            return;
        }
        if (!drop.windStarted) {
            drop.windStarted = true;
            client.getSoundManager().play(new AirdropSounds.Wind(drop));
        }
        if (fallAge == AirdropTimeline.PARACHUTE_SOUND_TICK) {
            level.playLocalSound(position.x, position.y, position.z, AirdropSounds.PARACHUTE, SoundSource.AMBIENT, 5F, 1F, false);
        }
    }

    private static void smoke(Minecraft client, ClientLevel level, AirdropDrop drop) {
        if (!drop.grounded()) return;
        var camera = client.getCameraEntity();
        if (camera == null) return;
        Vec3 position = drop.smokePosition();
        double distance = camera.distanceToSqr(position);
        if (distance > SMOKE_RANGE_SQR) return;
        if (drop.age() % SMOKE_INTERVAL == 0) {
            var random = level.random;
            for (int count = 0; count < SMOKE_COUNT; count++) {
                client.particleEngine.add(new SmokeParticle(level, position.x + random.nextGaussian() * 0.06,
                        position.y + random.nextGaussian() * 0.04, position.z + random.nextGaussian() * 0.06));
            }
        }
        if (!drop.hissStarted && distance <= HISS_RANGE_SQR) {
            drop.hissStarted = true;
            client.getSoundManager().play(new AirdropSounds.Hiss(drop));
        }
    }
}
