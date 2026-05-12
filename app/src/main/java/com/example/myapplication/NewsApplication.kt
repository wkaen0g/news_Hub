package com.example.myapplication

import android.app.Application
import androidx.room.Room
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.repository.NewsRepository
import com.example.myapplication.python.PythonManager

class NewsApplication : Application() {
    lateinit var database: AppDatabase
    lateinit var repository: NewsRepository
    lateinit var pythonManager: PythonManager

    override fun onCreate() {
        super.onCreate()

        // 初始化 Chaquopy Python 运行时
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }

        database = Room.databaseBuilder(this, AppDatabase::class.java, "news_hub.db")
            .fallbackToDestructiveMigration()
            .build()
        pythonManager = PythonManager()
        repository = NewsRepository(database, pythonManager)
    }
}
