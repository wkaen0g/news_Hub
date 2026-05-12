package com.example.myapplication.auth

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.security.MessageDigest

data class AuthResult(
    val success: Boolean,
    val message: String? = null,
    val user: User? = null
)

data class User(
    val id: String,
    val username: String,
    val email: String,
    val token: String
)

class AuthManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    // ---- 公开 API ----

    suspend fun login(email: String, password: String, rememberMe: Boolean): AuthResult {
        delay(500)
        if (!isValidUser(email, password)) {
            return AuthResult(false, "邮箱或密码错误")
        }
        val user = User(
            id = generateUserId(email),
            username = email.substringBefore("@"),
            email = email,
            token = generateToken(email)
        )
        saveUser(user, rememberMe)
        return AuthResult(true, "登录成功", user)
    }

    suspend fun register(username: String, email: String, password: String): AuthResult {
        delay(500)
        if (userExists(email)) {
            return AuthResult(false, "该邮箱已注册")
        }
        if (!isPasswordStrong(password)) {
            return AuthResult(false, "密码强度不够，需包含字母和数字")
        }
        saveUserToDatabase(username, email, password)
        return AuthResult(true, "注册成功")
    }

    fun logout() {
        prefs.edit().remove("user").apply()
        prefs.edit().remove("email").apply()
    }

    fun isLoggedIn(): Boolean {
        val userJson = prefs.getString("user", null) ?: return false
        return try {
            gson.fromJson(userJson, User::class.java)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getCurrentUser(): User? {
        val userJson = prefs.getString("user", null) ?: return null
        return try {
            gson.fromJson(userJson, User::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun getSavedEmail(): String = prefs.getString("email", "") ?: ""

    // ---- 内部实现 ----

    private fun isValidUser(email: String, password: String): Boolean {
        val hashed = hashPassword(password)
        val stored = getStoredPassword(email)
        return stored == hashed
    }

    private fun userExists(email: String): Boolean =
        prefs.getString("user_$email", null) != null

    private fun saveUserToDatabase(username: String, email: String, password: String) {
        val data = JSONObject().apply {
            put("username", username)
            put("email", email)
            put("password", hashPassword(password))
            put("createdAt", System.currentTimeMillis())
        }
        prefs.edit().putString("user_$email", data.toString()).apply()
    }

    private fun getStoredPassword(email: String): String? {
        val data = prefs.getString("user_$email", null) ?: return null
        return try {
            JSONObject(data).getString("password")
        } catch (e: Exception) {
            null
        }
    }

    private fun saveUser(user: User, rememberMe: Boolean) {
        val json = gson.toJson(user)
        prefs.edit().apply {
            putString("user", json)
            if (rememberMe) putString("email", user.email)
        }.apply()
    }

    private fun isPasswordStrong(password: String): Boolean =
        password.length >= 6 && password.any { it.isLetter() } && password.any { it.isDigit() }

    private fun generateUserId(email: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(email.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.substring(0, 16)
    }

    private fun generateToken(email: String): String {
        val data = "$email:${System.currentTimeMillis()}"
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(data.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    // SHA-256 哈希 + 盐值，每次同一输入产生相同输出，可正确验证密码
    private fun hashPassword(password: String): String {
        val salt = "NewsHubPasswordHash"
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest((password + salt).toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
