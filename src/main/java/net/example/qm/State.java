package net.example.qm;

public class State {
    public static double speed = 1.0;      // 1.0 = off
    public static double hitbox = 0.0;     // extra targeting margin in blocks, 0 = off
    public static double reach = 3.0;      // 3.0 = vanilla
    public static boolean autoCrit = false;
    public static boolean escape = false;
    public static double escapeRadius = 4.0;
    public static double escapeSpeed = 1.5;  // blocks per tick while fleeing
    public static double escapeLift = 0.3;   // upward push while fleeing
}
