package com.mahyay.app

import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.tracking.Goal
import com.mahyay.shared.ui.AccountService
import com.mahyay.shared.ui.CachedAccount
import com.mahyay.shared.ui.NoAccount
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource

class CachedAccountTest {
    private class Server : AccountService by NoAccount {
        override val user = MutableStateFlow<AccountUser?>(user("a"))
        var reads = 0
        var fail = false
        override suspend fun loadProfile(): UserProfile? { reads++; delay(20); return if (fail) null else UserProfile.from(JsonObject(emptyMap())) }
        override suspend fun loadGoals(): List<Goal>? { reads++; return emptyList() }
        override suspend fun hideGoal(goalId: String): AccountResult.Failed { delay(5); return NoAccount.hideGoal(goalId) }
        companion object { fun user(id: String) = AccountUser(uid = id, displayName = null, email = null) }
    }

    private val server = Server()
    private val clock = TestTimeSource()
    private val account = CachedAccount(server, clock)

    @Test fun `cards asking together share one read`() = runBlocking {
        List(6) { async { account.loadProfile() } }.awaitAll()
        assertEquals(1, server.reads)
    }

    @Test fun `any write or time or another user reads again`() = runBlocking {
        account.loadProfile(); account.hideGoal("x"); account.loadProfile()
        assertEquals(2, server.reads)
        clock += 1.minutes; account.loadProfile()
        assertEquals(3, server.reads)
        server.user.value = Server.user("b"); account.loadProfile()
        assertEquals(4, server.reads)
    }

    @Test fun `a read that began before a write is not kept`() = runBlocking {
        val old = async { account.loadProfile() }
        delay(5); account.hideGoal("x"); old.await(); account.loadProfile()
        assertEquals(2, server.reads)
    }

    @Test fun `failure is not remembered`() = runBlocking {
        server.fail = true; assertNull(account.loadProfile())
        server.fail = false; account.loadProfile()
        assertEquals(2, server.reads)
    }
}
