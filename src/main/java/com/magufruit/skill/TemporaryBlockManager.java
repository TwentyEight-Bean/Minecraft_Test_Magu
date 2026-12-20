package com.magufruit.skill;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Quan ly cac mang da bazan / khe nut dung nham tam thoi cho Noi tai [Magma Walker].
 * Luu trang thai nuoc goc va khoi phuc sach se sau ~2.0 giay (40 ticks) — khong pha hong song/bien!
 */
public final class TemporaryBlockManager {
    private static final Map<ResourceKey<Level>, Map<BlockPos, Entry>> TEMP_BLOCKS = new HashMap<>();

    private static class Entry {
        final BlockState originalState;
        final BlockState placedState;
        int ticksRemaining;

        Entry(BlockState originalState, BlockState placedState, int ticksRemaining) {
            this.originalState = originalState;
            this.placedState = placedState;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private TemporaryBlockManager() {}

    public static void placeTemporary(ServerLevel level, BlockPos pos, BlockState newState, int durationTicks) {
        Map<BlockPos, Entry> dimMap = TEMP_BLOCKS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        BlockPos imm = pos.immutable();
        Entry existing = dimMap.get(imm);
        if (existing != null) {
            existing.ticksRemaining = Math.max(existing.ticksRemaining, durationTicks);
            return;
        }
        BlockState old = level.getBlockState(imm);
        level.setBlock(imm, newState, 3);
        dimMap.put(imm, new Entry(old, newState, durationTicks));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel sl)) return;
        Map<BlockPos, Entry> dimMap = TEMP_BLOCKS.get(sl.dimension());
        if (dimMap == null || dimMap.isEmpty()) return;

        Iterator<Map.Entry<BlockPos, Entry>> it = dimMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Entry> e = it.next();
            Entry data = e.getValue();
            data.ticksRemaining--;
            if (data.ticksRemaining <= 0) {
                BlockPos pos = e.getKey();
                if (sl.isLoaded(pos) && sl.getBlockState(pos).is(data.placedState.getBlock())) {
                    sl.setBlock(pos, data.originalState, 3);
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Map.Entry<ResourceKey<Level>, Map<BlockPos, Entry>> dimEntry : TEMP_BLOCKS.entrySet()) {
            ServerLevel sl = event.getServer().getLevel(dimEntry.getKey());
            if (sl == null) continue;
            for (Map.Entry<BlockPos, Entry> b : dimEntry.getValue().entrySet()) {
                if (sl.isLoaded(b.getKey()) && sl.getBlockState(b.getKey()).is(b.getValue().placedState.getBlock())) {
                    sl.setBlock(b.getKey(), b.getValue().originalState, 2);
                }
            }
        }
        TEMP_BLOCKS.clear();
    }
}
