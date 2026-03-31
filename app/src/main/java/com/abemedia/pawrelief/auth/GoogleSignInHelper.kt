package com.abemedia.pawrelief.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.util.UUID

/**
 * Handles Google Sign-In via Android Credential Manager,
 * returns an ID token that Supabase can use to authenticate.
 */
class GoogleSignInHelper(private val context: Context) {

    companion object {
        private const val TAG = "GoogleSignIn"
        // Web client ID from Google Cloud Console (used for Supabase Google provider)
        // This must match the OAuth 2.0 client configured in Supabase Dashboard > Auth > Providers > Google
        const val WEB_CLIENT_ID = "207798816843-j87c83hk83rbt438v1true33lv7br079.apps.googleusercontent.com"
    }

    private val credentialManager = CredentialManager.create(context)

    /**
     * Launches the Google Sign-In flow and returns the ID token on success.
     */
    suspend fun signIn(): Result<String> {
        return try {
            val nonce = generateNonce()

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(WEB_CLIENT_ID)
                .setAutoSelectEnabled(true)
                .setNonce(nonce)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(context, request)
            handleSignInResult(result)
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            Result.failure(e)
        }
    }

    private fun handleSignInResult(result: GetCredentialResponse): Result<String> {
        val credential = result.credential

        return when (credential) {
            is CustomCredential -> {
                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    try {
                        val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)
                        Log.d(TAG, "Google Sign-In success: ${googleIdToken.id}")
                        Result.success(googleIdToken.idToken)
                    } catch (e: GoogleIdTokenParsingException) {
                        Log.e(TAG, "Invalid Google ID token", e)
                        Result.failure(e)
                    }
                } else {
                    Result.failure(Exception("Unexpected credential type: ${credential.type}"))
                }
            }
            else -> Result.failure(Exception("Unexpected credential type"))
        }
    }

    private fun generateNonce(): String {
        val rawNonce = UUID.randomUUID().toString()
        val bytes = MessageDigest.getInstance("SHA-256").digest(rawNonce.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
