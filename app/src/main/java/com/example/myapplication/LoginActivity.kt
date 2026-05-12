package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.auth.AuthManager
import com.example.myapplication.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authManager by lazy { AuthManager(this) }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 检查是否已登录
        if (authManager.isLoggedIn()) {
            navigateToMain()
            return
        }

        setupViews()
    }

    private fun setupViews() {
        // 登录按钮点击事件
        binding.loginButton.setOnClickListener {
            attemptLogin()
        }

        // 注册链接点击事件
        binding.registerLink.setOnClickListener {
            navigateToRegister()
        }

        // 加载保存的用户名
        val savedEmail = authManager.getSavedEmail()
        if (savedEmail.isNotEmpty()) {
            binding.emailEditText.setText(savedEmail)
            binding.rememberMeCheckBox.isChecked = true
        }
    }

    private fun attemptLogin() {
        val email = binding.emailEditText.text.toString().trim()
        val password = binding.passwordEditText.text.toString()
        val rememberMe = binding.rememberMeCheckBox.isChecked

        if (validateInput(email, password)) {
            showLoading(true)

            lifecycleScope.launch {
                try {
                    val result = authManager.login(email, password, rememberMe)

                    if (result.success) {
                        Toast.makeText(this@LoginActivity, "登录成功", Toast.LENGTH_SHORT).show()
                        navigateToMain()
                    } else {
                        showError(result.message ?: "登录失败")
                    }
                } catch (e: Exception) {
                    showError("网络连接失败: ${e.message}")
                } finally {
                    showLoading(false)
                }
            }
        }
    }

    private fun validateInput(email: String, password: String): Boolean {
        if (email.isEmpty()) {
            binding.emailLayout.error = "请输入邮箱"
            return false
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailLayout.error = "邮箱格式不正确"
            return false
        }

        if (password.isEmpty()) {
            binding.passwordLayout.error = "请输入密码"
            return false
        }

        if (password.length < 6) {
            binding.passwordLayout.error = "密码至少6位"
            return false
        }

        binding.emailLayout.error = null
        binding.passwordLayout.error = null
        return true
    }

    private fun showLoading(loading: Boolean) {
        binding.loginButton.isEnabled = !loading
        binding.loginButton.text = if (loading) "登录中..." else "登录"
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun navigateToRegister() {
        val intent = Intent(this, RegisterActivity::class.java)
        startActivity(intent)
    }
}