package com.mercury1089.detection;

import org.wpilib.math.util.MathUtil;
import org.wpilib.math.geometry.Translation2d;
import org.wpilib.math.kinematics.ChassisVelocities;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/**
 * Shared target tracking and driving behavior for both command frameworks.
 */
// How it works:
//   1. pick the closest piece and STICK with that one (don't jump to a different piece)
//   2. turn toward it and drive at it, slowing down as it gets close
//   3. right at the end the piece goes under the bumper and the camera can't see it. if it was
//      close and almost straight ahead, keep driving slowly "blind" for as long as it should take
//   4. stop when it's close enough, after the blind push, or if a far away piece disappears
class DriveToGamePieceController {
    static final double TURN_GAIN = 3.0; // how hard it turns toward the piece
    static final double DRIVE_GAIN = 1.5; // how fast it drives for how far away the piece is
    static final double MAX_TURN_SPEED = 3.0; // rad/s
    static final double LOST_TIMEOUT = 0.5; // give up if a piece vanishes for this long
    static final double CLOSE_DISTANCE = 1.2; // a piece closer than this can do the blind push
    static final double BLIND_SPEED = 0.75; // how fast the blind push goes (m/s)
    static final double SAME_PIECE_DISTANCE = 0.5; // a sighting this close to our piece is still our piece
    static final double BLIND_MAX_ANGLE_DEGREES = 15.0; // only blind push if the piece was almost straight ahead

    private final Camera camera;
    private final Consumer<ChassisVelocities> driveRobotRelative;
    private final double maxSpeed;
    private final boolean intakeOnBack;
    private final double arriveDistance;
    private final DoubleSupplier clock;
    private boolean arrived = false;
    private double lastSeenTime = 0.0;
    private Translation2d lockedPiece = null; // the piece we picked (from the robot)
    private Translation2d lockedPieceOnField = null; // same piece, on the field (if the camera has usePose)
    private boolean drivingBlind = false;
    private double blindSeconds = 0.0;

    /**
     * @param camera the camera that sees game pieces
     * @param driveRobotRelative your drivetrain's method that takes robot-relative ChassisVelocities
     * @param maxSpeed the fastest to drive, in meters per second
     * @param intakeOnBack true if the intake is on the back, so the robot backs onto the piece
     * @param arriveDistance stop when the piece is this close to the robot's center, in meters. Use
     *     about half your robot's length with bumpers, where the intake grabs it.
     * @param clock the current time in seconds
     */
    DriveToGamePieceController(
            Camera camera,
            Consumer<ChassisVelocities> driveRobotRelative,
            double maxSpeed,
            boolean intakeOnBack,
            double arriveDistance,
            DoubleSupplier clock) {
        this.camera = camera;
        this.driveRobotRelative = driveRobotRelative;
        this.maxSpeed = maxSpeed;
        this.intakeOnBack = intakeOnBack;
        this.arriveDistance = arriveDistance;
        this.clock = clock;
    }

    public void initialize() {
        arrived = false;
        lockedPiece = null;
        lockedPieceOnField = null;
        drivingBlind = false;
        lastSeenTime = now();
    }

    public void execute() {
        Sighting seen = findLockedPiece();

        // we can see it: drive at it
        if (seen != null) {
            Translation2d piece = seen.getRobotRelativePosition();
            lockedPiece = piece;
            lockedPieceOnField = seen.getFieldPosition();
            drivingBlind = false;
            lastSeenTime = now();
            if (piece.getNorm() <= arriveDistance) {
                arrived = true;
                driveRobotRelative.accept(new ChassisVelocities());
                return;
            }
            driveRobotRelative.accept(speedsToward(piece, maxSpeed, intakeOnBack));
            return;
        }

        // we can't see it. if it was close and straight ahead, do the blind push. otherwise wait
        boolean wasClose = lockedPiece != null && lockedPiece.getNorm() < CLOSE_DISTANCE;
        boolean wasAhead = lockedPiece != null && Math.abs(angleFromIntake(lockedPiece)) <= BLIND_MAX_ANGLE_DEGREES;
        if (!wasClose || !wasAhead) {
            driveRobotRelative.accept(new ChassisVelocities());
            return;
        }

        // start the blind push: work out how long it should take to get there
        if (!drivingBlind) {
            drivingBlind = true;
            double distanceLeft = Math.max(0.0, lockedPiece.getNorm() - arriveDistance);
            blindSeconds = distanceLeft / blindSpeed();
            lastSeenTime = now();
        }
        if (now() - lastSeenTime >= blindSeconds) {
            arrived = true;
            driveRobotRelative.accept(new ChassisVelocities());
            return;
        }
        driveRobotRelative.accept(blindSpeeds());
    }

    public boolean isFinished() {
        if (arrived) {
            return true;
        }
        return !drivingBlind && now() - lastSeenTime >= LOST_TIMEOUT;
    }

    public void stop() {
        driveRobotRelative.accept(new ChassisVelocities());
    }

    // find our piece in what the camera sees now (null if it's not there)
    private Sighting findLockedPiece() {
        if (lockedPiece == null) {
            return camera.getClosestGamePiece();
        }

        Sighting best = null;
        double bestDistance = SAME_PIECE_DISTANCE;
        for (Sighting sighting : camera.getGamePieces()) {
            double distance;
            if (lockedPieceOnField != null && sighting.getFieldPosition() != null) {
                distance = sighting.getFieldPosition().getDistance(lockedPieceOnField);
            } else {
                distance = sighting.getRobotRelativePosition().getDistance(lockedPiece);
            }
            if (distance <= bestDistance) {
                best = sighting;
                bestDistance = distance;
            }
        }

        if (best == null && lockedPieceOnField == null) {
            return camera.getClosestGamePiece();
        }
        return best;
    }

    // which way the piece is from the intake (0 = right in front of it)
    private double angleFromIntake(Translation2d piece) {
        double angle = Math.toDegrees(Math.atan2(piece.getY(), piece.getX()));
        if (intakeOnBack) {
            angle = MathUtil.inputModulus(angle - 180.0, -180.0, 180.0);
        }
        return angle;
    }

    // the time now (tests swap this out)
    double now() {
        return clock.getAsDouble();
    }

    private double blindSpeed() {
        return Math.min(BLIND_SPEED, maxSpeed);
    }

    private ChassisVelocities blindSpeeds() {
        double speed = blindSpeed();
        if (intakeOnBack) {
            speed = -speed;
        }
        return new ChassisVelocities(speed, 0.0, 0.0);
    }

    // turn toward the target, and drive forward more the more we're facing it
    // (cos = 1 when facing it, 0 when it's off to the side, so we don't drive sideways past it)
    static ChassisVelocities speedsToward(Translation2d target, double maxSpeed, boolean intakeOnBack) {
        double angleToTarget = Math.atan2(target.getY(), target.getX());
        if (intakeOnBack) {
            angleToTarget = MathUtil.angleModulus(angleToTarget - Math.PI);
        }

        double turnSpeed = TURN_GAIN * angleToTarget;
        turnSpeed = Math.clamp(turnSpeed, -MAX_TURN_SPEED, MAX_TURN_SPEED);

        double driveSpeed = Math.min(maxSpeed, DRIVE_GAIN * target.getNorm());
        driveSpeed = driveSpeed * Math.max(0.0, Math.cos(angleToTarget));
        if (intakeOnBack) {
            driveSpeed = -driveSpeed;
        }
        return new ChassisVelocities(driveSpeed, 0.0, turnSpeed);
    }
}
