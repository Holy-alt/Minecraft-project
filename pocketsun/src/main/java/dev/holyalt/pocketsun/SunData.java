package dev.holyalt.pocketsun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Состояние хранится в мире, поэтому перезаход и перезапуск сервера таймер не сбрасывают. */
public class SunData extends SavedData {
    public enum Phase { IDLE, COUNTDOWN, DESTROYED }

    Phase phase = Phase.IDLE;
    BlockPos pos = BlockPos.ZERO;
    int ticks;
    // курсор разрушения: текущий слой сферы и позиция внутри него
    int shell = 1;
    int cursor;

    public static SunData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(SunData::new, SunData::load), PocketSun.ID);
    }

    public boolean isIdle() {
        return phase == Phase.IDLE;
    }

    private static SunData load(CompoundTag tag, HolderLookup.Provider registries) {
        SunData data = new SunData();
        data.phase = Phase.values()[tag.getInt("phase")];
        data.pos = BlockPos.of(tag.getLong("pos"));
        data.ticks = tag.getInt("ticks");
        data.shell = Math.max(1, tag.getInt("shell"));
        data.cursor = tag.getInt("cursor");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("phase", phase.ordinal());
        tag.putLong("pos", pos.asLong());
        tag.putInt("ticks", ticks);
        tag.putInt("shell", shell);
        tag.putInt("cursor", cursor);
        return tag;
    }
}
