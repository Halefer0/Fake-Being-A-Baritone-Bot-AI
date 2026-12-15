package dev.halefer.fakebaritone;

/** Pure steering calculations shared by runtime code and the offline simulation. */
public final class SteeringMath {
    private SteeringMath() {}

    /** Converts Minecraft yaw and forward/left input into a normalized world-space X/Z vector. */
    public static double[] direction(double yawDegrees, double forwardInput, double strafeInput) {
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double x = (-sin * forwardInput) + (cos * strafeInput);
        double z = ( cos * forwardInput) + (sin * strafeInput);
        double length = Math.hypot(x, z);
        if (length < 1.0E-9) return new double[]{0.0, 0.0};
        return new double[]{x / length, z / length};
    }

    /** Projects a fixed direction from its original anchor, never from body yaw. */
    public static double[] projectedGoal(double anchorX, double anchorZ,
                                         double directionX, double directionZ,
                                         double distance) {
        return new double[]{
                anchorX + directionX * distance,
                anchorZ + directionZ * distance
        };
    }
}