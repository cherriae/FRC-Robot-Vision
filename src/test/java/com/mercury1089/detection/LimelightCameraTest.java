package com.mercury1089.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.limelightvision.Limelight;
import com.limelightvision.LimelightResults;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class LimelightCameraTest {
    private double time = 100;
    private LimelightResults results = new LimelightResults();
    private final LimelightCamera camera = new LimelightCamera("test-camera", () -> results) {
        @Override
        protected double now() {
            return time;
        }
    };

    @Test
    void reportsMissingData() {
        assertTrue(camera.readFrame().problem.startsWith("No data from test-camera"));
    }

    @Test
    void convertsNanosecondReceiveTimeAndMillisecondLatency() {
        results = Limelight.decode(HexFormat.of().parseHex("82a2746c14a2636c0a"), 100_000_000_000L);
        assertEquals("", results.error);
        Camera.Frame frame = camera.readFrame();
        assertNull(frame.problem);
        assertEquals(99.97, frame.timestampSeconds, 1e-9);
        assertNull(camera.readFrame());
    }

    @Test
    void reportsStaleDataEvenWhenFirstReadIsLate() {
        results = Limelight.decode(new byte[] {(byte) 0x80}, 99_000_000_000L);
        assertEquals("No new pictures from test-camera", camera.readFrame().problem);
    }

    @Test
    void acceptsNewFramesAfterStaleData() {
        results = Limelight.decode(new byte[] {(byte) 0x80}, 100_000_000_000L);
        assertNotNull(camera.readFrame());
        time = 100.6;
        assertEquals("No new pictures from test-camera", camera.readFrame().problem);
        results = Limelight.decode(new byte[] {(byte) 0x80}, 100_600_000_000L);
        assertNull(camera.readFrame().problem);
    }

    @Test
    void reportsDecodeErrors() {
        results = Limelight.decode(new byte[] {(byte) 0xc1}, 100_000_000_000L);
        assertTrue(camera.readFrame().problem.startsWith("Invalid data from test-camera"));
    }
}
