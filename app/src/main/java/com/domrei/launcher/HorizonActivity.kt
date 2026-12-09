package com.domrei.launcher

import android.app.NativeActivity
import android.os.Bundle
import android.system.Os

/**
 * Horizon's native client, started by [HorizonLauncher].
 *
 * `android.app.NativeActivity` spawns the JVM glue thread that calls the client's `android_main`.
 * Rust sizes that thread from `RUST_MIN_STACK` when it is first spawned, so set it before
 * `super.onCreate` loads the native library: the guest needs a 128 MiB stack, and on the default
 * 2 MiB one ART's JNI stack check sees the client's own stack mapping as an overflow and throws
 * `StackOverflowError` (audio, keyboard, clipboard).
 */
class HorizonActivity : NativeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching {
            Os.setenv("RUST_MIN_STACK", (160L * 1024 * 1024).toString(), true)
        }
        super.onCreate(savedInstanceState)
    }
}
