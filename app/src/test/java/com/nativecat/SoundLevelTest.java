package com.nativecat;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SoundLevelTest {

    @Test
    public void endsAndMiddle() {
        assertEquals(0f, SoundLevel.gain(0), 1e-6);
        assertEquals(1f, SoundLevel.gain(100), 1e-6);
        assertEquals(0.25f, SoundLevel.gain(50), 1e-6); // 절반이면 1/4 (약 -12dB)
    }

    @Test
    public void outOfRangeIsClamped() {
        assertEquals(0f, SoundLevel.gain(-20), 1e-6);
        assertEquals(1f, SoundLevel.gain(150), 1e-6);
        assertEquals(100, SoundLevel.clamp(101));
        assertEquals(0, SoundLevel.clamp(-1));
    }

    @Test
    public void louderSettingIsNeverQuieter() {
        for (int p = 1; p <= 100; p++) {
            assertEquals(true, SoundLevel.gain(p) > SoundLevel.gain(p - 1));
        }
    }
}
