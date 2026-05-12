package com.example.myapplication.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.NewsApplication
import com.example.myapplication.data.entity.ArticleEntity
import kotlinx.coroutines.launch

sealed class RefreshState {
    object Idle : RefreshState()
    object Loading : RefreshState()
    data class Success(val updatedCategories: Int) : RefreshState()
    data class Error(val message: String) : RefreshState()
}

class NewsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as NewsApplication).repository

    private val _refreshState = MutableLiveData<RefreshState>(RefreshState.Idle)
    val refreshState: LiveData<RefreshState> = _refreshState

    // 按分类缓存的 LiveData
    private val categoryLiveDataCache = mutableMapOf<String, LiveData<List<ArticleEntity>>>()

    fun getArticlesByCategory(category: String): LiveData<List<ArticleEntity>> {
        return categoryLiveDataCache.getOrPut(category) {
            repository.getArticlesByCategory(category)
        }
    }

    fun refreshAllNews() {
        viewModelScope.launch {
            _refreshState.value = RefreshState.Loading
            val result = repository.refreshNews()
            _refreshState.value = result.fold(
                onSuccess = { RefreshState.Success(10) },
                onFailure = { RefreshState.Error(it.message ?: "刷新失败") }
            )
        }
    }
}
