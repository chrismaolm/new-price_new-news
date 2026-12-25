package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Immutable
data class AuthUser(
  val uid: String,
  val displayName: String,
  val email: String,
  val photoUrl: String?,
)

fun FirebaseUser.toAuthUser(): AuthUser {
  val safeEmail = email.orEmpty()
  val safeName = displayName?.takeIf { it.isNotBlank() }
    ?: safeEmail.substringBefore('@').takeIf { it.isNotBlank() }
    ?: "Google"
  return AuthUser(
    uid = uid,
    displayName = safeName,
    email = safeEmail,
    photoUrl = photoUrl?.toString()?.takeIf { it.isNotBlank() },
  )
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onAuthSuccess: (AuthUser) -> Unit,
  onAuthCancelled: () -> Unit,
  onAuthError: (String) -> Unit,
) {
  val activity = context.findActivity() ?: run {
    onAuthError(context.getString(R.string.sign_in_failed))
    return
  }
  val clientId = try {
    context.getString(R.string.default_web_client_id)
  } catch (_: Exception) {
    onAuthError(context.getString(R.string.sign_in_config_missing))
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()

  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val authResult = Firebase.auth
          .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
          .await()
        val user = authResult.user ?: Firebase.auth.currentUser
        if (user != null) {
          onAuthSuccess(user.toAuthUser())
        } else {
          onAuthError(context.getString(R.string.sign_in_failed))
        }
      } else {
        onAuthError(context.getString(R.string.sign_in_failed))
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: NoCredentialException) {
      Log.w("Auth", "No Google credential available: ${e.message}", e)
      onAuthError(context.getString(R.string.sign_in_no_account))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: context.getString(R.string.sign_in_failed))
    }
  }
}

fun signOutFromGoogle(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit,
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}
