package com.examready.app.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.examready.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

object GoogleSignInHelper {
    suspend fun getGoogleIdToken(context: Context): Result<String> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Google Sign-In Web Client ID is not configured.")
            )
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            // First try the quick account list. If the phone has no saved Google account for this app,
            // fall back to the full "Sign in with Google" sheet, which also lets the user add an account.
            val response = try {
                credentialManager.getCredential(context = context, request = request)
            } catch (_: NoCredentialException) {
                val fullSheet = GetCredentialRequest.Builder()
                    .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
                    .build()
                credentialManager.getCredential(context = context, request = fullSheet)
            }
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(googleCredential.idToken)
            } else {
                Result.failure(IllegalStateException("Unexpected credential type received from Google."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Google Sign-In was cancelled."))
        } catch (e: NoCredentialException) {
            Result.failure(
                IllegalStateException(
                    "Google sign-in could not start. Add a Google account in your phone Settings (Accounts), update Google Play services, then try again. If it still fails, use email sign-up instead.",
                    e
                )
            )
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException(
                    e.message ?: "Google Sign-In failed. Ensure Google Play services and Firebase Android OAuth client are configured.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
