package kr.hqservice.ms.airdrop;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class AirdropDrop {
    private final UUID id;
    private final ClientLevel level;
    private final BlockPos ground;
    private final float heading;
    private final AirdropKind kind;
    private int age;
    private boolean landed;
    private boolean removed;
    boolean windStarted;
    boolean hissStarted;

    AirdropDrop(UUID id, ClientLevel level, BlockPos ground, float heading, int age, AirdropKind kind) {
        this.id = id;
        this.level = level;
        this.ground = ground;
        this.heading = heading;
        this.kind = kind;
        this.age = age;
    }

    public UUID id() { return id; }
    public ClientLevel level() { return level; }
    public BlockPos ground() { return ground; }
    public float heading() { return heading; }
    public AirdropKind kind() { return kind; }
    public int age() { return age; }
    public boolean landed() { return landed; }
    public boolean removed() { return removed; }

    void synchronize(int serverAge) { age = serverAge; }
    void advance() { age++; }
    void land() { landed = true; }
    void remove() { removed = true; }

    public double renderAge(float partialTick) {
        return Math.max(0, age - 1 + partialTick);
    }

    public boolean flying() { return age < AirdropTimeline.DEPARTURE_TICK; }
    public boolean released() { return age >= AirdropTimeline.RELEASE_TICK; }
    public boolean grounded() { return age >= AirdropTimeline.LANDING_TICK; }
    public int fallAge() { return age - AirdropTimeline.RELEASE_TICK; }

    public Vec3 planePosition(double atAge) { return AirdropTimeline.planePosition(ground, heading, atAge); }
    public Vec3 cratePosition(double atAge) { return AirdropTimeline.cratePosition(ground, atAge); }
    public Vec3 smokePosition() { return new Vec3(ground.getX() + 0.5, ground.getY() + 1.1, ground.getZ() + 0.5); }
}
