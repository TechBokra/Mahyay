package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.shared.ui.res.Res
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
import com.mahyay.shared.ui.res.back
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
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
                    else -> ProfileView(account, user!!.displayName ?: user!!.email.orEmpty())
                }
            }
        }
    }
}

@Composable
private fun SignInForm(account: AccountService) {
    val scope = rememberCoroutineScope()
    var signUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AccountError?>(null) }
    var resetSent by remember { mutableStateOf(false) }
    fun run(block: suspend () -> AccountResult) {
        busy = true; error = null; resetSent = false
        scope.launch {
            val r = block()
            busy = false
            if (r is AccountResult.Failed && r.error != AccountError.CANCELLED) error = r.error
        }
    }

    Text(stringResource(Res.string.account_intro), style = MaterialTheme.typography.bodyMedium)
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
    OutlinedButton(onClick = { scope.launch { account.signOut() } }) { Text(stringResource(Res.string.account_sign_out)) }
    DeletionRequest(account)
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
