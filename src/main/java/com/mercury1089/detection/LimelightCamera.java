package com.mercury1089.detection;

import com.limelightvision.DetectorTarget;
import com.limelightvision.Limelight;
import com.limelightvision.LimelightResults;
import java.util.function.Supplier;

/** A LimelightLib 2 camera running a neural detector pipeline. Made with {@link Camera#limelight}. */
class LimelightCamera extends Camera {
    private final String name;
    private final Supplier<LimelightResults> results;
    private double lastReceiveTime = -1;

    LimelightCamera(String name) {
        this.name = name == null || name.isBlank() ? "limelight" : name;
        Limelight camera = new Limelight(this.name);
        results = camera::getLatestResults;
    }

    LimelightCamera(String name, Supplier<LimelightResults> results) {
        this.name = name;
        this.results = results;
    }

    @Override
    Frame readFrame() {
        LimelightResults newest = results.get();
        double receivedAt = newest.receiveTimestampSeconds;
        Frame frame = new Frame(receivedAt
                - (newest.targetingLatencyMillis + newest.captureLatencyMillis) / 1000.0);
        if (receivedAt <= 0) {
            frame.problem = "No data from " + name + " (check the name and that it is on)";
        } else if (now() - receivedAt > 0.5) {
            frame.problem = "No new pictures from " + name;
        } else if (!newest.error.isEmpty()) {
            frame.problem = "Invalid data from " + name + ": " + newest.error;
        } else if (receivedAt == lastReceiveTime) {
            return null;
        } else {
            lastReceiveTime = receivedAt;
            readDetections(newest.detectorTargets, frame);
        }
        return frame;
    }

    static void readDetections(DetectorTarget[] targets, Frame frame) {
        for (DetectorTarget target : targets) {
            frame.detections.add(new Detection(target.classId, target.txDegreesNoCrosshair, target.tyDegreesNoCrosshair));
        }
    }
}
