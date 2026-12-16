package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class StampedMemoTest {

    @Test
    void aValueIsKeptUnderTheSameStamp() {
        StampedMemo<String, String> memo = new StampedMemo<>();
        Object stamp = new Object();

        assertNull(memo.get(stamp, "poke_ball"));
        memo.put("poke_ball", "baked");

        assertEquals("baked", memo.get(stamp, "poke_ball"));
        assertNull(memo.get(stamp, "great_ball"));
    }

    // The stamp is the model manager's missing model, baked again at each reload: an equal one is still another.
    @Test
    void anotherStampDropsEverythingKept() {
        StampedMemo<String, String> memo = new StampedMemo<>();
        Object before = new String("missing");
        Object after = new String("missing");
        memo.get(before, "poke_ball");
        memo.put("poke_ball", "baked before the reload");

        assertNull(memo.get(after, "poke_ball"));
        assertNull(memo.get(after, "poke_ball"));
        assertNull(memo.get(before, "poke_ball"));
    }
}
