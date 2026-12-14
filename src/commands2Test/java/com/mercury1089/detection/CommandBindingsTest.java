package com.mercury1089.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.wpilib.command2.Command;
import org.wpilib.command2.Subsystem;
import org.wpilib.math.kinematics.ChassisVelocities;

class CommandBindingsTest {
    @Test
    void requiresDrivetrainAndStopsOnInterruption() {
        CameraTest.TestCamera camera = CameraTest.camera();
        Subsystem drivetrain = new Subsystem() {};
        ChassisVelocities[] output = {new ChassisVelocities()};
        DriveToGamePieceCommand command = new DriveToGamePieceCommand(
                camera, speeds -> output[0] = speeds, 2, false, 0.5, drivetrain, () -> camera.time);
        assertTrue(command.getRequirements().contains(drivetrain));
        camera.show(new double[] {0, 0, 0});
        command.initialize();
        command.execute();
        assertTrue(output[0].vx > 0);
        command.end(true);
        assertEquals(0, output[0].vx);
        assertEquals(0, output[0].omega);
    }

    @Test
    void doesNotRequireCommandsV3() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("org.wpilib.command3.Command"));
    }

    @Test
    void waitAndTriggerFollowCameraObservations() {
        CameraTest.TestCamera camera = CameraTest.camera();
        Command wait = camera.waitUntilSeesGamePiece();
        assertFalse(wait.isFinished());
        camera.show(new double[] {0, 0, 0});
        assertTrue(wait.isFinished());
        assertTrue(camera.gamePieceSeen().getAsBoolean());
        assertTrue(camera.waitUntilNoRobotWithin(2).isFinished());
        camera.show(new double[] {1, 0, 0});
        assertTrue(camera.robotNearby(2).getAsBoolean());
        assertTrue(camera.waitUntilSeesRobot().isFinished());
        assertFalse(camera.waitUntilNoRobotWithin(2).isFinished());
    }
}
