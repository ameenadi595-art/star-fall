package io.github.starfall.strike;

import io.github.starfall.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** A giant beam that carves a trench forward from the target. */
public class BeamStrike extends Strike {
    private static final int CHARGE_TICKS = 40;
    private static final double SPEED = 2.0; // blocks per tick

    private final Vec3 start;
    private final Vec3 forward;
    private final Vec3 side;
    private final int length = Config.BEAM_LENGTH.get();
    private final int radius = Config.BEAM_RADIUS.get();
    private double travelled;

    public BeamStrike(ServerLevel level, UUID ownerId, Vec3 start, Vec3 forward) {
        super(level, ownerId);
        this.start = start;
        this.forward = forward;
        this.side = new Vec3(-forward.z, 0, forward.x);
    }

    @Override
    protected boolean update() {
        if (age < CHARGE_TICKS) {
            if (age == 0) sound(SoundEvents.BEACON_ACTIVATE, start, 4.0F, 0.6F);
            if (age % 5 == 0) {
                for (int d = 0; d <= length; d += 3) {
                    particles(ParticleTypes.END_ROD, start.add(forward.scale(d)).add(0, 1, 0), 1, 0.1);
                }
            }
            return false;
        }
        if (age == CHARGE_TICKS) sound(SoundEvents.LIGHTNING_BOLT_THUNDER, start, 6.0F, 0.7F);

        double end = Math.min(length, travelled + SPEED);
        for (; travelled < end; travelled += 0.5) {
            carve(start.add(forward.scale(travelled)));
        }
        Vec3 head = start.add(forward.scale(travelled));
        for (int h = 0; h < 30; h += 2) {
            particles(ParticleTypes.END_ROD, head.add(0, h, 0), 4, 0.4);
        }
        particles(ParticleTypes.EXPLOSION, head, 4, radius);
        hurtAround(head, radius + 1);
        if (age % 4 == 0) sound(SoundEvents.GENERIC_EXPLODE, head, 4.0F, 0.8F);
        return travelled >= length;
    }

    private void carve(Vec3 center) {
        for (int w = -radius; w <= radius; w++) {
            for (int v = -radius; v <= radius; v++) {
                if (w * w + v * v > radius * radius) continue;
                queueBlock(BlockPos.containing(center.add(side.scale(w)).add(0, v, 0)));
            }
        }
    }
}
