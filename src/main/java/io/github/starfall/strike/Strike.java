package io.github.starfall.strike;

import io.github.starfall.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One running skill. Everything happens on the server, so all players see the same result. */
public abstract class Strike {
    protected final ServerLevel level;
    protected final UUID ownerId;
    protected ServerPlayer owner;
    protected int age;
    private final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    private final Set<BlockPos> queued = new HashSet<>();

    protected Strike(ServerLevel level, UUID ownerId) {
        this.level = level;
        this.ownerId = ownerId;
    }

    UUID ownerId() {
        return ownerId;
    }

    /** Advances the animation. Returns true when no more blocks will be queued. */
    protected abstract boolean update();

    /** Returns the number of blocks removed. */
    int destroy(int budget) {
        int removed = 0;
        int checked = 0;
        while (removed < budget && checked < budget * 4 && !queue.isEmpty()) {
            checked++;
            if (tryRemove(queue.poll())) {
                removed++;
            }
        }
        return removed;
    }

    /** Returns true when the strike is finished. */
    boolean tick() {
        owner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != level) {
            return true; // caster left the server or the dimension
        }
        boolean animationDone = update();
        age++;
        return animationDone && queue.isEmpty();
    }

    protected void queueBlock(BlockPos pos) {
        if (Config.DESTROY_BLOCKS.get() && !level.isOutsideBuildHeight(pos) && queued.add(pos)) {
            queue.add(pos);
        }
    }

    private boolean tryRemove(BlockPos pos) {
        if (owner == null || !owner.mayBuild() || !level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) return false; // bedrock etc.
        if (Config.PROTECT_CONTAINERS.get() && state.hasBlockEntity()) return false;
        if (!level.mayInteract(owner, pos)) return false; // spawn protection, world border
        // Lets land-claim mods cancel the removal
        if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, owner))) return false;
        return level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    protected void hurtAround(Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        float damage = Config.DAMAGE.get().floatValue();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (target == owner || target instanceof ArmorStand) continue;
            if (target instanceof OwnableEntity pet && ownerId.equals(pet.getOwnerUUID())) continue;
            if (target instanceof Player other && (!Config.DAMAGE_PLAYERS.get() || !owner.canHarmPlayer(other))) continue;
            if (target.position().distanceTo(center) > radius + 1) continue;
            target.hurt(level.damageSources().indirectMagic(owner, owner), damage);
        }
    }

    protected void particles(ParticleOptions type, Vec3 pos, int count, double spread) {
        int amount = Math.max(1, (int) Math.round(count * Config.PARTICLES.get()));
        for (ServerPlayer viewer : level.players()) {
            level.sendParticles(viewer, type, true, pos.x, pos.y, pos.z, amount, spread, spread, spread, 0.02);
        }
    }

    protected void sound(SoundEvent sound, Vec3 pos, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
