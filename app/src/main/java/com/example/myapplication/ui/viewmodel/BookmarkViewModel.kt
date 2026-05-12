package com.example.myapplication.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.NewsApplication
import com.example.myapplication.data.entity.ArticleEntity
import kotlinx.coroutines.launch

class BookmarkViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as NewsApplication).repository

    val bookmarkedArticles: LiveData<List<ArticleEntity>> =
        repository.getBookmarkedArticles().asLiveData()

    fun addBookmark(articleId: String) {
        viewModelScope.launch {
            repository.addBookmark(articleId)
        }
    }

    fun removeBookmark(articleId: String) {
        viewModelScope.launch {
            repository.removeBookmark(articleId)
        }
    }
}
