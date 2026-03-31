package com.abemedia.pawrelief.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abemedia.pawrelief.auth.GoogleSignInHelper
import com.abemedia.pawrelief.data.remote.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val isAuthenticated: Boolean = false,
    val userId: String? = null,
    val userEmail: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

class AuthViewModel : ViewModel() {

    private val client = SupabaseClient.client

    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        observeAuthState()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        _authState.value = AuthState(
                            isAuthenticated = true,
                            userId = user?.id,
                            userEmail = user?.email,
                            isLoading = false,
                            error = null
                        )
                    }
                    is SessionStatus.NotAuthenticated -> {
                        _authState.value = AuthState(
                            isAuthenticated = false,
                            isLoading = false,
                            error = null
                        )
                    }
                    is SessionStatus.Initializing -> {
                        _authState.value = _authState.value.copy(isLoading = true)
                    }
                    is SessionStatus.RefreshFailure -> {
                        _authState.value = AuthState(
                            isAuthenticated = false,
                            isLoading = false,
                            error = null
                        )
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        _authState.value = _authState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                client.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign in failed", e)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = friendlyError(e)
                )
            }
        }
    }

    fun signUp(email: String, password: String) {
        _authState.value = _authState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign up failed", e)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = friendlyError(e)
                )
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        _authState.value = _authState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val helper = GoogleSignInHelper(context)
                val tokenResult = helper.signIn()

                tokenResult.fold(
                    onSuccess = { idToken ->
                        client.auth.signInWith(IDToken) {
                            this.provider = Google
                            this.idToken = idToken
                        }
                    },
                    onFailure = { e ->
                        Log.e("AuthViewModel", "Google Sign-In failed", e)
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            error = if (e.message?.contains("canceled", true) == true ||
                                       e.message?.contains("cancelled", true) == true)
                                null  // User cancelled — don't show error
                            else
                                "Google sign-in failed. Please try again."
                        )
                    }
                )
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Google Sign-In error", e)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = "Google sign-in failed. Please try again."
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                client.auth.signOut()
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign out failed", e)
            }
        }
    }

    fun clearError() {
        _authState.value = _authState.value.copy(error = null)
    }

    private fun friendlyError(e: Exception): String {
        val message = e.message?.lowercase() ?: return "Something went wrong. Please try again."
        return when {
            "rate limit" in message || "rate_limit" in message ->
                "Too many attempts. Please wait a few minutes and try again."
            "invalid login" in message || "invalid credentials" in message ->
                "Incorrect email or password. Please try again."
            "already registered" in message || "already been registered" in message ->
                "An account with this email already exists. Try signing in instead."
            "password" in message && ("short" in message || "weak" in message || "length" in message) ->
                "Password must be at least 6 characters."
            "invalid email" in message || "valid email" in message ->
                "Please enter a valid email address."
            "network" in message || "connection" in message || "offline" in message ->
                "Unable to connect. Please check your internet connection."
            else -> "Something went wrong. Please try again."
        }
    }
}
