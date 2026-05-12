package com.example.myapplication

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.asLiveData
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.bumptech.glide.request.RequestOptions
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.databinding.ActivityNewsDetailBinding
import com.example.myapplication.ui.viewmodel.BookmarkViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NewsDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewsDetailBinding
    private val bookmarkViewModel by lazy { BookmarkViewModel(application) }
    private var article: ArticleEntity? = null
    private var isBookmarked = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewsDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""

        setupWebView()

        val articleId = intent.getStringExtra("article_id") ?: run {
            Toast.makeText(this, "文章ID缺失", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadArticle(articleId)
        observeBookmarkState(articleId)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.detail_menu, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        menu?.findItem(R.id.action_bookmark)?.apply {
            setIcon(if (isBookmarked) android.R.drawable.star_big_on else android.R.drawable.star_big_off)
            title = if (isBookmarked) "取消收藏" else "收藏"
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_bookmark -> {
                val a = article ?: return true
                if (isBookmarked) bookmarkViewModel.removeBookmark(a.id)
                else bookmarkViewModel.addBookmark(a.id)
                true
            }
            R.id.action_share -> {
                val a = article ?: return true
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, a.title)
                    putExtra(Intent.EXTRA_TEXT, "${a.title}\n${a.url}")
                }
                startActivity(Intent.createChooser(intent, "分享到"))
                true
            }
            R.id.action_refresh -> {
                article?.let { binding.webView.loadUrl(it.url) }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupWebView() {
        binding.webView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    binding.webProgress.visibility = View.VISIBLE
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    binding.webProgress.visibility = View.GONE
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    // 保持在 WebView 内打开所有链接
                    view?.loadUrl(request?.url.toString())
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    binding.webProgress.progress = newProgress
                    if (newProgress == 100) {
                        binding.webProgress.visibility = View.GONE
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    // 用网页标题更新折叠标题
                    if (!title.isNullOrBlank() && !title.startsWith("http")) {
                        binding.toolbar.title = title
                    }
                }
            }
        }
    }

    private fun loadArticle(articleId: String) {
        lifecycleScope.launch {
            val app = application as NewsApplication
            article = withContext(Dispatchers.IO) { app.repository.getArticleById(articleId) }
            article?.let { displayArticle(it) }
                ?: Toast.makeText(this@NewsDetailActivity, "文章未找到", Toast.LENGTH_SHORT).show()
        }
    }

    private fun displayArticle(article: ArticleEntity) {
        // 加载头图
        Glide.with(this)
            .load(article.imageUrl)
            .apply(RequestOptions().centerCrop())
            .transition(DrawableTransitionOptions.withCrossFade())
            .into(binding.imageView)

        // 展开状态下显示文章标题
        binding.toolbar.title = article.title

        // WebView 直接加载原文
        binding.webView.loadUrl(article.url)
    }

    private fun observeBookmarkState(articleId: String) {
        val app = application as NewsApplication
        app.repository.isBookmarked(articleId).asLiveData().observe(this) { bookmarked ->
            isBookmarked = bookmarked
            invalidateOptionsMenu()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
