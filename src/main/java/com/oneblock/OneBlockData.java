package com.oneblock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Tien do cua the gioi, duoc luu cung file save. */
public class OneBlockData extends SavedData {
    public static final int DIRT = 0;
    public static final int CHEST = 1;
    public static final int RANDOM = 2;

    public boolean initialized;
    public int phase = DIRT;
    public int dirtBroken;

    public static OneBlockData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(OneBlockData::load, OneBlockData::new, "oneblock");
    }

    private static OneBlockData load(CompoundTag tag) {
        OneBlockData data = new OneBlockData();
        data.initialized = tag.getBoolean("initialized");
        data.phase = tag.getInt("phase");
        data.dirtBroken = tag.getInt("dirtBroken");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("initialized", initialized);
        tag.putInt("phase", phase);
        tag.putInt("dirtBroken", dirtBroken);
        return tag;
    }
}
