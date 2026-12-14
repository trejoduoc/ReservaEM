package com.sebatrejo.resem.data.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.sebatrejo.resem.data.User
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

interface AuthSessionStorage {
    val accessToken: String?
    fun save(token: String, user: User)
    fun currentUser(): User?
    fun clear()
}

object SessionStore : AuthSessionStorage {
    @Volatile
    private var preferences: SharedPreferences? = null
    private val sessionExpiredEvents = Channel<Unit>(Channel.CONFLATED)
    val sessionExpired = sessionExpiredEvents.receiveAsFlow()

    override val accessToken: String?
        get() = preferences?.getString(KEY_TOKEN, null)

    fun initialize(context: Context) {
        if (preferences != null) return
        synchronized(this) {
            if (preferences == null) {
                val masterKey = MasterKey.Builder(context.applicationContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                preferences = EncryptedSharedPreferences.create(
                    context.applicationContext,
                    "resem_session",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }
        }
    }

    override fun save(token: String, user: User) {
        preferences?.edit()
            ?.putString(KEY_TOKEN, token)
            ?.putString(KEY_USER_ID, user.uid)
            ?.putString(KEY_NAME, user.nombre)
            ?.putString(KEY_EMAIL, user.correo)
            ?.putString(KEY_ROLE, user.rol)
            ?.apply()
    }

    override fun currentUser(): User? {
        val prefs = preferences ?: return null
        val token = prefs.getString(KEY_TOKEN, null)
        val id = prefs.getString(KEY_USER_ID, null)
        if (token.isNullOrBlank() || id.isNullOrBlank()) return null
        return User(
            uid = id,
            nombre = prefs.getString(KEY_NAME, "").orEmpty(),
            correo = prefs.getString(KEY_EMAIL, "").orEmpty(),
            rol = prefs.getString(KEY_ROLE, "ALUMNO") ?: "ALUMNO"
        )
    }

    override fun clear() {
        preferences?.edit()?.clear()?.apply()
    }

    fun expireSession() {
        clear()
        sessionExpiredEvents.trySend(Unit)
    }

    private const val KEY_TOKEN = "access_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_NAME = "user_name"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_ROLE = "user_role"
}