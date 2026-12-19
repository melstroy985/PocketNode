package app.pocketnode.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Лёгкие локальные аккаунты: без базы данных и без сервера. Пароль хранится как PBKDF2-хэш с солью. */
object Accounts {
    private fun prefs(c: Context) = c.getSharedPreferences("accounts", Context.MODE_PRIVATE)

    private fun hash(pass: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pass.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    fun current(c: Context): String? = prefs(c).getString("current", null)

    fun logout(c: Context) = prefs(c).edit().remove("current").apply()

    /** false, если такое имя уже занято. */
    fun register(c: Context, rawName: String, pass: String): Boolean {
        val name = rawName.trim().lowercase()
        val p = prefs(c)
        if (p.contains("u_$name")) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        p.edit()
            .putString("u_$name", b64(salt) + ":" + b64(hash(pass, salt)))
            .putString("current", name)
            .apply()
        return true
    }

    fun login(c: Context, rawName: String, pass: String): Boolean {
        val name = rawName.trim().lowercase()
        val p = prefs(c)
        val stored = p.getString("u_$name", null) ?: return false
        val (saltB64, hashB64) = stored.split(":").let { it[0] to it[1] }
        val actual = hash(pass, Base64.decode(saltB64, Base64.NO_WRAP))
        val ok = MessageDigest.isEqual(actual, Base64.decode(hashB64, Base64.NO_WRAP))
        if (ok) p.edit().putString("current", name).apply()
        return ok
    }
}
