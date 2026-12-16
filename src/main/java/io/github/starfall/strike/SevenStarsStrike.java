package io.github.starfall.strike;

import io.github.starfall.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The seven stars of the Big Dipper fall one by one. */
public class SevenStarsStrike extends Strike {
    /** {right, forward} offsets from the target, from Dubhe to Alkaid. */
    private static final int[][] DIPPER = {
            {14, -4}, {14, 5}, {4, 6}, {3, -2}, {-5, -3}, {-12, -5}, {-19, -11}
    };
    private static final int INTERVAL = 15;
    private static final int FALL_TICKS = 20;
    private static final int HEIGHT = 40;

    private final Vec3[] impacts = new Vec3[DIPPER.length];
    private final int radius = Config.CRATER_RADIUS.get();

    public SevenStarsStrike(ServerLevel level, UUID ownerId, Vec3 target, Vec3 forward) {
        super(level, ownerId);
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        for (int i = 0; i < DIPPER.length; i++) {
            Vec3 p = target.add(right.scale(DIPPER[i][0])).add(forward.scale(DIPPER[i][1]));
            impacts[i] = surface(p, target.y);
        }
    }

    private Vec3 surface(Vec3 p, double fallbackY) {
        BlockPos pos = BlockPos.containing(p);
        // In the Nether the heightmap is the roof, so keep the target height there
        if (level.dimensionType().hasCeiling() || !level.isLoaded(pos)) {
            return new Vec3(p.x, fallbackY, p.z);
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return new Vec3(p.x, y, p.z);
    }

    @Override
    protected boolean update() {
        for (int i = 0; i < impacts.length; i++) {
            int t = age - i * INTERVAL;
            if (t < 0 || t > FALL_TICKS) continue;
            Vec3 ground = impacts[i];
            if (t == 0) sound(SoundEvents.BEACON_ACTIVATE, ground, 3.0F, 1.6F);
            if (t < FALL_TICKS) {
                double height = HEIGHT * (1.0 - (double) t / FALL_TICKS);
                particles(ParticleTypes.END_ROD, ground.add(0, height, 0), 12, 0.4);
                if (t % 5 == 0) ring(ground.add(0, 0.2, 0));
            } else {
                impact(ground);
            }
        }
        return age >= (impacts.length - 1) * INTERVAL + FALL_TICKS;
    }

    private void ring(Vec3 center) {
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            particles(ParticleTypes.FLAME, center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1, 0.0);
        }
    }

    private void impact(Vec3 ground) {
        particles(ParticleTypes.EXPLOSION_EMITTER, ground, 2, 1.0);
        sound(SoundEvents.GENERIC_EXPLODE, ground, 6.0F, 0.7F);
        hurtAround(ground, radius + 2);
        BlockPos center = BlockPos.containing(ground);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (pos.distSqr(center) <= radius * radius) {
                queueBlock(pos.immutable());
            }
        }
    }
}
