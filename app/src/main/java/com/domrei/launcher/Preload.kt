package com.domrei.launcher

import com.domrei.launcher.minecraft.OfficialMinecraftApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Warms version-list network caches in the background after the launcher opens. */
object LauncherPreloader {

    /**
     * Warms the in-memory Mojang/Fabric caches so opening "Add Instance" is instant instead of
     * showing a network spinner. Failures (offline, timeouts) are ignored on purpose.
     */
    suspend fun preloadNetwork() = withContext(Dispatchers.IO) {
        runCatching { OfficialMinecraftApi.fetchVersionManifest() }
        runCatching { OfficialMinecraftApi.fetchFabricGameVersions() }
        Unit
    }
}
