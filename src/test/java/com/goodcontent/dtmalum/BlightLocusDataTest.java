package com.goodcontent.dtmalum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

class BlightLocusDataTest {
    @Test
    void savedClaimCannotRestartTheNativeEventAfterReload() {
        long selectedCell = ((long) -9 << 32) ^ (17L & 0xffffffffL);
        BlightLocusData initial = new BlightLocusData();

        assertTrue(initial.claim(selectedCell));
        assertFalse(initial.claim(selectedCell));

        CompoundTag saved = initial.save(new CompoundTag());
        BlightLocusData restored = BlightLocusData.load(saved);
        assertFalse(restored.claim(selectedCell));
        assertTrue(restored.claim(selectedCell + 1));
    }

    @Test
    void unreadableClaimsRemainUnmodifiedAndNeverAdmitSites() {
        CompoundTag absent = new CompoundTag();
        CompoundTag wrongContainer = new CompoundTag(); wrongContainer.putLongArray("attempted_cells", new long[]{7});
        CompoundTag wrongElement = new CompoundTag();
        ListTag strings = new ListTag(); strings.add(StringTag.valueOf("previous claims")); wrongElement.put("attempted_cells", strings);
        CompoundTag duplicate = new CompoundTag();
        ListTag keys = new ListTag(); keys.add(LongTag.valueOf(7)); keys.add(LongTag.valueOf(7)); duplicate.put("attempted_cells",keys);
        for (CompoundTag raw : List.of(absent, wrongContainer, wrongElement, duplicate)) {
            BlightLocusData data = BlightLocusData.load(raw);
            assertFalse(data.canClaim());
            assertFalse(data.claim(7));
            assertFalse(data.claim(8));
            assertFalse(data.isDirty());
            assertEquals(raw, data.save(new CompoundTag()));
        }
    }

    @Test
    void aCanonicalEmptyClaimsListStillAcceptsTheFirstSite() {
        CompoundTag saved = new BlightLocusData().save(new CompoundTag());
        BlightLocusData restarted = BlightLocusData.load(saved);
        assertTrue(restarted.canClaim());
        assertTrue(restarted.claim(7));
        assertTrue(restarted.isDirty());
    }
}
