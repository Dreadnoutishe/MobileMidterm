package com.example.marscolonymanager.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marscolonymanager.data.AccountException
import com.example.marscolonymanager.data.AccountRepository
import com.example.marscolonymanager.model.AccountAccess
import com.example.marscolonymanager.model.AccountProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AccountFormState(
    val creating: Boolean = false,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val requestError: String? = null,
    val notice: String? = null,
    val submitting: Boolean = false
)

internal data class AccountProfileState(
    val profile: AccountProfile? = null,
    val loading: Boolean = true,
    val signingOut: Boolean = false,
    val error: String? = null
)

internal class AccountViewModel(private val account: AccountRepository) : ViewModel() {
    val access = account.access
    private val _form = MutableStateFlow(AccountFormState())
    val form = _form.asStateFlow()
    private val _profile = MutableStateFlow(AccountProfileState())
    val profile = _profile.asStateFlow()
    private var profileJob: Job? = null

    init {
        viewModelScope.launch { account.restore() }
        viewModelScope.launch {
            access.collectLatest { role ->
                if (role is AccountAccess.SignedIn) {
                    delay((role.expiresAt - System.currentTimeMillis()).coerceAtLeast(0L))
                    account.expireSession()
                } else {
                    _profile.value = AccountProfileState()
                }
            }
        }
    }

    fun setName(value: String) = _form.update { it.copy(name = value, nameError = null, requestError = null) }
    fun setEmail(value: String) = _form.update { it.copy(email = value, emailError = null, requestError = null) }
    fun setPassword(value: String) = _form.update { it.copy(password = value, passwordError = null, requestError = null) }

    fun changeMode(creating: Boolean) {
        _form.value = AccountFormState(creating = creating, email = _form.value.email)
    }

    fun clearForm() {
        if (!_form.value.submitting) _form.value = AccountFormState()
    }

    fun submit() {
        val input = _form.value
        if (input.submitting || access.value != AccountAccess.Guest) return
        val name = input.name.trim()
        val email = input.email.trim()
        val nameError = if (input.creating && name.length !in 2..40) "Use 2 to 40 characters." else null
        val emailError = if (email.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            "Enter a valid email address."
        } else null
        val passwordError = when {
            input.password.isEmpty() -> "Enter your password."
            input.creating && input.password.length < 8 -> "Use at least 8 characters."
            input.password.length > 128 -> "Use at most 128 characters."
            else -> null
        }
        val valid = nameError == null && emailError == null && passwordError == null
        _form.value = input.copy(
            nameError = nameError, emailError = emailError, passwordError = passwordError,
            requestError = null, notice = null, submitting = valid
        )
        if (!valid) return

        viewModelScope.launch {
            try {
                if (input.creating) account.signUp(name, email, input.password)
                else account.signIn(email, input.password)
                _form.value = AccountFormState()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                _form.update { it.copy(
                    submitting = false, requestError = message(failure, "Couldn’t sign in. Try again.")
                ) }
            }
        }
    }

    fun loadProfile() {
        val role = access.value as? AccountAccess.SignedIn ?: return
        profileJob?.cancel()
        _profile.update { it.copy(loading = true, error = null) }
        profileJob = viewModelScope.launch {
            try {
                val loaded = account.profile()
                if (access.value == role) _profile.value = AccountProfileState(profile = loaded, loading = false)
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                val error = message(failure, "Couldn’t load your profile. Try again.")
                if (access.value == role) {
                    _profile.update { it.copy(loading = false, error = error) }
                } else if (access.value == AccountAccess.Guest) {
                    _form.update { it.copy(requestError = error) }
                }
            }
        }
    }

    fun signOut() {
        if (_profile.value.signingOut || access.value !is AccountAccess.SignedIn) return
        profileJob?.cancel()
        _profile.update { it.copy(signingOut = true) }
        viewModelScope.launch {
            try {
                val revoked = account.signOut()
                if (access.value == AccountAccess.Guest && !_form.value.submitting) {
                    _form.value = AccountFormState(notice = if (revoked) "Signed out." else "Signed out on this device.")
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                _profile.update { it.copy(signingOut = false, error = message(failure, "Couldn’t sign out. Try again.")) }
            }
        }
    }

    private fun message(failure: Exception, fallback: String): String =
        (failure as? AccountException)?.message ?: fallback
}
