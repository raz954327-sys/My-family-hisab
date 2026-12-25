package com.example.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.SafeFirebase
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@SuppressLint("DiscouragedApi")
private fun resolveWebClientId(context: Context, overrideClientId: String? = null): String? {
    overrideClientId?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    return try {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) null else context.getString(resId).trim().takeIf { it.isNotEmpty() }
    } catch (e: Exception) {
        Log.w("Auth", "Unable to resolve default_web_client_id", e)
        null
    }
}

private suspend fun notifyMain(block: () -> Unit) {
    withContext(Dispatchers.Main) { block() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
    serverClientId: String? = null,
) {
    val auth = SafeFirebase.getAuthOrNull(context)
    if (auth == null) {
        Log.w("Auth", "Skipping auto sign-in: FirebaseAuth unavailable")
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context, serverClientId)
    if (clientId == null) {
        Log.w("Auth", "Skipping auto sign-in: missing default_web_client_id")
        onUnauthenticated()
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val result = auth.signInWithCredential(firebaseCred).await()
                if (result.user != null) {
                    notifyMain { onAuthSuccess() }
                    return@launch
                }
            }
            notifyMain { onUnauthenticated() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Auto sign-in skipped", e)
            notifyMain { onUnauthenticated() }
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    serverClientId: String? = null,
) {
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to launch Google Sign-In")
        return
    }
    val auth = SafeFirebase.getAuthOrNull(context)
    if (auth == null) {
        onAuthError("Firebase is not configured")
        return
    }
    val clientId = resolveWebClientId(context, serverClientId)
    if (clientId == null) {
        onAuthError("Google Sign-In config missing (default_web_client_id)")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val result = auth.signInWithCredential(firebaseCred).await()
                if (result.user != null) {
                    notifyMain { onAuthSuccess() }
                } else {
                    notifyMain { onAuthError("Sign-in did not return a user") }
                }
            } else {
                notifyMain { onAuthError("Unexpected credential type: ${cred::class.java.simpleName}") }
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled", e)
            notifyMain { onAuthCancelled() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            notifyMain { onAuthError(e.localizedMessage ?: e.message ?: "Google Sign-In failed") }
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
    context: Context? = null,
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(androidx.credentials.ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state", e)
            } finally {
                val auth = if (context != null) {
                    SafeFirebase.getAuthOrNull(context)
                } else {
                    runCatching { com.google.firebase.Firebase.auth }.getOrNull()
                }
                auth?.signOut()
                notifyMain { onSignOutComplete() }
            }
        }
    }
}
