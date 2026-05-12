package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.myapplication.databinding.ActivitySettingsBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val settingsPrefs by lazy { getSharedPreferences("settings_prefs", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        loadSettings()
        setupListeners()
    }

    private fun loadSettings() {
        // 深色模式
        val nightMode = settingsPrefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        binding.darkModeRadioGroup.check(
            when (nightMode) {
                AppCompatDelegate.MODE_NIGHT_YES -> binding.darkModeOn.id
                AppCompatDelegate.MODE_NIGHT_NO -> binding.darkModeOff.id
                else -> binding.darkModeSystem.id
            }
        )

        // 刷新间隔
        val refreshInterval = settingsPrefs.getString("refresh_interval", "15") ?: "15"
        binding.refreshIntervalRadioGroup.check(
            when (refreshInterval) {
                "5" -> binding.interval5.id
                "30" -> binding.interval30.id
                else -> binding.interval15.id
            }
        )

        // 缓存信息
        CoroutineScope(Dispatchers.IO).launch {
            val app = application as NewsApplication
            val count = app.repository.getCacheArticleCount()
            withContext(Dispatchers.Main) {
                binding.cacheSizeText.text = "已缓存 $count 篇文章"
            }
        }
    }

    private fun setupListeners() {
        // 深色模式切换
        binding.darkModeRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val nightMode = when (checkedId) {
                binding.darkModeOn.id -> AppCompatDelegate.MODE_NIGHT_YES
                binding.darkModeOff.id -> AppCompatDelegate.MODE_NIGHT_NO
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            settingsPrefs.edit().putInt("night_mode", nightMode).apply()
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }

        // 刷新间隔
        binding.refreshIntervalRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val interval = when (checkedId) {
                binding.interval5.id -> "5"
                binding.interval30.id -> "30"
                else -> "15"
            }
            settingsPrefs.edit().putString("refresh_interval", interval).apply()
            Toast.makeText(this, "刷新间隔已设为 ${interval} 分钟", Toast.LENGTH_SHORT).show()
        }

        // 清除缓存
        binding.clearCacheButton.setOnClickListener {
            CoroutineScope(Dispatchers.IO).launch {
                val app = application as NewsApplication
                app.repository.purgeOldCache(0) // 清除所有缓存
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingsActivity, "缓存已清除", Toast.LENGTH_SHORT).show()
                    binding.cacheSizeText.text = "已缓存 0 篇文章"
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
