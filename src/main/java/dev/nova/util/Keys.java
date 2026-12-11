package dev.nova.util;

import org.lwjgl.glfw.GLFW;

public final class Keys {
    private Keys() {}

    public static boolean down(int key) {
        if (key < 0) return false;
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
    }

    public static boolean mouse(int button) {
        long w = GLFW.glfwGetCurrentContext();
        return w != 0 && GLFW.glfwGetMouseButton(w, button) == GLFW.GLFW_PRESS;
    }

    public static String name(int k) {
        if (k < 0) return "None";
        switch (k) {
            case 32: return "SPACE"; case 256: return "ESC"; case 257: return "ENTER"; case 258: return "TAB";
            case 259: return "BACKSPACE"; case 262: return "RIGHT"; case 263: return "LEFT"; case 264: return "DOWN";
            case 265: return "UP"; case 340: return "LSHIFT"; case 341: return "LCTRL"; case 342: return "LALT";
            case 344: return "RSHIFT"; case 345: return "RCTRL"; case 346: return "RALT";
            default:
        }
        if (k >= 290 && k <= 301) return "F" + (k - 289);
        String n = GLFW.glfwGetKeyName(k, 0);
        return n != null ? n.toUpperCase() : "KEY" + k;
    }
}
