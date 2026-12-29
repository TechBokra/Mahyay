package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.AccountError
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.account.AccountUser
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.acct_device_body
import com.mahyay.shared.ui.res.acct_device_title
import com.mahyay.shared.ui.res.acct_forgot_current
import com.mahyay.shared.ui.res.acct_password_changed
import com.mahyay.shared.ui.res.acct_password_short
import com.mahyay.shared.ui.res.acct_password_mismatch
import com.mahyay.shared.ui.res.acct_confirm_password
import com.mahyay.shared.ui.res.acct_new_password
import com.mahyay.shared.ui.res.acct_current_password
import com.mahyay.shared.ui.res.acct_change_password
import com.mahyay.shared.ui.res.acct_saved
import com.mahyay.shared.ui.res.acct_save
import com.mahyay.shared.ui.res.acct_change_name
import com.mahyay.shared.ui.res.acct_google_password_note
import com.mahyay.shared.ui.res.acct_method_google
import com.mahyay.shared.ui.res.acct_method_email
import com.mahyay.shared.ui.res.acct_email_label
import com.mahyay.shared.ui.res.acct_settings_title
import com.mahyay.shared.ui.res.account_delete_sent
import com.mahyay.shared.ui.res.account_delete_failed
import com.mahyay.shared.ui.res.account_delete_confirm_text
import com.mahyay.shared.ui.res.account_delete_confirm
import com.mahyay.shared.ui.res.account_delete_cancel
import com.mahyay.shared.ui.res.account_delete
import com.mahyay.shared.ui.res.account_days_logged
import com.mahyay.shared.ui.res.account_email
import com.mahyay.shared.ui.res.account_err_credentials
import com.mahyay.shared.ui.res.account_err_email_in_use
import com.mahyay.shared.ui.res.account_err_invalid_email
import com.mahyay.shared.ui.res.account_err_network
import com.mahyay.shared.ui.res.account_err_other
import com.mahyay.shared.ui.res.account_err_weak
import com.mahyay.shared.ui.res.account_forgot
import com.mahyay.shared.ui.res.account_google
import com.mahyay.shared.ui.res.account_intro
import com.mahyay.shared.ui.res.account_name
import com.mahyay.shared.ui.res.account_or_email
import com.mahyay.shared.ui.res.account_pages
import com.mahyay.shared.ui.res.account_password
import com.mahyay.shared.ui.res.account_points
import com.mahyay.shared.ui.res.account_profile_failed
import com.mahyay.shared.ui.res.account_reset_sent
import com.mahyay.shared.ui.res.account_retry
import com.mahyay.shared.ui.res.account_sign_in
import com.mahyay.shared.ui.res.account_sign_out
import com.mahyay.shared.ui.res.account_sign_up
import com.mahyay.shared.ui.res.account_signed_in_as
import com.mahyay.shared.ui.res.account_streak
import com.mahyay.shared.ui.res.account_title
import com.mahyay.shared.ui.res.account_to_sign_in
import com.mahyay.shared.ui.res.account_to_sign_up
import com.mahyay.shared.ui.res.account_unavailable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

private fun AccountError.message(): StringResource = when (this) {
    AccountError.INVALID_CREDENTIALS -> Res.string.account_err_credentials
    AccountError.EMAIL_IN_USE -> Res.string.account_err_email_in_use
    AccountError.WEAK_PASSWORD -> Res.string.account_err_weak
    AccountError.INVALID_EMAIL -> Res.string.account_err_invalid_email
    AccountError.NETWORK -> Res.string.account_err_network
    AccountError.UNAVAILABLE -> Res.string.account_unavailable
    AccountError.CANCELLED, AccountError.OTHER -> Res.string.account_err_other
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val account = platform.account
    val user by account.user.collectAsState()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.account_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    !account.available -> Text(stringResource(Res.string.account_unavailable))
                    user == null -> SignInForm(account)
                    else -> {
                        ProfileView(account, user!!.displayName ?: user!!.email.orEmpty())
                        AccountSettings(account, user!!)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SignInForm(account: AccountService, intro: Boolean = true) {
    val scope = rememberCoroutineScope()
    var signUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AccountError?>(null) }
    var resetSent by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    fun run(block: suspend () -> AccountResult) {
        focus.clearFocus() // تنزل لوحة المفاتيح فتظهر النتيجة وما تحتها
        busy = true; error = null; resetSent = false
        scope.launch {
            val r = block()
            busy = false
            if (r is AccountResult.Failed && r.error != AccountError.CANCELLED) error = r.error
        }
    }

    if (intro) Text(stringResource(Res.string.account_intro), style = MaterialTheme.typography.bodyMedium)
    if (account.googleAvailable) {
        Button(onClick = { run { account.signInWithGoogle() } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.account_google))
        }
        Text(stringResource(Res.string.account_or_email), style = MaterialTheme.typography.labelLarge)
    }
    if (signUp) {
        OutlinedTextField(name, { name = it }, label = { Text(stringResource(Res.string.account_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    }
    OutlinedTextField(
        email, { email = it.trim() }, label = { Text(stringResource(Res.string.account_email)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        password, { password = it }, label = { Text(stringResource(Res.string.account_password)) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
    )
    error?.let { Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error) }
    if (resetSent) Text(stringResource(Res.string.account_reset_sent), color = MaterialTheme.colorScheme.primary)
    if (busy) CircularProgressIndicator()
    val ready = email.isNotBlank() && password.isNotEmpty() && (!signUp || name.isNotBlank())
    Button(
        onClick = { run { if (signUp) account.signUp(name.trim(), email, password) else account.signIn(email, password) } },
        enabled = ready && !busy, modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(if (signUp) Res.string.account_sign_up else Res.string.account_sign_in)) }
    TextButton(onClick = { signUp = !signUp; error = null }) {
        Text(stringResource(if (signUp) Res.string.account_to_sign_in else Res.string.account_to_sign_up))
    }
    if (!signUp) {
        TextButton(enabled = email.isNotBlank() && !busy, onClick = {
            busy = true; error = null
            scope.launch {
                val r = account.resetPassword(email)
                busy = false
                if (r is AccountResult.Failed) error = r.error else resetSent = true
            }
        }) { Text(stringResource(Res.string.account_forgot)) }
    }
}

@Composable
private fun ProfileView(account: AccountService, name: String) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        profile = account.loadProfile()
        failed = profile == null
    }
    Text(stringResource(Res.string.account_signed_in_as, profile?.displayName ?: name), style = MaterialTheme.typography.titleMedium)
    val p = profile
    when {
        p != null -> Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.account_points, p.points), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.account_streak, p.streak, p.maxStreak))
                Text(stringResource(Res.string.account_pages, p.quranPagesRead))
                Text(stringResource(Res.string.account_days_logged, p.dailyPrayers.size, p.dailyQuran.size, p.dailyAzkar.size), style = MaterialTheme.typography.bodySmall)
            }
        }
        failed -> {
            Text(stringResource(Res.string.account_profile_failed))
            OutlinedButton(onClick = { attempt++ }) { Text(stringResource(Res.string.account_retry)) }
        }
        else -> CircularProgressIndicator()
    }
}

/** إعدادات الحساب: البريد وطريقة الدخول، والاسم، وكلمة المرور، والخروج من هذا الجهاز، وطلب الحذف. */
@Composable
private fun AccountSettings(account: AccountService, user: AccountUser) {
    val scope = rememberCoroutineScope()
    Text(stringResource(Res.string.acct_settings_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            user.email?.let { Text(stringResource(Res.string.acct_email_label, it), style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(if (user.passwordSignIn) Res.string.acct_method_email else Res.string.acct_method_google),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            NameEditor(account, user.displayName.orEmpty())
            HorizontalDivider()
            if (user.passwordSignIn) PasswordEditor(account, user.email)
            else Text(stringResource(Res.string.acct_google_password_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.acct_device_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(Res.string.acct_device_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { scope.launch { account.signOut() } }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.account_sign_out))
            }
            DeletionRequest(account)
        }
    }
}

@Composable
private fun NameEditor(account: AccountService, current: String) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var name by remember(current) { mutableStateOf(current) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AccountResult?>(null) }
    if (!editing) {
        TextButton(onClick = { editing = true; result = null }) { Text(stringResource(Res.string.acct_change_name)) }
        if (result is AccountResult.Ok) Text(stringResource(Res.string.acct_saved), color = MaterialTheme.colorScheme.primary)
        return
    }
    OutlinedTextField(name, { name = it }, label = { Text(stringResource(Res.string.account_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
    (result as? AccountResult.Failed)?.let { Text(stringResource(it.error.message()), color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = name.isNotBlank() && !busy, onClick = {
            busy = true
            scope.launch {
                result = account.updateDisplayName(name.trim())
                busy = false
                if (result is AccountResult.Ok) editing = false
            }
        }) { Text(stringResource(Res.string.acct_save)) }
        TextButton(onClick = { editing = false; name = current; result = null }) { Text(stringResource(Res.string.account_delete_cancel)) }
    }
}

@Composable
private fun PasswordEditor(account: AccountService, email: String?) {
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AccountResult?>(null) }
    var resetSent by remember { mutableStateOf(false) }
    if (!editing) {
        TextButton(onClick = { editing = true; result = null }) { Text(stringResource(Res.string.acct_change_password)) }
        if (result is AccountResult.Ok) Text(stringResource(Res.string.acct_password_changed), color = MaterialTheme.colorScheme.primary)
        return
    }
    @Composable
    fun field(value: String, label: String, onChange: (String) -> Unit) = OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
    )
    field(current, stringResource(Res.string.acct_current_password)) { current = it }
    field(next, stringResource(Res.string.acct_new_password)) { next = it }
    field(confirm, stringResource(Res.string.acct_confirm_password)) { confirm = it }
    val mismatch = confirm.isNotEmpty() && confirm != next
    if (mismatch) Text(stringResource(Res.string.acct_password_mismatch), color = MaterialTheme.colorScheme.error)
    if (next.isNotEmpty() && next.length < 6) Text(stringResource(Res.string.acct_password_short), color = MaterialTheme.colorScheme.error)
    (result as? AccountResult.Failed)?.let { Text(stringResource(it.error.message()), color = MaterialTheme.colorScheme.error) }
    if (busy) CircularProgressIndicator()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = !busy && current.isNotEmpty() && next.length >= 6 && next == confirm, onClick = {
            busy = true; result = null
            scope.launch {
                result = account.changePassword(current, next)
                busy = false
                if (result is AccountResult.Ok) { editing = false; current = ""; next = ""; confirm = "" }
            }
        }) { Text(stringResource(Res.string.acct_save)) }
        TextButton(onClick = { editing = false; result = null }) { Text(stringResource(Res.string.account_delete_cancel)) }
    }
    if (email != null) {
        TextButton(enabled = !busy, onClick = {
            scope.launch { resetSent = account.resetPassword(email) is AccountResult.Ok }
        }) { Text(stringResource(Res.string.acct_forgot_current)) }
        if (resetSent) Text(stringResource(Res.string.account_reset_sent), color = MaterialTheme.colorScheme.primary)
    }
}

/** طلب حذف الحساب (سياسة Play): تأكيد، ثم مستند طلب تنفّذه الإدارة خلال 30 يوماً. */
@Composable
private fun DeletionRequest(account: AccountService) {
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<AccountResult?>(null) }
    when {
        state is AccountResult.Ok -> Text(stringResource(Res.string.account_delete_sent), color = MaterialTheme.colorScheme.primary)
        confirming -> {
            Text(stringResource(Res.string.account_delete_confirm_text), style = MaterialTheme.typography.bodyMedium)
            if (state is AccountResult.Failed) Text(stringResource(Res.string.account_delete_failed), color = MaterialTheme.colorScheme.error)
            Button(
                onClick = { scope.launch { state = account.requestDeletion() } },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(Res.string.account_delete_confirm)) }
            TextButton(onClick = { confirming = false; state = null }) { Text(stringResource(Res.string.account_delete_cancel)) }
        }
        else -> TextButton(onClick = { confirming = true }) {
            Text(stringResource(Res.string.account_delete), color = MaterialTheme.colorScheme.error)
        }
    }
}
