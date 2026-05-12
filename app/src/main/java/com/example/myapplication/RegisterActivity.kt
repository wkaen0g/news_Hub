package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.auth.AuthManager
import com.example.myapplication.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authManager by lazy { AuthManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
    }

    private fun setupViews() {
        // 返回按钮
        binding.backButton.setOnClickListener {
            onBackPressed()
        }

        // 注册按钮
        binding.registerButton.setOnClickListener {
            attemptRegister()
        }

        // 登录链接
        binding.loginLink.setOnClickListener {
            onBackPressed()
        }
    }

    private fun attemptRegister() {
        val username = binding.usernameEditText.text.toString().trim()
        val email = binding.emailEditText.text.toString().trim()
        val password = binding.passwordEditText.text.toString()
        val confirmPassword = binding.confirmPasswordEditText.text.toString()
        val acceptTerms = binding.termsCheckBox.isChecked

        if (validateInput(username, email, password, confirmPassword, acceptTerms)) {
            showLoading(true)

            lifecycleScope.launch {
                try {
                    val result = authManager.register(username, email, password)

                    if (result.success) {
                        Toast.makeText(
                            this@RegisterActivity,
                            "注册成功，请登录",
                            Toast.LENGTH_SHORT
                        ).show()
                        onBackPressed()
                    } else {
                        showError(result.message ?: "注册失败")
                    }
                } catch (e: Exception) {
                    showError("网络连接失败: ${e.message}")
                } finally {
                    showLoading(false)
                }
            }
        }
    }

    private fun validateInput(
        username: String,
        email: String,
        password: String,
        confirmPassword: String,
        acceptTerms: Boolean
    ): Boolean {
        var isValid = true

        if (username.isEmpty()) {
            binding.usernameLayout.error = "请输入用户名"
            isValid = false
        } else if (username.length < 3) {
            binding.usernameLayout.error = "用户名至少3位"
            isValid = false
        } else {
            binding.usernameLayout.error = null
        }

        if (email.isEmpty()) {
            binding.emailLayout.error = "请输入邮箱"
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailLayout.error = "邮箱格式不正确"
            isValid = false
        } else {
            binding.emailLayout.error = null
        }

        if (password.isEmpty()) {
            binding.passwordLayout.error = "请输入密码"
            isValid = false
        } else if (password.length < 6) {
            binding.passwordLayout.error = "密码至少6位"
            isValid = false
        } else {
            binding.passwordLayout.error = null
        }

        if (confirmPassword.isEmpty()) {
            binding.confirmPasswordLayout.error = "请确认密码"
            isValid = false
        } else if (password != confirmPassword) {
            binding.confirmPasswordLayout.error = "两次输入密码不一致"
            isValid = false
        } else {
            binding.confirmPasswordLayout.error = null
        }

        if (!acceptTerms) {
            Toast.makeText(this, "请阅读并同意用户协议", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun showLoading(loading: Boolean) {
        binding.registerButton.isEnabled = !loading
        binding.registerButton.text = if (loading) "创建中..." else "创建账户"
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}