package com.gorman.ourmemoryapp.ui.more.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.ui.more.models.AccountDeletionStatus
import com.gorman.ourmemoryapp.ui.more.models.MoreUiIntent
import com.gorman.ourmemoryapp.ui.more.models.SignInStatus
import kotlinx.coroutines.launch

@Composable
fun rememberGoogleSignInAction(onUiIntent: (MoreUiIntent) -> Unit): () -> Unit {
    return rememberGoogleTokenAction(
        onStart = { onUiIntent(MoreUiIntent.OnGoogleSignInStarted) },
        onToken = { onUiIntent(MoreUiIntent.OnGoogleIdToken(it)) },
        onCancelled = { onUiIntent(MoreUiIntent.OnGoogleSignInFailed(SignInStatus.IDLE)) },
        onFailed = { onUiIntent(MoreUiIntent.OnGoogleSignInFailed(SignInStatus.FAILED)) }
    )
}

@Composable
fun rememberGoogleReauthForDeleteAction(onUiIntent: (MoreUiIntent) -> Unit): () -> Unit {
    return rememberGoogleTokenAction(
        onStart = { onUiIntent(MoreUiIntent.OnDeleteAccountStarted) },
        onToken = { onUiIntent(MoreUiIntent.OnDeleteAccountToken(it)) },
        onCancelled = { onUiIntent(MoreUiIntent.OnDeleteAccountFailed(AccountDeletionStatus.IDLE)) },
        onFailed = { onUiIntent(MoreUiIntent.OnDeleteAccountFailed(AccountDeletionStatus.FAILED)) }
    )
}

@Composable
private fun rememberGoogleTokenAction(
    onStart: () -> Unit,
    onToken: (String) -> Unit,
    onCancelled: () -> Unit,
    onFailed: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val clientId = stringResource(R.string.default_web_client_id)
    return remember(context, clientId, onStart, onToken, onCancelled, onFailed) {
        {
            onStart()
            scope.launch {
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                    .build()
                try {
                    val credential = credentialManager.getCredential(context, request).credential
                    val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    onToken(idToken)
                } catch (_: GetCredentialCancellationException) {
                    onCancelled()
                } catch (_: NoCredentialException) {
                    onFailed()
                } catch (_: GetCredentialException) {
                    onFailed()
                } catch (_: GoogleIdTokenParsingException) {
                    onFailed()
                }
            }
        }
    }
}
