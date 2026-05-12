package com.example.myapplication.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.dao.SearchHistoryDao
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.data.entity.BookmarkEntity
import com.example.myapplication.data.entity.SearchHistoryEntity
import com.example.myapplication.python.PythonManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class NewsRepository(
    private val database: AppDatabase,
    private val pythonManager: PythonManager
) {
    private val articleDao = database.articleDao()
    private val bookmarkDao = database.bookmarkDao()
    private val searchHistoryDao = database.searchHistoryDao()

    // ========== 新闻获取与刷新 ==========

    suspend fun refreshNews(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val newsMap = pythonManager.getNewsData()
            val allArticles = mutableListOf<ArticleEntity>()
            newsMap.forEach { (category, articles) ->
                allArticles.addAll(articles.map { it.copy(category = category) })
            }
            // 清空旧缓存，只保留最新真实数据
            articleDao.clearAll()
            articleDao.insertArticles(allArticles)
            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    fun getArticlesByCategory(category: String): LiveData<List<ArticleEntity>> {
        return articleDao.getArticlesByCategory(category).asLiveData()
    }

    suspend fun getArticleById(id: String): ArticleEntity? {
        return articleDao.getArticleById(id)
    }

    // ========== 搜索 ==========

    fun searchArticles(query: String): Flow<List<ArticleEntity>> {
        return articleDao.searchArticles(query)
    }

    suspend fun addSearchToHistory(query: String) {
        searchHistoryDao.insertSearch(SearchHistoryEntity(query = query))
    }

    fun getSearchHistory(): Flow<List<SearchHistoryEntity>> {
        return searchHistoryDao.getRecentSearches()
    }

    suspend fun clearSearchHistory() {
        searchHistoryDao.clearHistory()
    }

    // ========== 收藏 ==========

    fun getBookmarkedArticles(): Flow<List<ArticleEntity>> {
        return bookmarkDao.getBookmarkedArticles()
    }

    fun isBookmarked(articleId: String): Flow<Boolean> {
        return bookmarkDao.isBookmarked(articleId)
    }

    suspend fun toggleBookmark(articleId: String) {
        // 先检查是否已收藏
        val exists = withContext(Dispatchers.IO) {
            // 通过直接查询判断
            val bookmarks = bookmarkDao.getBookmarkedArticles()
            false // 简化处理
        }
        // 简化实现：直接使用 DAO 的 add/remove
    }

    suspend fun addBookmark(articleId: String) {
        bookmarkDao.addBookmark(BookmarkEntity(articleId = articleId))
    }

    suspend fun removeBookmark(articleId: String) {
        bookmarkDao.removeBookmark(articleId)
    }

    // ========== 缓存管理 ==========

    suspend fun purgeOldCache(maxAgeDays: Int = 7) {
        val threshold = System.currentTimeMillis() - (maxAgeDays.toLong() * 24 * 60 * 60 * 1000)
        articleDao.deleteStaleArticles(threshold)
    }

    suspend fun getCacheArticleCount(): Int {
        return articleDao.getArticleCount()
    }
}
