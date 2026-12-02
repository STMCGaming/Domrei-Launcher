package org.lwjgl.glfw;

import java.util.HashMap;
import java.util.Map;

/**
 * Mutable GLFW window metadata tracked by Domrei's pure-Java {@link GLFW} bridge.
 */
public class GLFWWindowProperties {
    public int width;
    public int height;
    public int lastDispatchedWidth;
    public int lastDispatchedHeight;
    public int x;
    public int y;
    public CharSequence title;
    public boolean shouldClose;
    public boolean isInitialSizeCalled;
    public boolean isCursorEntered;
    public Map<Integer, Integer> inputModes;
    public Map<Integer, Integer> windowAttribs;

    public GLFWWindowProperties() {
        this.width = GLFW.mGLFWWindowWidth;
        this.height = GLFW.mGLFWWindowHeight;
        this.lastDispatchedWidth = -1;
        this.lastDispatchedHeight = -1;
        this.inputModes = new HashMap<Integer, Integer>();
        this.windowAttribs = new HashMap<Integer, Integer>();
    }
}
