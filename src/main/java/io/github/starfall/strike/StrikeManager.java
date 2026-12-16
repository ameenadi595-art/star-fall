package io.github.starfall.strike;

import io.github.starfall.Config;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Runs active strikes and shares one block budget between them to limit lag. */
public final class StrikeManager {
    private static final List<Strike> ACTIVE = new ArrayList<>();

    public static void add(Strike strike) {
        ACTIVE.add(strike);
    }

    public static boolean isBusy(UUID owner) {
        return ACTIVE.stream().anyMatch(s -> s.ownerId().equals(owner));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        ACTIVE.removeIf(Strike::tick);
        int budget = Config.BLOCKS_PER_TICK.get();
        for (int i = 0; i < ACTIVE.size() && budget > 0; i++) {
            int share = Math.max(1, budget / (ACTIVE.size() - i));
            budget -= ACTIVE.get(i).destroy(share);
        }
        // Rotate so every player gets a turn when the budget is small
        if (ACTIVE.size() > 1) Collections.rotate(ACTIVE, 1);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    private StrikeManager() {}
}
