package com.domrei.launcher

import androidx.annotation.StringRes

/** Minecraft Java edition username rules: 3-16 characters, letters, digits and underscore only. */
private val USERNAME_PATTERN = Regex("^[A-Za-z0-9_]{3,16}$")

/** Validation failure for a username, with the message resource to show. */
enum class UsernameError(@StringRes val messageRes: Int) {
    INVALID(R.string.dialog_username_invalid),
    TAKEN(R.string.dialog_username_taken),
}

/**
 * Validates [username] against Minecraft's naming rules and against existing accounts of the same
 * [accountTypeRes] (names must be unique per account type, case-insensitive, so an offline and
 * Microsoft account may share the same username). Pass [ignoreAccountId] when renaming.
 */
fun validateUsername(
    username: String,
    accounts: List<LauncherAccount>,
    ignoreAccountId: String? = null,
    @StringRes accountTypeRes: Int = R.string.account_type_offline,
): UsernameError? {
    if (!USERNAME_PATTERN.matches(username)) return UsernameError.INVALID
    val isTaken = accounts.any {
        it.id != ignoreAccountId &&
            it.typeRes == accountTypeRes &&
            it.username.equals(username, ignoreCase = true)
    }
    return if (isTaken) UsernameError.TAKEN else null
}

/**
 * Finds an existing Microsoft account matching [uuid] (or [username] among Microsoft accounts),
 * never colliding with offline accounts that share the same username.
 */
fun findExistingMicrosoftAccount(
    accounts: List<LauncherAccount>,
    uuid: String,
    username: String,
): LauncherAccount? =
    accounts.firstOrNull {
        it.typeRes == R.string.account_type_microsoft &&
            it.uuid?.equals(uuid, ignoreCase = true) == true
    } ?: accounts.firstOrNull {
        it.typeRes == R.string.account_type_microsoft &&
            it.username.equals(username, ignoreCase = true)
    }
