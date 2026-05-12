package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Observer
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.myapplication.auth.AuthManager
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.ui.adapter.NavAdapter
import com.example.myapplication.ui.fragment.NewsFragment
import com.example.myapplication.ui.viewmodel.NewsViewModel
import com.example.myapplication.ui.viewmodel.RefreshState
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val authManager by lazy { AuthManager(this) }
    private val newsViewModel by lazy { NewsViewModel(application) }

    private val categories = listOf(
        "头条", "国内", "国际", "财经", "科技",
        "体育", "娱乐", "健康", "教育", "军事"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        setupViews()
        setupNavigation()
        setupRefreshObserver()
        loadNews()
    }

    private fun setupViews() {
        binding.viewPager.adapter = NewsPagerAdapter(this)

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = categories[position]
        }.attach()

        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshNews()
        }
        binding.swipeRefreshLayout.setColorSchemeResources(
            android.R.color.holo_blue_bright,
            android.R.color.holo_red_light
        )

        binding.refreshButton.setOnClickListener {
            binding.swipeRefreshLayout.isRefreshing = true
            refreshNews()
        }

        // 搜索按钮跳转
        binding.searchButton.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }
    }

    private fun setupNavigation() {
        binding.menuButton.setOnClickListener {
            binding.drawerLayout.open()
        }

        binding.navRecyclerView.adapter = NavAdapter(categories) { category ->
            val position = categories.indexOf(category)
            if (position != -1) {
                binding.viewPager.currentItem = position
            }
            binding.drawerLayout.close()
        }

        binding.settingsItem.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
            binding.drawerLayout.close()
        }

        binding.logoutItem.setOnClickListener {
            authManager.logout()
            // 返回登录页
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }

    private fun setupRefreshObserver() {
        newsViewModel.refreshState.observe(this) { state ->
            when (state) {
                is RefreshState.Loading -> {
                    binding.swipeRefreshLayout.isRefreshing = true
                }
                is RefreshState.Success -> {
                    binding.swipeRefreshLayout.isRefreshing = false
                    Toast.makeText(this, "新闻已更新 (${state.updatedCategories}个分类)", Toast.LENGTH_SHORT).show()
                }
                is RefreshState.Error -> {
                    binding.swipeRefreshLayout.isRefreshing = false
                    Toast.makeText(this, state.message, Toast.LENGTH_SHORT).show()
                }
                is RefreshState.Idle -> {
                    binding.swipeRefreshLayout.isRefreshing = false
                }
            }
        }
    }

    private fun loadNews() {
        binding.loadingLayout.visibility = android.view.View.VISIBLE
        // ViewModel 自动从 Room 加载缓存数据，同时触发后台刷新
        newsViewModel.refreshAllNews()
        binding.loadingLayout.visibility = android.view.View.GONE
    }

    private fun refreshNews() {
        newsViewModel.refreshAllNews()
    }

    inner class NewsPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = categories.size

        override fun createFragment(position: Int): NewsFragment {
            return NewsFragment.newInstance(categories[position])
        }
    }
}
