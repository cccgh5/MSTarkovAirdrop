package kr.hqservice.ms.airdrop;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class AirdropTimeline {
    public static final int RELEASE_TICK = 800;
    public static final int DEPARTURE_TICK = 1600;
    public static final double PLANE_SPEED = 1.5;
    public static final int FLARE_FIRST_TICK = RELEASE_TICK - 120;
    public static final int FLARE_INTERVAL = 40;
    public static final int FLARES = 3;
    public static final int FLARE_LIFETIME = 38;
    public static final double ALTITUDE = 60;
    public static final int DEPLOY_START_TICK = 10;
    public static final int DEPLOY_TICKS = 20;
    public static final int PARACHUTE_SOUND_TICK = 11;
    private static final double GRAVITY = 0.04;
    private static final double FREE_FALL_SPEED = 0.28;
    private static final double PARACHUTE_SPEED = 0.12;
    private static final double[] FALLEN = fallen();
    public static final int FALL_TICKS = FALLEN.length - 1;
    public static final int LANDING_TICK = RELEASE_TICK + FALL_TICKS;

    private AirdropTimeline() {}

    public static Vec3 planePosition(BlockPos ground, float heading, double age) {
        double angle = Math.toRadians(heading);
        double offset = (age - RELEASE_TICK) * PLANE_SPEED;
        return new Vec3(ground.getX() + 0.5 + Math.sin(angle) * offset, ground.getY() + ALTITUDE,
                ground.getZ() + 0.5 + Math.cos(angle) * offset);
    }

    public static Vec3 cratePosition(BlockPos ground, double age) {
        return new Vec3(ground.getX() + 0.5, ground.getY() + ALTITUDE - fallenAt(age - RELEASE_TICK), ground.getZ() + 0.5);
    }

    public static double fallenAt(double fallAge) {
        if (fallAge <= 0) return 0;
        if (fallAge >= FALL_TICKS) return ALTITUDE;
        int whole = (int) fallAge;
        double from = FALLEN[whole];
        return Math.min(ALTITUDE, from + (FALLEN[whole + 1] - from) * (fallAge - whole));
    }

    public static float opening(double fallAge) {
        return (float) Math.max(0, Math.min(1, (fallAge - DEPLOY_START_TICK) / DEPLOY_TICKS));
    }

    public static int flareTick(int round) {
        return FLARE_FIRST_TICK + round * FLARE_INTERVAL;
    }

    private static double[] fallen() {
        var distances = new java.util.ArrayList<Double>();
        distances.add(0.0);
        double speed = 0;
        double total = 0;
        for (int tick = 1; total < ALTITUDE; tick++) {
            double limit = FREE_FALL_SPEED + (PARACHUTE_SPEED - FREE_FALL_SPEED) * opening(tick);
            speed = Math.min(limit, speed + GRAVITY);
            total += speed;
            distances.add(total);
        }
        return distances.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
