package com.mercury1089.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.wpilib.command3.Command;
import org.wpilib.command3.Mechanism;
import org.wpilib.command3.Scheduler;
import org.wpilib.command3.Trigger;
import org.wpilib.hardware.hal.HAL;
import org.wpilib.math.kinematics.ChassisVelocities;

class CommandBindingsTest {
    private final Scheduler scheduler = Scheduler.createIndependentScheduler();
    private final CameraTest.TestCamera camera = CameraTest.camera();
    private final Mechanism drivetrain = new Mechanism() {
        @Override
        public boolean controllableDuringDisabled() {
            return true;
        }
    };
    private ChassisVelocities output = new ChassisVelocities();
    private final Command command = DriveToGamePieceCommand.create(
            camera, speeds -> output = speeds, 2, false, 0.5, drivetrain, () -> camera.time);

    @BeforeAll
    static void initializeHal() {
        assertTrue(HAL.initialize());
    }

    @Test
    void doesNotRequireCommandsV2() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("org.wpilib.command2.Command"));
    }

    @AfterEach
    void cancelCommands() {
        scheduler.cancelAll();
        scheduler.run();
    }

    @Test
    void yieldsBetweenIterationsAndStopsOnCancellation() {
        assertTrue(command.requires(drivetrain));
        camera.show(new double[] {0, 0, 0});
        scheduler.schedule(command);
        scheduler.run();
        assertTrue(scheduler.isRunning(command));
        assertTrue(output.vx > 0);
        scheduler.cancel(command);
        scheduler.run();
        assertFalse(scheduler.isScheduledOrRunning(command));
        assertEquals(0, output.vx);
        assertEquals(0, output.omega);
    }

    @Test
    void completesAtTargetAndCanBeScheduledAgain() {
        camera.show(new double[] {0, 0, -45});
        scheduler.schedule(command);
        scheduler.run();
        scheduler.run();
        assertFalse(scheduler.isScheduledOrRunning(command));
        assertEquals(0, output.vx);
        camera.show(new double[] {0, 0, 0});
        scheduler.schedule(command);
        scheduler.run();
        assertTrue(scheduler.isRunning(command));
        assertTrue(output.vx > 0);
    }

    @Test
    void waitCommandsFollowCameraObservations() {
        Command wait = camera.waitUntilSeesGamePiece();
        scheduler.schedule(wait);
        scheduler.run();
        assertTrue(scheduler.isRunning(wait));
        camera.show(new double[] {0, 0, 0});
        scheduler.run();
        assertFalse(scheduler.isScheduledOrRunning(wait));
        Trigger pieceSeen = camera.gamePieceSeen();
        Scheduler.getDefault().run();
        assertTrue(pieceSeen.getAsBoolean());
        camera.show(new double[] {1, 0, 0});
        Trigger robotNearby = camera.robotNearby(2);
        Scheduler.getDefault().run();
        assertTrue(robotNearby.getAsBoolean());
        Command robot = camera.waitUntilSeesRobot();
        scheduler.schedule(robot);
        scheduler.run();
        assertFalse(scheduler.isScheduledOrRunning(robot));
        Command clear = camera.waitUntilNoRobotWithin(2);
        scheduler.schedule(clear);
        scheduler.run();
        assertTrue(scheduler.isRunning(clear));
        camera.show();
        scheduler.run();
        assertFalse(scheduler.isScheduledOrRunning(clear));
    }
}
