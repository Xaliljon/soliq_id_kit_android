package uz.soliqid.example

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Basic auth uchun login/parolni shifrlangan holda (Android Keystore) saqlaydi va token oladi (`GET auth/get-token`).
 * Faqat test ilovasi uchun: haqiqiy ilovada token host serveringiz orqali olinadi,
 * login/parol ilovaga joylanmaydi.
 */
class AuthStore(context: Context) {
    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        "soliqid_example_auth",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        context.applicationContext,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    val login: String get() = prefs.getString("login", "").orEmpty()
    val password: String get() = prefs.getString("password", "").orEmpty()
    val hasCredentials: Boolean get() = login.isNotEmpty() && password.isNotEmpty()

    fun save(login: String, password: String) {
        prefs.edit().putString("login", login).putString("password", password).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    class TokenError(message: String) : Exception(message)

    /** Har tekshiruvdan oldin yangi token olinadi. */
    suspend fun fetchToken(): String = withContext(Dispatchers.IO) {
        if (!hasCredentials) throw TokenError("Login/parol kiritilmagan")
        val basic = Base64.encodeToString("${login.trim()}:$password".toByteArray(), Base64.NO_WRAP)
        val connection = (URL("https://api.yuzid.uz/auth/get-token").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 30_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Basic $basic")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val token = runCatching { JSONObject(text).optString("token") }.getOrNull().orEmpty()
            if (status !in 200..299 || token.isEmpty()) {
                // Xato javobida token yo'q, shuning uchun matnini ko'rsatish xavfsiz.
                val message = runCatching { JSONObject(text).optString("message") }.getOrNull()
                    ?.takeIf { it.isNotEmpty() } ?: text.take(200)
                throw TokenError("Token olinmadi (HTTP $status) $message")
            }
            token
        } finally {
            connection.disconnect()
        }
    }
}
