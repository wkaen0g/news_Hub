package com.example.myapplication.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.myapplication.data.dao.ArticleDao
import com.example.myapplication.data.dao.BookmarkDao
import com.example.myapplication.data.dao.SearchHistoryDao
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.data.entity.BookmarkEntity
import com.example.myapplication.data.entity.SearchHistoryEntity

@Database(
    entities = [ArticleEntity::class, BookmarkEntity::class, SearchHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
