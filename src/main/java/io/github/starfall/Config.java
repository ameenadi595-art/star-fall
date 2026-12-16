package io.github.starfall;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server config: <world>/serverconfig/starfall-server.toml */
public final class Config {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue DESTROY_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue PROTECT_CONTAINERS;
    public static final ForgeConfigSpec.BooleanValue DAMAGE_PLAYERS;
    public static final ForgeConfigSpec.BooleanValue OP_ONLY;
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK;
    public static final ForgeConfigSpec.IntValue BEAM_LENGTH;
    public static final ForgeConfigSpec.IntValue BEAM_RADIUS;
    public static final ForgeConfigSpec.IntValue CRATER_RADIUS;
    public static final ForgeConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.DoubleValue DAMAGE;
    public static final ForgeConfigSpec.DoubleValue PARTICLES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        DESTROY_BLOCKS = b.comment("Skills remove blocks").define("destroyBlocks", true);
        PROTECT_CONTAINERS = b.comment("Keep chests, furnaces and other block entities").define("protectContainers", true);
        DAMAGE_PLAYERS = b.comment("Skills can hurt other players").define("damagePlayers", false);
        OP_ONLY = b.comment("Only operators can use the remote").define("opOnly", false);
        BLOCKS_PER_TICK = b.comment("Max blocks removed per tick by all strikes. Lower = less lag")
                .defineInRange("blocksPerTick", 250, 20, 5000);
        BEAM_LENGTH = b.defineInRange("beamLength", 48, 8, 128);
        BEAM_RADIUS = b.defineInRange("beamRadius", 3, 1, 8);
        CRATER_RADIUS = b.defineInRange("craterRadius", 4, 1, 10);
        COOLDOWN_SECONDS = b.defineInRange("cooldownSeconds", 15, 0, 3600);
        DAMAGE = b.comment("Damage per hit (2 = one heart)").defineInRange("damage", 40.0, 0.0, 1000.0);
        PARTICLES = b.comment("Particle amount. Lower for weak PCs").defineInRange("particleMultiplier", 0.6, 0.1, 2.0);
        SPEC = b.build();
    }

    private Config() {}
}
