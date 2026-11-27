package kr.hqservice.ms.airdrop;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirdropTimelineTest {
    private static final BlockPos GROUND = new BlockPos(100, 64, -40);

    @Test
    void planeAtRelease() {
        var position = AirdropTimeline.planePosition(GROUND, 37F, AirdropTimeline.RELEASE_TICK);
        assertEquals(100.5, position.x, 1e-9);
        assertEquals(124.0, position.y, 1e-9);
        assertEquals(-39.5, position.z, 1e-9);
    }

    @Test
    void planePath() {
        var start = AirdropTimeline.planePosition(GROUND, 0F, 0);
        var end = AirdropTimeline.planePosition(GROUND, 0F, AirdropTimeline.DEPARTURE_TICK);
        assertEquals(-39.5 - 1200, start.z, 1e-9);
        assertEquals(-39.5 + 1200, end.z, 1e-9);
        assertEquals(start.x, end.x, 1e-9);
        var east = AirdropTimeline.planePosition(GROUND, 90F, AirdropTimeline.RELEASE_TICK + 10);
        assertEquals(120.5, east.x, 1e-6);
    }

    @Test
    void crateHeight() {
        assertEquals(124.0, AirdropTimeline.cratePosition(GROUND, AirdropTimeline.RELEASE_TICK).y, 1e-9);
        assertEquals(64.0, AirdropTimeline.cratePosition(GROUND, AirdropTimeline.LANDING_TICK).y, 1e-9);
        assertEquals(64.0, AirdropTimeline.cratePosition(GROUND, AirdropTimeline.LANDING_TICK + 500).y, 1e-9);
    }

    @Test
    void descentSpeed() {
        double previous = 0;
        for (int tick = 1; tick <= AirdropTimeline.FALL_TICKS; tick++) {
            double fallen = AirdropTimeline.fallenAt(tick);
            assertTrue(fallen >= previous);
            previous = fallen;
        }
        assertEquals(0.28, AirdropTimeline.fallenAt(10) - AirdropTimeline.fallenAt(9), 1e-9);
        assertEquals(0.12, AirdropTimeline.fallenAt(40) - AirdropTimeline.fallenAt(39), 1e-9);
        assertEquals((AirdropTimeline.fallenAt(40) + AirdropTimeline.fallenAt(41)) / 2, AirdropTimeline.fallenAt(40.5), 1e-9);
    }

    @Test
    void landingTick() {
        assertEquals(482, AirdropTimeline.FALL_TICKS);
        assertEquals(1082, AirdropTimeline.LANDING_TICK);
    }

    @Test
    void canopyOpening() {
        assertEquals(0F, AirdropTimeline.opening(10));
        assertEquals(0.5F, AirdropTimeline.opening(20));
        assertEquals(1F, AirdropTimeline.opening(30));
        assertEquals(1F, AirdropTimeline.opening(400));
    }

    @Test
    void flareTicks() {
        assertEquals(480, AirdropTimeline.flareTick(0));
        assertEquals(520, AirdropTimeline.flareTick(1));
        assertEquals(560, AirdropTimeline.flareTick(2));
    }
}
