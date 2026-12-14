package com.mercury1089.detection;

import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.system.Timer;

/** Drives to a game piece using Commands v3, yielding once per driving iteration. */
public final class DriveToGamePieceCommand {
    private DriveToGamePieceCommand() {}

    /**
     * @param camera camera that sees game pieces
     * @param driveRobotRelative drivetrain output accepting robot-relative speeds
     * @param maxSpeedMetersPerSecond maximum speed in meters per second
     * @param intakeOnBack whether the intake is on the back
     * @param arriveDistanceMeters stopping distance from the robot center, in meters
     * @param drivetrain mechanism exclusively required while driving
     */
    public static Command create(Camera camera, Consumer<ChassisVelocities> driveRobotRelative,
            double maxSpeedMetersPerSecond, boolean intakeOnBack, double arriveDistanceMeters, Mechanism drivetrain) {
        return create(camera, driveRobotRelative, maxSpeedMetersPerSecond, intakeOnBack,
                arriveDistanceMeters, drivetrain, Timer::getTimestamp);
    }

    static Command create(Camera camera, Consumer<ChassisVelocities> driveRobotRelative,
            double maxSpeedMetersPerSecond, boolean intakeOnBack, double arriveDistanceMeters,
            Mechanism drivetrain, DoubleSupplier clock) {
        DriveToGamePieceController controller = new DriveToGamePieceController(
                camera, driveRobotRelative, maxSpeedMetersPerSecond, intakeOnBack, arriveDistanceMeters, clock);
        return drivetrain.run(coroutine -> {
            controller.initialize();
            while (!controller.isFinished()) {
                controller.execute();
                coroutine.yield();
            }
        }).whenExited(controller::stop).named("Drive to game piece");
    }
}
