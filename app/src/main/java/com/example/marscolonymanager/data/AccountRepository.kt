package com.example.marscolonymanager.data

import com.example.marscolonymanager.data.remote.AccountApi
import com.example.marscolonymanager.data.remote.AccountSessionDto
import com.example.marscolonymanager.data.remote.RegistrationRequest
import com.example.marscolonymanager.data.remote.SignInRequest
import com.example.marscolonymanager.model.AccountAccess
import com.example.marscolonymanager.model.AccountProfile
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException

internal class AccountException(message: String) : Exception(message)

internal class AccountRepository(
    private val api: AccountApi?,
    private val store: AccountSessionStore
) {
    private val mutex = Mutex()
    private var session: AccountSession? = null
    private val _access = MutableStateFlow<AccountAccess>(AccountAccess.Restoring)
    val access = _access.asStateFlow()

    suspend fun restore() = mutex.withLock {
        if (_access.value != AccountAccess.Restoring) return@withLock
        val saved = withContext(Dispatchers.IO) {
            try {
                store.read()?.takeIf { it.expiresAt > System.currentTimeMillis() }
            } catch (_: IOException) {
                null
            }
        }
        publish(saved)
    }

    suspend fun signUp(callSign: String, email: String, password: String) {
        establish { it.register(RegistrationRequest(callSign, email, password)) }
    }

    suspend fun signIn(email: String, password: String) {
        establish { it.signIn(SignInRequest(email, password)) }
    }

    suspend fun profile(): AccountProfile {
        val active = mutex.withLock { requireSession() }
        val dto = try {
            requireApi().profile("Bearer ${active.token}")
        } catch (failure: HttpException) {
            if (failure.code() == 401) {
                mutex.withLock {
                    if (session == active) clearSession()
                }
                throw AccountException("Your session ended. Please sign in again.")
            }
            throw responseError(failure.code())
        } catch (_: IOException) {
            throw connectionError()
        }
        mutex.withLock {
            if (requireSession() != active) throw AccountException("Your session changed. Open Account again.")
        }
        if (dto.id != active.userId || dto.displayName.isNullOrBlank() ||
            dto.email.isNullOrBlank() || dto.joinedAt == null) {
            throw AccountException("The account server returned an incomplete profile.")
        }
        return AccountProfile(dto.id, dto.displayName, dto.email, Instant.ofEpochMilli(dto.joinedAt))
    }

    suspend fun signOut(): Boolean {
        val previous = mutex.withLock {
            val previous = session
            clearSession()
            previous
        } ?: return true
        return try {
            requireApi().signOut("Bearer ${previous.token}")
            true
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            false
        }
    }

    suspend fun expireSession() = mutex.withLock {
        if (session?.let { it.expiresAt <= System.currentTimeMillis() } == true) clearSession()
    }

    suspend fun <T> forSignedInUser(action: suspend (String) -> T): T =
        mutex.withLock { action(requireSession().userId) }

    private suspend fun establish(request: suspend (AccountApi) -> AccountSessionDto) {
        val dto = try {
            request(requireApi())
        } catch (failure: HttpException) {
            throw responseError(failure.code())
        } catch (_: IOException) {
            throw connectionError()
        }
        if (dto.userId.isNullOrBlank() || dto.token.isNullOrBlank() ||
            dto.expiresAt == null || dto.expiresAt <= System.currentTimeMillis()) {
            throw AccountException("The account server returned an invalid session.")
        }
        val next = AccountSession(dto.userId, dto.token, dto.expiresAt)
        mutex.withLock {
            withContext(NonCancellable + Dispatchers.IO) {
                try {
                    store.write(next)
                } catch (_: Exception) {
                    throw AccountException("This device could not save your session. Try signing in again.")
                }
                publish(next)
            }
        }
    }

    private suspend fun requireSession(): AccountSession {
        val active = session ?: throw AccountException("Sign in to use the Field Notebook.")
        if (active.expiresAt <= System.currentTimeMillis()) {
            clearSession()
            throw AccountException("Your session ended. Please sign in again.")
        }
        return active
    }

    private suspend fun clearSession() = withContext(NonCancellable + Dispatchers.IO) {
        store.clear()
        publish(null)
    }

    private fun publish(next: AccountSession?) {
        session = next
        _access.value = next?.let { AccountAccess.SignedIn(it.userId, it.expiresAt) }
            ?: AccountAccess.Guest
    }

    private fun requireApi(): AccountApi =
        api ?: throw AccountException("The account server URL is missing. See the project setup instructions.")

    private fun connectionError() =
        AccountException("Couldn’t reach the account server. Check your connection and try again.")

    private fun responseError(code: Int) = AccountException(when (code) {
        400 -> "Check the account fields and try again."
        401 -> "The email or password is incorrect."
        409 -> "An account already uses this email. Sign in instead."
        429 -> "Too many requests. Wait a moment and try again."
        else -> "The account server couldn’t finish the request. Try again."
    })
}
