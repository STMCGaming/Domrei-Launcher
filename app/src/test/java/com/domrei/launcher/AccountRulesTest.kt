package com.domrei.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountRulesTest {
    private val microsoftDomrei = LauncherAccount(
        id = "ms_uuid1",
        username = "Domrei",
        typeRes = R.string.account_type_microsoft,
        uuid = "uuid-domrei-1",
    )
    private val offlineSteve = LauncherAccount(
        id = "acc_1",
        username = "Steve",
        typeRes = R.string.account_type_offline,
    )

    @Test
    fun offlineUsernameCanMatchExistingMicrosoftUsername() {
        val accounts = listOf(microsoftDomrei)
        assertNull(
            validateUsername(
                username = "Domrei",
                accounts = accounts,
                accountTypeRes = R.string.account_type_offline,
            ),
        )
        assertNull(
            validateUsername(
                username = "domrei",
                accounts = accounts,
                accountTypeRes = R.string.account_type_offline,
            ),
        )
    }

    @Test
    fun duplicateUsernameWithinSameTypeIsRejected() {
        val accounts = listOf(microsoftDomrei, offlineSteve)
        assertEquals(
            UsernameError.TAKEN,
            validateUsername(
                username = "steve",
                accounts = accounts,
                accountTypeRes = R.string.account_type_offline,
            ),
        )
        assertEquals(
            UsernameError.TAKEN,
            validateUsername(
                username = "domrei",
                accounts = accounts,
                accountTypeRes = R.string.account_type_microsoft,
            ),
        )
    }

    @Test
    fun renamingOfflineAccountCanMatchMicrosoftUsernameAndIgnoresSelf() {
        val accounts = listOf(microsoftDomrei, offlineSteve)
        assertNull(
            validateUsername(
                username = "Domrei",
                accounts = accounts,
                ignoreAccountId = offlineSteve.id,
                accountTypeRes = offlineSteve.typeRes,
            ),
        )
        assertNull(
            validateUsername(
                username = "Steve",
                accounts = accounts,
                ignoreAccountId = offlineSteve.id,
                accountTypeRes = offlineSteve.typeRes,
            ),
        )
    }

    @Test
    fun microsoftLoginDoesNotOverwriteOfflineAccountWithSameUsername() {
        val offlineDomrei = LauncherAccount(
            id = "acc_offline_domrei",
            username = "Domrei",
            typeRes = R.string.account_type_offline,
        )
        assertNull(
            findExistingMicrosoftAccount(
                accounts = listOf(offlineDomrei),
                uuid = "uuid-domrei-1",
                username = "Domrei",
            ),
        )
        assertEquals(
            microsoftDomrei,
            findExistingMicrosoftAccount(
                accounts = listOf(offlineDomrei, microsoftDomrei),
                uuid = "UUID-DOMREI-1",
                username = "Domrei",
            ),
        )
    }
}
