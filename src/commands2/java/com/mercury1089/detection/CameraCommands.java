package com.mercury1089.detection;

import org.wpilib.command2.Command;
import org.wpilib.command2.WaitUntilCommand;
import org.wpilib.command2.button.Trigger;

/** Commands v2 camera bindings, inherited by {@link Camera}. */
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
        return new WaitUntilCommand(this::seesGamePiece);
    }

    /** A command that waits until it sees a robot. */
    public Command waitUntilSeesRobot() {
        return new WaitUntilCommand(this::seesRobot);
    }

    /** A command that waits until no robot is closer than this, in meters. */
    public Command waitUntilNoRobotWithin(double meters) {
        return new WaitUntilCommand(() -> !seesRobotWithin(meters));
    }
}
