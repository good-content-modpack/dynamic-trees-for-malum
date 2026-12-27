package com.goodcontent.dtmalum;

import com.mojang.logging.LogUtils;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

/** Durable once-only claims for selected Overworld district cells. */
public final class BlightLocusData extends SavedData {
    private static final String DATA_NAME = "dtmalum_blight_loci";
    private static final String CELLS_KEY = "attempted_cells";
    private final Set<Long> attemptedCells = new HashSet<>();
    private final CompoundTag opaque;

    public BlightLocusData() { this(null); }
    private BlightLocusData(CompoundTag opaque) { this.opaque = opaque; }
    public boolean canClaim() { return opaque == null; }

    public static BlightLocusData get(net.minecraft.server.level.ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(BlightLocusData::load, BlightLocusData::new, DATA_NAME);
    }

    public boolean claim(long cellKey) {
        if (!canClaim() || !attemptedCells.add(cellKey)) {
            return false;
        }
        setDirty();
        return true;
    }

    static BlightLocusData load(CompoundTag tag) {
        if (!tag.getAllKeys().equals(Set.of(CELLS_KEY)) || !(tag.get(CELLS_KEY) instanceof ListTag cells)
                || (cells.getElementType() != Tag.TAG_LONG && !(cells.isEmpty() && cells.getElementType() == Tag.TAG_END)))
            return readOnly(tag);
        BlightLocusData data = new BlightLocusData();
        for (Tag cell : cells) {
            if (!(cell instanceof LongTag key) || !data.attemptedCells.add(key.getAsLong())) return readOnly(tag);
        }
        return data;
    }

    private static BlightLocusData readOnly(CompoundTag tag) {
        LogUtils.getLogger().warn("Unreadable Malum blight claims; preserving the save data and disabling new claims");
        return new BlightLocusData(tag.copy());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (!canClaim()) return opaque.copy();
        ListTag cells = new ListTag();
        attemptedCells.stream().sorted().forEach(key -> cells.add(LongTag.valueOf(key)));
        tag.put(CELLS_KEY, cells);
        return tag;
    }
}
