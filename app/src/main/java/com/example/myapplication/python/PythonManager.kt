package com.example.myapplication.python

import com.chaquo.python.Python
import com.example.myapplication.data.entity.ArticleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

class PythonManager {

    init {
        if (!Python.isStarted()) {
            // Python 运行时应由 Application 在更早阶段通过 AndroidPlatform 启动
            throw IllegalStateException("Python 运行时尚未启动，请确保 NewsApplication 已初始化")
        }
    }

    // 获取所有分类新闻，返回 分类 -> 文章列表 的映射
    suspend fun getNewsData(): Map<String, List<ArticleEntity>> = withContext(Dispatchers.IO) {
        try {
            val newsModule = Python.getInstance().getModule("news_fetcher")
            val result = newsModule.callAttr("fetch_all_news")
            if (result != null && result.toString().isNotEmpty()) {
                val json = result.toString()
                android.util.Log.d("NewsAPI", "获取到新闻数据: ${json.length} 字符")
                parseNewsJson(json)
            } else {
                android.util.Log.w("NewsAPI", "Python 返回空数据，降级到模拟数据")
                generateMockData()
            }
        } catch (e: Exception) {
            android.util.Log.e("NewsAPI", "Python 调用失败: ${e.message}", e)
            generateMockData()
        }
    }

    // 搜索新闻
    suspend fun searchNews(query: String): List<ArticleEntity> = withContext(Dispatchers.IO) {
        try {
            val newsModule = Python.getInstance().getModule("news_fetcher")
            val result = newsModule.callAttr("search_news", query)
            if (result != null && result.toString().isNotEmpty()) {
                val json = result.toString()
                android.util.Log.d("NewsAPI", "搜索结果: ${json.length} 字符")
                parseArticleListJson(json)
            } else {
                android.util.Log.w("NewsAPI", "搜索返回空数据")
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("NewsAPI", "搜索失败: ${e.message}", e)
            emptyList()
        }
    }

    // 解析分类新闻 JSON
    private fun parseNewsJson(jsonString: String): Map<String, List<ArticleEntity>> {
        val newsMap = mutableMapOf<String, List<ArticleEntity>>()
        try {
            val json = JSONObject(jsonString)
            val categories = json.keys()
            while (categories.hasNext()) {
                val category = categories.next()
                val articles = json.getJSONArray(category)
                val articleList = mutableListOf<ArticleEntity>()
                for (i in 0 until articles.length()) {
                    val article = articles.getJSONObject(i)
                    articleList.add(
                        ArticleEntity(
                            id = article.optString("id", UUID.randomUUID().toString()),
                            title = article.optString("title", ""),
                            description = article.optString("description", ""),
                            content = article.optString("content", ""),
                            sourceName = article.optString("source", ""),
                            category = category,
                            imageUrl = article.optString("imageUrl", "").ifEmpty { null },
                            publishedAt = article.optLong("publishedAt", System.currentTimeMillis()),
                            url = article.optString("url", "")
                        )
                    )
                }
                if (articleList.isNotEmpty()) {
                    newsMap[category] = articleList
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return newsMap
    }

    // 解析文章列表 JSON（用于搜索结果）
    private fun parseArticleListJson(jsonString: String): List<ArticleEntity> {
        val articleList = mutableListOf<ArticleEntity>()
        try {
            val json = JSONObject(jsonString)
            val articles = json.optJSONArray("articles") ?: return articleList
            for (i in 0 until articles.length()) {
                val article = articles.getJSONObject(i)
                articleList.add(
                    ArticleEntity(
                        id = article.optString("id", UUID.randomUUID().toString()),
                        title = article.optString("title", ""),
                        description = article.optString("description", ""),
                        content = article.optString("content", ""),
                        sourceName = article.optString("source", ""),
                        category = article.optString("category", "搜索"),
                        imageUrl = article.optString("imageUrl", "").ifEmpty { null },
                        publishedAt = article.optLong("publishedAt", System.currentTimeMillis()),
                        url = article.optString("url", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return articleList
    }

    // 生成模拟新闻数据（离线/错误时的降级方案）
    private fun generateMockData(): Map<String, List<ArticleEntity>> {
        val newsMap = mutableMapOf<String, List<ArticleEntity>>()
        val categories = listOf("头条", "国内", "国际", "财经", "科技", "体育", "娱乐", "健康", "教育", "军事")
        val sources = listOf("新华社", "人民日报", "央视新闻", "腾讯新闻", "网易新闻", "新浪新闻")

        categories.forEach { category ->
            val articleList = (1..10).map { i ->
                ArticleEntity(
                    id = "mock_${category}_$i",
                    title = "${sources[i % sources.size]}：${category}热点新闻 ${i}",
                    description = "这是${category}分类下第${i}条新闻的简要描述，包含主要内容和亮点。",
                    content = "这里是${category}分类下第${i}条新闻的详细内容。包含完整的新闻报道正文。",
                    sourceName = sources[i % sources.size],
                    category = category,
                    imageUrl = null,
                    publishedAt = System.currentTimeMillis() - (i * 3600000L),
                    url = "https://example.com/news_${category}_$i"
                )
            }
            newsMap[category] = articleList
        }
        return newsMap
    }
}
