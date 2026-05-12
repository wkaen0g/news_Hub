# News Hub 开发文档

## 项目概述

即时新闻 Android 应用，基于 Kotlin + Python (Chaquopy) 构建，无需独立后端服务器。

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| UI | Android XML + ViewBinding | Material Design 3 风格 |
| 语言 | Kotlin 2.0.21 | 主要开发语言 |
| 脚本 | Python 3.13 (Chaquopy) | 端内运行，负责新闻数据获取 |
| 数据库 | Room 2.6.1 | 本地持久化存储 |
| 图片 | Glide 4.16 | 图片加载与缓存 |
| JSON | Gson 2.11 | JSON 序列化/反序列化 |
| 后台 | WorkManager 2.9.1 | 定时新闻刷新 |
| 架构 | MVVM + Repository | Android 推荐架构 |

## 项目结构

```
com.example.myapplication/
  .NewsApplication.kt            # Application 入口，初始化数据库/Python
  .LoginActivity.kt              # 登录页
  .RegisterActivity.kt           # 注册页
  .MainActivity.kt               # 主界面 (ViewPager2 + 10个分类Tab)
  .NewsDetailActivity.kt         # 新闻详情页
  .SearchActivity.kt             # 搜索页
  .SettingsActivity.kt           # 设置页
  auth/
    AuthManager.kt               # 本地认证管理 (AES/GCM加密)
  data/
    entity/
      ArticleEntity.kt           # 文章实体 (Room表)
      BookmarkEntity.kt          # 收藏实体
      SearchHistoryEntity.kt     # 搜索历史实体
    dao/
      ArticleDao.kt              # 文章数据访问
      BookmarkDao.kt             # 收藏数据访问
      SearchHistoryDao.kt        # 搜索历史数据访问
    repository/
      NewsRepository.kt          # 统一数据协调层
    AppDatabase.kt               # Room数据库定义
  python/
    PythonManager.kt             # Chaquopy桥接层
  ui/
    adapter/
      NewsAdapter.kt             # 新闻列表适配器
      NavAdapter.kt              # 导航抽屉适配器
    fragment/
      NewsFragment.kt            # 新闻列表Fragment
    viewmodel/
      NewsViewModel.kt           # 新闻列表ViewModel
      SearchViewModel.kt         # 搜索ViewModel
      BookmarkViewModel.kt       # 收藏ViewModel
  util/
    UiState.kt                   # 统一UI状态封装
  worker/
    NewsRefreshWorker.kt         # 后台刷新Worker

app/src/main/python/
  news_fetcher.py                # 新闻获取主模块
  config.py                      # API配置
```

## 核心数据流

```
NewsApplication (单例持有)
  ├── AppDatabase (Room) → ArticleDao / BookmarkDao / SearchHistoryDao
  ├── PythonManager → news_fetcher.py → NewsAPI.org
  └── NewsRepository (统一数据协调层)
        ├── NewsViewModel → MainActivity → ViewPager2 → NewsFragment → NewsAdapter
        ├── SearchViewModel → SearchActivity → NewsAdapter
        └── BookmarkViewModel → NewsDetailActivity
```

## 缓存策略

1. Python 调用 NewsAPI 获取最新新闻 JSON
2. Kotlin 解析 JSON 为 ArticleEntity 列表
3. 通过 Room upsert 写入本地数据库（URL 唯一索引去重）
4. UI 通过 LiveData/Flow 观察数据库变化自动更新
5. 网络失败时 Room 保留旧缓存，用户无感知降级

## 认证方案

- 本地 SharedPreferences 存储，无服务端
- 密码使用 AES-GCM 认证加密
- 密钥通过 PBKDF2 从设备 AndroidId 派生
- 支持"记住我"功能

## 构建要求

- Android Studio / Gradle 8.13+
- JDK 17+
- Python 3.13 (用于 Chaquopy 编译)
- Android SDK 36, minSdk 24

## 配置新闻 API 密钥

使用**天行数据**（国内可直连）：
1. 访问 https://www.tianapi.com 免费注册
2. 编辑 `app/src/main/python/config.py`
3. 将 `TIANAPI_KEY = "YOUR_TIANAPI_KEY"` 替换为你的密钥
4. 重新编译安装，API 不可达时自动降级到内置中文模拟数据

## UI 适配说明

### 状态栏适配
- **全局统一方案**：所有页面根布局添加 `android:fitsSystemWindows="true"`
- `CoordinatorLayout` + `AppBarLayout` 的页面（首页、详情页）两者均设，系统自动将 AppBar 区域下移至状态栏下方
- 普通页面（搜索、设置、登录、注册）根布局设置即可，内容自动偏移
- 无需代码干预，适配所有机型（含刘海屏/挖孔屏）

### 详情页布局
- 顶部：`CollapsingToolbarLayout` 视差图片 + `statusBarScrim` 状态栏遮罩
- Toolbar 按钮：`navigationIconTint` 白色着色，确保在图片背景上清晰可见
- 正文：16sp 字号 + 6dp 行间距
- 底部："阅读原文"按钮使用 `materialButtonOutlinedStyle`（16sp），清晰醒目
