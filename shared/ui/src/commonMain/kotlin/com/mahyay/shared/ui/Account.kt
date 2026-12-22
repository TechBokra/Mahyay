package com.mahyay.shared.ui

import com.mahyay.core.domain.account.AccountError
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * الحساب (اختياري): Google والبريد فقط. الحساب نفسه مستند users/{uid} الذي تستخدمه 1.3.1.
 * منصة بلا Firebase مضبوط (الويب الآن، أو بناء بلا أسرار) تعطي [available] = false فتختفي الشاشة.
 */
interface AccountService {
    val available: Boolean
    val googleAvailable: Boolean
    val user: StateFlow<AccountUser?>
    suspend fun signIn(email: String, password: String): AccountResult
    suspend fun signUp(name: String, email: String, password: String): AccountResult
    suspend fun resetPassword(email: String): AccountResult
    suspend fun signInWithGoogle(): AccountResult
    suspend fun signOut()

    /** قراءة مستند المستخدم من الخادم. null = لا مستخدم أو تعذّرت القراءة. */
    suspend fun loadProfile(): UserProfile?
}

object NoAccount : AccountService {
    override val available = false
    override val googleAvailable = false
    override val user: StateFlow<AccountUser?> = MutableStateFlow(null)
    private val unavailable = AccountResult.Failed(AccountError.UNAVAILABLE)
    override suspend fun signIn(email: String, password: String) = unavailable
    override suspend fun signUp(name: String, email: String, password: String) = unavailable
    override suspend fun resetPassword(email: String) = unavailable
    override suspend fun signInWithGoogle() = unavailable
    override suspend fun signOut() = Unit
    override suspend fun loadProfile(): UserProfile? = null
}
