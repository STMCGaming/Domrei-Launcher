package org.lwjgl.sdl;

import java.nio.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.lwjgl.PointerBuffer;
import org.lwjgl.domrei.DomreiNativeBridge;
import org.lwjgl.system.MemoryUtil;

public class SDLEvents {
    public static final int SDL_EVENT_FIRST = 0;
    public static final int SDL_EVENT_QUIT = 256;
    public static final int SDL_EVENT_TERMINATING = 257;
    public static final int SDL_EVENT_LOW_MEMORY = 258;
    public static final int SDL_EVENT_WILL_ENTER_BACKGROUND = 259;
    public static final int SDL_EVENT_DID_ENTER_BACKGROUND = 260;
    public static final int SDL_EVENT_WILL_ENTER_FOREGROUND = 261;
    public static final int SDL_EVENT_DID_ENTER_FOREGROUND = 262;
    public static final int SDL_EVENT_LOCALE_CHANGED = 263;
    public static final int SDL_EVENT_SYSTEM_THEME_CHANGED = 264;
    public static final int SDL_EVENT_DISPLAY_ORIENTATION = 337;
    public static final int SDL_EVENT_DISPLAY_ADDED = 338;
    public static final int SDL_EVENT_DISPLAY_REMOVED = 339;
    public static final int SDL_EVENT_DISPLAY_MOVED = 340;
    public static final int SDL_EVENT_DISPLAY_DESKTOP_MODE_CHANGED = 341;
    public static final int SDL_EVENT_DISPLAY_CURRENT_MODE_CHANGED = 342;
    public static final int SDL_EVENT_DISPLAY_CONTENT_SCALE_CHANGED = 343;
    public static final int SDL_EVENT_DISPLAY_USABLE_BOUNDS_CHANGED = 344;
    public static final int SDL_EVENT_DISPLAY_FIRST = 337;
    public static final int SDL_EVENT_DISPLAY_LAST = 344;
    public static final int SDL_EVENT_WINDOW_SHOWN = 514;
    public static final int SDL_EVENT_WINDOW_HIDDEN = 515;
    public static final int SDL_EVENT_WINDOW_EXPOSED = 516;
    public static final int SDL_EVENT_WINDOW_MOVED = 517;
    public static final int SDL_EVENT_WINDOW_RESIZED = 518;
    public static final int SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED = 519;
    public static final int SDL_EVENT_WINDOW_METAL_VIEW_RESIZED = 520;
    public static final int SDL_EVENT_WINDOW_MINIMIZED = 521;
    public static final int SDL_EVENT_WINDOW_MAXIMIZED = 522;
    public static final int SDL_EVENT_WINDOW_RESTORED = 523;
    public static final int SDL_EVENT_WINDOW_MOUSE_ENTER = 524;
    public static final int SDL_EVENT_WINDOW_MOUSE_LEAVE = 525;
    public static final int SDL_EVENT_WINDOW_FOCUS_GAINED = 526;
    public static final int SDL_EVENT_WINDOW_FOCUS_LOST = 527;
    public static final int SDL_EVENT_WINDOW_CLOSE_REQUESTED = 528;
    public static final int SDL_EVENT_WINDOW_HIT_TEST = 529;
    public static final int SDL_EVENT_WINDOW_ICCPROF_CHANGED = 530;
    public static final int SDL_EVENT_WINDOW_DISPLAY_CHANGED = 531;
    public static final int SDL_EVENT_WINDOW_DISPLAY_SCALE_CHANGED = 532;
    public static final int SDL_EVENT_WINDOW_SAFE_AREA_CHANGED = 533;
    public static final int SDL_EVENT_WINDOW_OCCLUDED = 534;
    public static final int SDL_EVENT_WINDOW_ENTER_FULLSCREEN = 535;
    public static final int SDL_EVENT_WINDOW_LEAVE_FULLSCREEN = 536;
    public static final int SDL_EVENT_WINDOW_DESTROYED = 537;
    public static final int SDL_EVENT_WINDOW_HDR_STATE_CHANGED = 538;
    public static final int SDL_EVENT_WINDOW_FIRST = 514;
    public static final int SDL_EVENT_WINDOW_LAST = 538;
    public static final int SDL_EVENT_KEY_DOWN = 768;
    public static final int SDL_EVENT_KEY_UP = 769;
    public static final int SDL_EVENT_TEXT_EDITING = 770;
    public static final int SDL_EVENT_TEXT_INPUT = 771;
    public static final int SDL_EVENT_KEYMAP_CHANGED = 772;
    public static final int SDL_EVENT_KEYBOARD_ADDED = 773;
    public static final int SDL_EVENT_KEYBOARD_REMOVED = 774;
    public static final int SDL_EVENT_TEXT_EDITING_CANDIDATES = 775;
    public static final int SDL_EVENT_SCREEN_KEYBOARD_SHOWN = 776;
    public static final int SDL_EVENT_SCREEN_KEYBOARD_HIDDEN = 777;
    public static final int SDL_EVENT_MOUSE_MOTION = 1024;
    public static final int SDL_EVENT_MOUSE_BUTTON_DOWN = 1025;
    public static final int SDL_EVENT_MOUSE_BUTTON_UP = 1026;
    public static final int SDL_EVENT_MOUSE_WHEEL = 1027;
    public static final int SDL_EVENT_MOUSE_ADDED = 1028;
    public static final int SDL_EVENT_MOUSE_REMOVED = 1029;
    public static final int SDL_EVENT_JOYSTICK_AXIS_MOTION = 1536;
    public static final int SDL_EVENT_JOYSTICK_BALL_MOTION = 1537;
    public static final int SDL_EVENT_JOYSTICK_HAT_MOTION = 1538;
    public static final int SDL_EVENT_JOYSTICK_BUTTON_DOWN = 1539;
    public static final int SDL_EVENT_JOYSTICK_BUTTON_UP = 1540;
    public static final int SDL_EVENT_JOYSTICK_ADDED = 1541;
    public static final int SDL_EVENT_JOYSTICK_REMOVED = 1542;
    public static final int SDL_EVENT_JOYSTICK_BATTERY_UPDATED = 1543;
    public static final int SDL_EVENT_JOYSTICK_UPDATE_COMPLETE = 1544;
    public static final int SDL_EVENT_GAMEPAD_AXIS_MOTION = 1616;
    public static final int SDL_EVENT_GAMEPAD_BUTTON_DOWN = 1617;
    public static final int SDL_EVENT_GAMEPAD_BUTTON_UP = 1618;
    public static final int SDL_EVENT_GAMEPAD_ADDED = 1619;
    public static final int SDL_EVENT_GAMEPAD_REMOVED = 1620;
    public static final int SDL_EVENT_GAMEPAD_REMAPPED = 1621;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_DOWN = 1622;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_MOTION = 1623;
    public static final int SDL_EVENT_GAMEPAD_TOUCHPAD_UP = 1624;
    public static final int SDL_EVENT_GAMEPAD_SENSOR_UPDATE = 1625;
    public static final int SDL_EVENT_GAMEPAD_UPDATE_COMPLETE = 1626;
    public static final int SDL_EVENT_GAMEPAD_STEAM_HANDLE_UPDATED = 1627;
    public static final int SDL_EVENT_FINGER_DOWN = 1792;
    public static final int SDL_EVENT_FINGER_UP = 1793;
    public static final int SDL_EVENT_FINGER_MOTION = 1794;
    public static final int SDL_EVENT_FINGER_CANCELED = 1795;
    public static final int SDL_EVENT_PINCH_BEGIN = 1808;
    public static final int SDL_EVENT_PINCH_UPDATE = 1809;
    public static final int SDL_EVENT_PINCH_END = 1810;
    public static final int SDL_EVENT_CLIPBOARD_UPDATE = 2304;
    public static final int SDL_EVENT_DROP_FILE = 4096;
    public static final int SDL_EVENT_DROP_TEXT = 4097;
    public static final int SDL_EVENT_DROP_BEGIN = 4098;
    public static final int SDL_EVENT_DROP_COMPLETE = 4099;
    public static final int SDL_EVENT_DROP_POSITION = 4100;
    public static final int SDL_EVENT_AUDIO_DEVICE_ADDED = 4352;
    public static final int SDL_EVENT_AUDIO_DEVICE_REMOVED = 4353;
    public static final int SDL_EVENT_AUDIO_DEVICE_FORMAT_CHANGED = 4354;
    public static final int SDL_EVENT_SENSOR_UPDATE = 4608;
    public static final int SDL_EVENT_PEN_PROXIMITY_IN = 4864;
    public static final int SDL_EVENT_PEN_PROXIMITY_OUT = 4865;
    public static final int SDL_EVENT_PEN_DOWN = 4866;
    public static final int SDL_EVENT_PEN_UP = 4867;
    public static final int SDL_EVENT_PEN_BUTTON_DOWN = 4868;
    public static final int SDL_EVENT_PEN_BUTTON_UP = 4869;
    public static final int SDL_EVENT_PEN_MOTION = 4870;
    public static final int SDL_EVENT_PEN_AXIS = 4871;
    public static final int SDL_EVENT_CAMERA_DEVICE_ADDED = 5120;
    public static final int SDL_EVENT_CAMERA_DEVICE_REMOVED = 5121;
    public static final int SDL_EVENT_CAMERA_DEVICE_APPROVED = 5122;
    public static final int SDL_EVENT_CAMERA_DEVICE_DENIED = 5123;
    public static final int SDL_EVENT_RENDER_TARGETS_RESET = 8192;
    public static final int SDL_EVENT_RENDER_DEVICE_RESET = 8193;
    public static final int SDL_EVENT_RENDER_DEVICE_LOST = 8194;
    public static final int SDL_EVENT_PRIVATE0 = 16384;
    public static final int SDL_EVENT_PRIVATE1 = 16385;
    public static final int SDL_EVENT_PRIVATE2 = 16386;
    public static final int SDL_EVENT_PRIVATE3 = 16387;
    public static final int SDL_EVENT_POLL_SENTINEL = 32512;
    public static final int SDL_EVENT_USER = 32768;
    public static final int SDL_EVENT_LAST = 65535;
    public static final int SDL_EVENT_ENUM_PADDING = 2147483647;
    public static final int SDL_ADDEVENT = 0;
    public static final int SDL_PEEKEVENT = 1;
    public static final int SDL_GETEVENT = 2;

    private static final int[] sPollInts = new int[4];
    private static final float[] sPollFloats = new float[2];
    private static float sLastMouseX = 0f;
    private static float sLastMouseY = 0f;
    private static boolean sHasMousePos = false;
    private static ByteBuffer sTextBuf = null;
    private static int sLastWindowW = 0;
    private static int sLastWindowH = 0;

    protected SDLEvents() { throw new UnsupportedOperationException(); }
    public static final class Functions { private Functions() {} }
    public static void SDL_PumpEvents() {
        
    }
    public static int nSDL_PeepEvents(long a0, int a1, int a2, int a3, int a4) {
        return (int) 0;
    }
    public static int SDL_PeepEvents(SDL_Event.Buffer a0, int a1, int a2, int a3) {
        return (int) 0;
    }
    public static boolean SDL_HasEvent(int a0) {
        return false;
    }
    public static boolean SDL_HasEvents(int a0, int a1) {
        return false;
    }
    public static void SDL_FlushEvent(int a0) {
        
    }
    public static void SDL_FlushEvents(int a0, int a1) {
        
    }
    public static boolean nSDL_PollEvent(long a0) {
        return false;
    }
    public static boolean SDL_PollEvent(SDL_Event a0) {
        
        if (a0 == null) return false;
        long mainWin = SDLVideo.getMainWindowHandle();
        int winId = (int) mainWin;
        long nowNs = SDLTimer.SDL_GetTicksNS();

        int curW = DomreiNativeBridge.getWindowWidth();
        int curH = DomreiNativeBridge.getWindowHeight();
        if (mainWin != 0L && (sLastWindowW != curW || sLastWindowH != curH)) {
            sLastWindowW = curW;
            sLastWindowH = curH;
            MemoryUtil.memSet(a0.address(), 0, SDL_Event.SIZEOF);
            a0.window().type(SDL_EVENT_WINDOW_PIXEL_SIZE_CHANGED).timestamp(nowNs).windowID(winId).data1(curW).data2(curH);
            return true;
        }

        while (DomreiNativeBridge.pollNextMmapEvent(sPollInts, sPollFloats)) {
            int type = sPollInts[0];
            int p1 = sPollInts[1];
            int p2 = sPollInts[2];
            int p3 = sPollInts[3];
            float f1 = sPollFloats[0];
            float f2 = sPollFloats[1];
            MemoryUtil.memSet(a0.address(), 0, SDL_Event.SIZEOF);

            if (type == 1) {
                float dx = sHasMousePos ? (f1 - sLastMouseX) : 0f;
                float dy = sHasMousePos ? (f2 - sLastMouseY) : 0f;
                sHasMousePos = true;
                sLastMouseX = f1;
                sLastMouseY = f2;
                SDLMouse.sMouseX = f1;
                SDLMouse.sMouseY = f2;
                a0.motion().type(SDL_EVENT_MOUSE_MOTION).timestamp(nowNs).windowID(winId).which(1)
                    .state(SDLMouse.sMouseButtonMask).x(f1).y(f2).xrel(dx).yrel(dy);
                return true;
            } else if (type == 2) {
                byte sdlBtn;
                if (p1 == 0) sdlBtn = (byte) SDLMouse.SDL_BUTTON_LEFT;
                else if (p1 == 1) sdlBtn = (byte) SDLMouse.SDL_BUTTON_RIGHT;
                else if (p1 == 2) sdlBtn = (byte) SDLMouse.SDL_BUTTON_MIDDLE;
                else sdlBtn = (byte) (p1 + 1);
                boolean down = (p2 != 0);
                int maskBit = 1 << Math.max(0, (sdlBtn & 0xFF) - 1);
                if (down) SDLMouse.sMouseButtonMask |= maskBit;
                else SDLMouse.sMouseButtonMask &= ~maskBit;
                sLastMouseX = f1;
                sLastMouseY = f2;
                sHasMousePos = true;
                SDLMouse.sMouseX = f1;
                SDLMouse.sMouseY = f2;
                a0.button().type(down ? SDL_EVENT_MOUSE_BUTTON_DOWN : SDL_EVENT_MOUSE_BUTTON_UP)
                    .timestamp(nowNs).windowID(winId).which(1)
                    .button(sdlBtn).down(down).clicks((byte) 1).x(f1).y(f2);
                return true;
            } else if (type == 3) {
                int[] mapped = SDLKeyboard.resolveFromGlfw(p1);
                int scancode = mapped[0];
                int keycode = mapped[1];
                boolean down = (p3 != 0);
                boolean repeat = (p3 == 2);
                SDLKeyboard.updateKeyState(scancode, down);
                a0.key().type(down ? SDL_EVENT_KEY_DOWN : SDL_EVENT_KEY_UP)
                    .timestamp(nowNs).windowID(winId).which(1)
                    .scancode(scancode).key(keycode).mod(SDLKeyboard.SDL_GetModState())
                    .down(down).repeat(repeat);
                return true;
            } else if (type == 4) {
                a0.wheel().type(SDL_EVENT_MOUSE_WHEEL).timestamp(nowNs).windowID(winId).which(1)
                    .x(f1).y(f2).mouse_x(SDLMouse.sMouseX).mouse_y(SDLMouse.sMouseY)
                    .integer_x(Math.round(f1)).integer_y(Math.round(f2));
                return true;
            } else if (type == 5) {
                String ch = new String(Character.toChars(p1));
                byte[] utf8 = ch.getBytes(StandardCharsets.UTF_8);
                if (sTextBuf == null) sTextBuf = MemoryUtil.memAlloc(32);
                sTextBuf.clear();
                int len = Math.min(utf8.length, sTextBuf.capacity() - 1);
                sTextBuf.put(utf8, 0, len);
                sTextBuf.put((byte) 0);
                sTextBuf.flip();
                a0.text().type(SDL_EVENT_TEXT_INPUT).timestamp(nowNs).windowID(winId).text(sTextBuf);
                return true;
            } else if (type == 6) {
                if (p1 > 0 && p2 > 0) {
                    sLastWindowW = p1;
                    sLastWindowH = p2;
                    a0.window().type(SDL_EVENT_WINDOW_RESIZED).timestamp(nowNs).windowID(winId).data1(p1).data2(p2);
                    return true;
                }
            }
        }
        return false;

    }
    public static boolean nSDL_WaitEvent(long a0) {
        return false;
    }
    public static boolean SDL_WaitEvent(SDL_Event a0) {
        return false;
    }
    public static boolean nSDL_WaitEventTimeout(long a0, int a1) {
        return false;
    }
    public static boolean SDL_WaitEventTimeout(SDL_Event a0, int a1) {
        return false;
    }
    public static boolean nSDL_PushEvent(long a0) {
        return false;
    }
    public static boolean SDL_PushEvent(SDL_Event a0) {
        return false;
    }
    public static void nSDL_SetEventFilter(long a0, long a1) {
        
    }
    public static void SDL_SetEventFilter(SDL_EventFilterI a0, long a1) {
        
    }
    public static boolean nSDL_GetEventFilter(long a0, long a1) {
        return false;
    }
    public static boolean SDL_GetEventFilter(org.lwjgl.PointerBuffer a0, org.lwjgl.PointerBuffer a1) {
        return false;
    }
    public static boolean nSDL_AddEventWatch(long a0, long a1) {
        return false;
    }
    public static boolean SDL_AddEventWatch(SDL_EventFilterI a0, long a1) {
        return false;
    }
    public static void nSDL_RemoveEventWatch(long a0, long a1) {
        
    }
    public static void SDL_RemoveEventWatch(SDL_EventFilterI a0, long a1) {
        
    }
    public static void nSDL_FilterEvents(long a0, long a1) {
        
    }
    public static void SDL_FilterEvents(SDL_EventFilterI a0, long a1) {
        
    }
    public static void SDL_SetEventEnabled(int a0, boolean a1) {
        
    }
    public static boolean SDL_EventEnabled(int a0) {
        return false;
    }
    public static int SDL_RegisterEvents(int a0) {
        return (int) 0;
    }
    public static long nSDL_GetWindowFromEvent(long a0) {
        return 0L;
    }
    public static long SDL_GetWindowFromEvent(SDL_Event a0) {
        if (a0 == null) return SDLVideo.getMainWindowHandle(); int wid = a0.window().windowID(); return SDLVideo.resolveWindowHandle(wid);
    }
    public static int nSDL_GetEventDescription(long a0, long a1, int a2) {
        return (int) 0;
    }
    public static int SDL_GetEventDescription(SDL_Event a0, java.nio.ByteBuffer a1) {
        return (int) 0;
    }
    public static String SDL_GetEventDescription(SDL_Event a0, int a1) {
        return null;
    }
    public static String SDL_GetEventDescription(SDL_Event a0) {
        return null;
    }
}
