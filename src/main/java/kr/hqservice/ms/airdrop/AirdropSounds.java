package kr.hqservice.ms.airdrop;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class AirdropSounds {
    public static final SoundEvent ENGINE = event("aircraft_engine");
    public static final SoundEvent FLARE = event("flare_launch");
    public static final SoundEvent PARACHUTE = event("parachute_open");
    public static final SoundEvent LANDING = event("crate_land");
    public static final SoundEvent WIND = event("descent_wind");
    public static final SoundEvent SMOKE = event("smoke_hiss");

    private AirdropSounds() {}

    private static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, name));
    }

    private abstract static class Loop extends AbstractTickableSoundInstance {
        protected final AirdropDrop drop;

        Loop(SoundEvent event, SoundSource source, AirdropDrop drop) {
            super(event, source, RandomSource.create());
            this.drop = drop;
            looping = true;
            delay = 0;
            attenuation = Attenuation.NONE;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            var client = Minecraft.getInstance();
            if (drop.removed() || client.level != drop.level() || finished()) {
                stop();
                return;
            }
            Vec3 position = position();
            x = position.x;
            y = position.y;
            z = position.z;
            var camera = client.getCameraEntity();
            volume = camera == null ? 0 : volumeAt(camera.position().distanceTo(position));
        }

        protected abstract boolean finished();
        protected abstract Vec3 position();
        protected abstract float volumeAt(double distance);

        protected static float proximity(double distance, double range) {
            float value = (float) Math.max(0, 1 - distance / range);
            return value * value;
        }
    }

    static final class Engine extends Loop {
        Engine(AirdropDrop drop) {
            super(ENGINE, SoundSource.AMBIENT, drop);
            tick();
        }

        @Override protected boolean finished() { return !drop.flying(); }
        @Override protected Vec3 position() { return drop.planePosition(drop.age()); }
        @Override protected float volumeAt(double distance) { return 0.8F * proximity(distance, 384); }
    }

    static final class Wind extends Loop {
        Wind(AirdropDrop drop) {
            super(WIND, SoundSource.AMBIENT, drop);
            tick();
        }

        @Override protected boolean finished() { return drop.grounded(); }
        @Override protected Vec3 position() { return drop.cratePosition(drop.age()); }
        @Override protected float volumeAt(double distance) {
            return 0.6F * proximity(distance, 96) * AirdropTimeline.opening(drop.fallAge());
        }
    }

    static final class Hiss extends Loop {
        Hiss(AirdropDrop drop) {
            super(SMOKE, SoundSource.BLOCKS, drop);
            tick();
        }

        @Override protected boolean finished() {
            var camera = Minecraft.getInstance().getCameraEntity();
            if (camera == null || camera.distanceToSqr(drop.smokePosition()) <= 48 * 48) return false;
            drop.hissStarted = false;
            return true;
        }
        @Override protected Vec3 position() { return drop.smokePosition(); }
        @Override protected float volumeAt(double distance) { return 0.35F * proximity(distance, 32); }
    }
}
