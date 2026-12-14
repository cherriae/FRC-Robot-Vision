package com.mercury1089.detection;

import org.wpilib.command3.Command;
import org.wpilib.command3.Trigger;

/** Commands v3 camera bindings, inherited by {@link Camera}. */
public abstract class CameraCommands {
    public abstract boolean seesRobotWithin(double meters);
    public abstract boolean seesRobot();
    public abstract boolean seesGamePiece();

    /** A trigger that is true while a robot is closer than this, in meters. */
    public Trigger robotNearby(double meters) {
        return new Trigger(() -> seesRobotWithin(meters));
    }

    /** A trigger that is true while it sees a game piece. */
    public Trigger gamePieceSeen() {
        return new Trigger(this::seesGamePiece);
    }

    /** A command that waits until it sees a game piece. */
    public Command waitUntilSeesGamePiece() {
        return Command.waitUntil(this::seesGamePiece).named("Wait for game piece");
    }

    /** A command that waits until it sees a robot. */
    public Command waitUntilSeesRobot() {
        return Command.waitUntil(this::seesRobot).named("Wait for robot");
    }

    /** A command that waits until no robot is closer than this, in meters. */
    public Command waitUntilNoRobotWithin(double meters) {
        return Command.waitUntil(() -> !seesRobotWithin(meters)).named("Wait for clear path");
    }
}
