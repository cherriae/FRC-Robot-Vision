package com.mercury1089.detection;

import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import org.wpilib.command2.FunctionalCommand;
import org.wpilib.command2.Subsystem;
import org.wpilib.math.kinematics.ChassisVelocities;
import org.wpilib.system.Timer;

/** Drives to a game piece using Commands v2. Add {@code withTimeout(3)} if it could be blocked. */
public class DriveToGamePieceCommand extends FunctionalCommand {

    /**
     * @param camera camera that sees game pieces
     * @param driveRobotRelative drivetrain output accepting robot-relative speeds
     * @param maxSpeed maximum speed in meters per second
     * @param intakeOnBack whether the intake is on the back
     * @param arriveDistance stopping distance from the robot center, in meters
     * @param drivetrain subsystem exclusively required while driving
     */
    public DriveToGamePieceCommand(Camera camera, Consumer<ChassisVelocities> driveRobotRelative,
            double maxSpeed, boolean intakeOnBack, double arriveDistance, Subsystem drivetrain) {
        this(camera, driveRobotRelative, maxSpeed, intakeOnBack, arriveDistance, drivetrain, Timer::getTimestamp);
    }

    DriveToGamePieceCommand(Camera camera, Consumer<ChassisVelocities> driveRobotRelative,
            double maxSpeed, boolean intakeOnBack, double arriveDistance, Subsystem drivetrain, DoubleSupplier clock) {
        this(new DriveToGamePieceController(
                camera, driveRobotRelative, maxSpeed, intakeOnBack, arriveDistance, clock), drivetrain);
    }

    private DriveToGamePieceCommand(DriveToGamePieceController controller, Subsystem drivetrain) {
        super(controller::initialize, controller::execute, interrupted -> controller.stop(),
                controller::isFinished, drivetrain);
    }
}
