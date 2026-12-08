package net.example.qm;

public class State {
    public static double speed = 1.0;      // 1.0 = off
    public static double hitbox = 0.0;     // extra targeting margin in blocks, 0 = off (only with sword/axe in hand)
    public static double reach = 3.0;      // 3.0 = vanilla
    public static boolean autoCrit = false;
    public static boolean escape = false;
    public static double escapeRadius = 4.0;
    public static double escapeSpeed = 1.5;
    public static double escapeLift = 0.3;
    public static boolean esp = false;
    public static double espRange = 64.0;
    public static boolean noWeb = false;   // spider: no cobweb slowdown
    public static boolean jesus = false;
    public static int jesusKey = -1;       // GLFW key code, -1 = unset
    public static boolean listening = false;
}
