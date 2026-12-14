# Robot Detection

See **robots** and **game pieces** with a Limelight or PhotonVision camera, and find out where they are. Made by Aaryan Roy on FRC Team 1089 Mercury.

It works on its own: you don't need PathPlanner or any other library.

**`wpilib-2027` migration branch:** targets WPILib/GradleRIO `2027.0.0-alpha-8`, the `2027_alpha7` vendor ecosystem, and Java 25. This is prerelease Systemcore software; use `main` for the 2026 library. See the [official compatibility table](https://github.com/wpilibsuite/SystemcoreTesting#third-party-library-compatibility-by-wpilib-version).

```java
if (frontCamera.seesRobotWithin(1.5)) {
    // a robot is close
}

Sighting piece = intakeCamera.getClosestGamePiece();   // null if it sees none
if (piece != null) {
    System.out.println("Game piece " + piece.getDistanceMeters() + " m away");
}
```

## Install

Choose the Commands v2 or Commands v3 build. Do not install both: WPILib's command vendordeps conflict, and both Robot Detection variants provide the same Java classes.

After a 2027 release is published, install the matching descriptor using **WPILib: Manage Vendor Libraries > Install new libraries (online)**:

```
https://aarya470.github.io/FRC-Robot-Vision/RobotDetection-2027.json
https://aarya470.github.io/FRC-Robot-Vision/RobotDetection-commands3-2027.json
```

Install the matching **Commands V2** or **Commands v3** vendordep from WPILib. Install the camera vendor library you use:

- **PhotonVision:** the official [pinned development vendordep](https://github.com/PhotonVision/photonvision/releases/download/Dev/photonlib-v2027.0.0-alpha-2-90-g36248706.json), version `dev-v2027.0.0-alpha-2-90-g36248706`. Match the coprocessor version; the older `v2027.0.0-alpha-2` release is not compatible with Alpha 7/8.
- **Limelight:** [LimelightLib 2](https://limelightvision.github.io/limelightlib-public/LimelightLib-alpha7.json), version `2027.1.6-alpha7`. The adapter reads its typed MessagePack results; camera firmware must support that protocol. Geometry uses angles without crosshair offsets, as the previous raw detections did.
- **CTRE:** the supplied Phoenix 6 `26.70.0-alpha-2` manifest is included in `vendordeps/`, sourced from the [official vendor registry](https://github.com/wpilibsuite/vendor-json-repo/blob/main/2027_alpha7/Phoenix6-26.70.0-alpha-2.json). It is optional in consuming robot projects; driving still uses a callback rather than CTRE-specific APIs.

## Build locally

Set `JAVA_HOME` to the WPILib Java 25 JDK. On Windows it is normally `C:\Users\Public\wpilib\2027_alpha7\jdk`. Use `./gradlew` instead of `.\gradlew.bat` on Linux/macOS.

```powershell
.\gradlew.bat build -PcommandsVersion=2
.\gradlew.bat build -PcommandsVersion=3
.\gradlew.bat publishToMavenLocal -PcommandsVersion=3 '-PreleaseVersion=3.0.0-alpha.1'
```

Commands v3 is the default; select `-PcommandsVersion=2` for v2 compatibility. Outputs stay separate in `build/commands2/` and `build/commands3/`; installation descriptors go to `build/vendordeps/`. Local Maven coordinates are `io.github.aarya470:RobotDetection-java:<version>` for v2 and `io.github.aarya470:RobotDetection-commands3-java:<version>` for v3. Dependencies are not bundled. Run `python -m unittest discover -s tools -p 'test_*.py'` for tooling checks.

Shared camera and driving logic lives in `src/main/java`; framework adapters live in `src/commands2/java` and `src/commands3/java`. The same public `Camera` convenience methods return types from the selected command framework.

## Set up a camera

Make one `Camera` per camera, once, for example as a field in `RobotContainer`:

```java
import com.mercury1089.detection.Camera;
import com.mercury1089.detection.Sighting;

Camera frontCamera = Camera.limelight("limelight-front")   // or Camera.photonVision("CameraName")
    .mountedAt(0.30, 0.0, 0.75, 15, 0)
    .redRobotClasses(1)
    .blueRobotClasses(2)
    .gamePieceClasses(0)
    .usePose(() -> drivetrain.getPose());   // optional
```

**`mountedAt(forward, left, height, tiltDown, facing)`**, measured from the robot's center on the floor:

- **forward**, **left**: meters from the center (negative = behind, right)
- **height**: meters from the floor up to the lens
- **tiltDown**: degrees tilted down (0 = level)
- **facing**: 0 = forward, 90 = left, 180 = backward, -90 = right

Mount the camera well above (or below) the middle of the things it looks for. A camera at the same height looks straight across at them, so it can't tell how far away they are. `tools/camera_check.py` checks your numbers with one tape measurement (`python tools/camera_check.py --help`).

**Classes.** Your detection model gives each thing a class number. Tell the camera which is which: `redRobotClasses(...)` and `blueRobotClasses(...)` if the model tells alliances apart, `robotClasses(...)` if it doesn't, and `gamePieceClasses(...)`. Classes you don't list are ignored. With no classes at all, it sees nothing.

**Optional:**

- `usePose(() -> drivetrain.getPose())`: sightings also get field positions
- `robotHeight(meters)` (default 0.4) and `gamePieceHeight(meters)` (default 0.08): how high the middle of each is
- `maxDistance(meters)` (default 8): ignore anything farther

## Ask what it sees

| Method | Gives |
| --- | --- |
| `seesSomething()`, `seesRobot()`, `seesGamePiece()` | `true` or `false` |
| `seesRobotWithin(meters)`, `seesGamePieceWithin(meters)` | `true` if one is that close |
| `getClosestRobot()`, `getClosestGamePiece()` | a `Sighting`, or `null` if there is none |
| `getRobots()`, `getGamePieces()` | a list of `Sighting`s |
| `getStatus()` | `"OK"`, or why it sees nothing |

A `Sighting` has `getDistanceMeters()`, `getAngleDegrees()` (0 ahead, 90 left), `getRobotRelativePosition()` (x forward, y left), `getFieldPosition()` (`null` without `usePose`), `isRobot()`, `isGamePiece()`, `getColor()` (`RED`, `BLUE` or `UNKNOWN`) and `getClassId()`.

## Commands and triggers

For **Commands v2**, import `org.wpilib.command2.Command` and use a drivetrain implementing `org.wpilib.command2.Subsystem`. WPILib 2027 renamed `ChassisSpeeds` to `org.wpilib.math.kinematics.ChassisVelocities`; callback velocities remain meters/second and radians/second.

```java
frontCamera.robotNearby(1.5).onTrue(new PrintCommand("Robot close!"));
intakeCamera.gamePieceSeen().whileTrue(leds.showGreen());

Command waitForPiece = intakeCamera.waitUntilSeesGamePiece();
Command waitForClearPath = frontCamera.waitUntilNoRobotWithin(2.0);

Command getPiece = new DriveToGamePieceCommand(
        intakeCamera,
        (speeds) -> drivetrain.driveRobotRelative(speeds),   // accepts robot-relative ChassisVelocities
        2.0,                              // top speed, meters per second
        true,                             // true if the intake is on the back
        0.5,                              // stop when the piece is this close to the robot's center
        drivetrain)                       // your drivetrain subsystem
    .deadlineFor(yourIntakeCommand);      // runs your intake until it gets there
```

`DriveToGamePieceCommand` drives forward and turns, so it works on any drivetrain. It sticks with the closest piece and stops when it gets there. If the piece goes under the bumper (out of view) while close and straight ahead, it creeps the rest of the way. If something could block the robot, add `.withTimeout(3)`.

For **Commands v3**, the drivetrain implements `org.wpilib.command3.Mechanism`; use the v3 artifact and coroutine factory:

```java
import static org.wpilib.units.Units.Seconds;
import org.wpilib.command3.Command;
import org.wpilib.command3.Scheduler;

Command getPiece = DriveToGamePieceCommand.create(
    intakeCamera, drivetrain::driveRobotRelative, 2.0, true, 0.5, drivetrain)
    .withTimeout(Seconds.of(3));
intakeCamera.gamePieceSeen().onTrue(getPiece);
```

Run `Scheduler.getDefault().run()` once per robot loop to evaluate triggers and advance commands. The v3 command yields between driving iterations and stops the drivetrain through its exit callback on completion, cancellation, or interruption. Do not use v2 composition methods such as `deadlineFor` on a v3 command.

## A detection model for a new game

Each season has new game pieces, so you need a new model after kickoff. Nothing in this library changes. Only the class numbers and heights in your robot code do.

1. **Take pictures** with the camera that will be on the robot, mounted where it will be. Get robots and game pieces at many distances, angles and lighting. A few hundred is a good start.
2. **Label them.** Draw boxes and give each kind of thing a name, for example `piece`, `red-robot`, `blue-robot`. Roboflow is a common free tool for this.
3. **Train and convert** the model for your camera:
   - **Limelight**: train a model for the Neural Detector pipeline and upload it, with its labels file, on the Limelight's web page. See the [Limelight docs](https://docs.limelightvision.io).
   - **PhotonVision**: PhotonVision runs models on an Orange Pi 5 or Rubik Pi 3. It doesn't train models, but it has a notebook that converts them. Upload the model on the **Object Detection** tab of its settings page. See [About Object Detection](https://docs.photonvision.org/en/latest/docs/objectDetection/about-object-detection.html).
4. **Find the class numbers.** The camera's web page shows the class number of each box. They follow the order of the names in your labels.
5. **Update your robot code** in one place: the `...Classes(...)` numbers, `gamePieceHeight(...)` (the middle of the new game piece, in meters), and `robotHeight(...)` if needed.
6. **Check the camera height.** The camera's lens must be at least about 0.15 m above or below the middle of what it looks for, or it can't tell how far away it is. Run `tools/camera_check.py` with a game piece at a measured distance.
7. **Test it**: put the dashboard entry on screen and check the status says `OK` and the distances are right.

## Updating the prerelease dependencies

The stable dependency updater intentionally does nothing on this GradleRIO migration branch. Update the GradleRIO version, command dependency version, and official JSON files in `vendordeps/` together, following the compatibility table. Run both builds before accepting an update. Do not substitute a 2026 or early-2027 PhotonLib release for the pinned compatible development build.

## Simulation

`Camera.simulated(() -> robotPositions, () -> gamePiecePositions)` makes a pretend camera that sees robots and game pieces where you say they are on the field. Give it `usePose(...)`.

## Dashboard and problems

```java
org.wpilib.telemetry.Telemetry.log("Front camera", frontCamera);
```

Call this periodically, rather than once during construction: WPILib 2027 replaced `Sendable`/SmartDashboard with telemetry. This shows the status and how many robots and game pieces it sees. If the status isn't `OK`, it says why:

| Status | What to do |
| --- | --- |
| `Sees nothing` | Working, but nothing is in view. If the camera's own page shows a box anyway, use version 2.0.1 or newer |
| `No data from limelight-front ...` | Check the name, and that the camera is on. For PhotonVision, also that PhotonLib's version matches |
| `No new pictures from limelight-front` | The Limelight stopped sending pictures. Check it is running a neural detector pipeline |
| `No classes set: ...` | Add `robotClasses(...)` or `gamePieceClasses(...)` |
| `Not mounted: call mountedAt(...)` | Add `mountedAt(...)` |
| `Ignored class 3` | The model sees class 3 but you didn't list it |
| `Can't place what it sees: ...` | Check the height and tilt in `mountedAt(...)` |
| `Farther than maxDistance` | It only sees things farther than `maxDistance(...)` |

## Making a release (maintainers)

Add a version section such as `## 3.0.0-alpha.1` to `CHANGELOG.md`, then push the matching tag. The release workflow tests and publishes both command variants and their `*-2027.json` descriptors. It preserves the existing 2026 `RobotDetection.json` endpoint. No 2027 release is implied by creating or building this branch.

## Use it with PathPlanner

[Mercurial](https://github.com/Aarya470/Mercurial-Reactive-Pathing) can use these cameras to wait, divert or pick up game pieces in the middle of an auto.

## License

MIT. See `LICENSE`.
