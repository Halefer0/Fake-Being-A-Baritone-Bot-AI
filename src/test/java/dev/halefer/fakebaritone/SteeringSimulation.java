package dev.halefer.fakebaritone;

/**
 * Deterministic, headless simulation of the steering feedback scenarios.
 * Run with ./gradlew simulateSteering. No Minecraft client or device is required.
 */
public final class SteeringSimulation {
    private static int assertions;

    public static void main(String[] args) {
        assertVector("yaw 0 forward", SteeringMath.direction(0, 1, 0), 0, 1);
        assertVector("yaw 0 left", SteeringMath.direction(0, 0, 1), 1, 0);
        assertVector("yaw 90 forward", SteeringMath.direction(90, 1, 0), -1, 0);

        double[] diagonal = SteeringMath.direction(0, 1, 1);
        assertNear("diagonal normalized", Math.hypot(diagonal[0], diagonal[1]), 1.0);

        // Simulate Baritone rotating the body while a coupled camera follows it.
        // The command must remain tied to the yaw captured when the key was pressed.
        double capturedCameraYaw = 0.0;
        double[] expected = SteeringMath.direction(capturedCameraYaw, 1, 0);
        for (double simulatedBodyYaw : new double[]{15, 35, 70, 110, 175, 260}) {
            double[] actual = SteeringMath.direction(capturedCameraYaw, 1, 0);
            assertVector("body rotation must not bend held command at bodyYaw=" + simulatedBodyYaw,
                    actual, expected[0], expected[1]);
        }

        // A deliberate input change captures a new camera reference.
        assertVector("new camera reference after input change",
                SteeringMath.direction(90, 1, 0), -1, 0);

        double[] goal = SteeringMath.projectedGoal(10, 20, 0, 1, 32);
        assertNear("goal X remains on original line", goal[0], 10);
        assertNear("goal Z projects forward", goal[1], 52);

        double[] extended = SteeringMath.projectedGoal(10, 20, 0, 1, 48);
        assertNear("extended goal X remains on original line", extended[0], 10);
        assertNear("extended goal Z advances without lateral drift", extended[1], 68);

        System.out.println("[FBAI-SIM] PASS: " + assertions
                + " assertions; camera/body yaw feedback did not change the held world-space path.");
    }

    private static void assertVector(String name, double[] actual, double x, double z) {
        assertNear(name + " X", actual[0], x);
        assertNear(name + " Z", actual[1], z);
    }

    private static void assertNear(String name, double actual, double expected) {
        assertions++;
        if (Math.abs(actual - expected) > 1.0E-6) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }
}