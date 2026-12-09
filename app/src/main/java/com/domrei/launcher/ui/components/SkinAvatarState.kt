package com.domrei.launcher.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.domrei.skinview.DefaultSkin
import kotlinx.coroutines.Dispatchers
import com.domrei.launcher.*
import com.domrei.launcher.launch.*
import com.domrei.launcher.ui.components.*
import com.domrei.launcher.ui.dialogs.*
import com.domrei.launcher.ui.panels.*

@Composable
internal fun rememberAccountSkinState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): Bitmap? {
    val context = LocalContext.current
    var skin by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedSkin(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        val loaded = AccountSkinManager.loadSkinAsync(context, account)
        if (skin !== loaded) skin = loaded
    }
    return skin
}

@Composable
internal fun rememberAccountCapeState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): Bitmap? {
    val context = LocalContext.current
    var cape by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedCape(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        if (AccountSkinManager.isMicrosoftAccount(account)) {
            val loaded = AccountSkinManager.loadCapeAsync(context, account)
            if (cape !== loaded) cape = loaded
        } else if (cape != null) {
            cape = null
        }
    }
    return cape
}

@Composable
internal fun rememberAccountSkinHeadState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): ImageBitmap? {
    val context = LocalContext.current
    var head by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedSkinHead(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        val loaded = AccountSkinManager.loadSkinHeadAsync(context, account)
        if (head !== loaded) head = loaded
    }
    return head
}

/**
 * Default no-account skin: desaturated classic default skin, served from cache when preloaded
 * and otherwise loaded on `Dispatchers.IO`.
 */
@Composable
internal fun rememberNoAccountSkin(): Bitmap {
    val context = LocalContext.current
    var skin by remember(context) {
        mutableStateOf(AccountSkinManager.getCachedNoAccountSkin() ?: DefaultSkin.createPlaceholder())
    }
    LaunchedEffect(context) {
        if (AccountSkinManager.getCachedNoAccountSkin() == null) {
            skin = AccountSkinManager.loadNoAccountSkinAsync(context)
        }
    }
    return skin
}

@Composable
internal fun rememberWardrobeCapePreviewState(capeUrl: String): ImageBitmap? {
    var preview by remember(capeUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(capeUrl) {
        preview = AccountSkinManager.loadCapeOptionAsync(capeUrl)?.second
    }
    return preview
}

@Composable
internal fun rememberLabySkinBitmapState(item: LabySkinHistoryItem): Bitmap? {
    var bitmap by remember(item.id) {
        mutableStateOf(LabySkinApi.getCachedSkinBitmap(item.id))
    }
    LaunchedEffect(item.id) {
        if (bitmap == null) {
            bitmap = LabySkinApi.loadSkinBitmapAsync(item)
        }
    }
    return bitmap
}
