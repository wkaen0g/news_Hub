# 开发日志

## 2026-05-11 — 架构重构 v2.0

### 构建系统修复
- **降低 minSdk**: 34 → 24，支持更多设备
- **清理依赖**: 移除 7 个未使用的 Compose/Filament/Benchmark 库
- **迁移 KSP**: kapt → KSP，解决 Kotlin 2.0.21 元数据版本兼容问题
- **更新插件**: 添加 fragment-ktx、lifecycle 依赖

### Bug 修复
- **Python 模块名**: `hello.py` → `news_fetcher.py`，修复 Kotlin 调用时的模块名不匹配
- **AES 加密**: ECB 模式 → GCM 认证加密，硬编码密钥 → PBKDF2 派生密钥
- **自适应图标**: `mipmap-anydpi` → `mipmap-anydpi-v26`，适配 minSdk 24
- **无用 import**: 移除 NavAdapter 中的 Compose 误引用

### 数据层重构
- **引入 Room**: 替代 SharedPreferences 存储新闻数据
- **3 个实体**: ArticleEntity、BookmarkEntity、SearchHistoryEntity
- **3 个 DAO**: 支持分类查询、搜索、收藏、历史记录
- **NewsRepository**: 统一数据协调层，桥接 Python + Room + UI
- **3 个 ViewModel**: NewsViewModel、SearchViewModel、BookmarkViewModel

### 新功能
- **新闻详情页**: CollapsingToolbarLayout 视差头部 + 收藏 + 分享 + 原文链接
- **搜索功能**: SearchView 实时搜索 + 300ms 防抖 + 搜索历史 ChipGroup
- **设置页**: 深色模式切换 + 自动刷新间隔 + 缓存管理
- **滑动操作**: ItemTouchHelper 左滑收藏、右滑分享
- **WorkManager**: 替代 Timer 实现后台定时刷新

### Python 端
- **模块拆分**: config.py (配置) + news_fetcher.py (主逻辑) + search_news() (搜索)
- **API 密钥**: 未配置时自动降级到中文 mock 数据

### 包结构重组
- 旧扁平结构 → 分层子包: auth/, data/, python/, ui/, util/, worker/

### 已知问题 (低优先级)
- 用户系统仍为本地 mock (SharedPreferences)
- NewsAPI 密钥需手动配置
- RegisterActivity 使用已弃用的 onBackPressed()

---

## 2026-05-11 — UI 修复

### 新闻详情页
- **阅读全文字体增大**: TextButton 样式 → `materialButtonOutlinedStyle` 轮廓按钮 + `textSize="16sp"`
- **Toolbar 可见性增强**: `statusBarScrim` 状态栏遮罩 + `navigationIconTint` 白色着色

### 全页面状态栏适配
- **统一方案**: 移除代码层 `WindowInsetsCompat` 方案，改用 XML 层 `android:fitsSystemWindows="true"`
- **覆盖页面**: 首页、详情页、搜索页、设置页、登录页、注册页共 6 个布局
- **原理**: 系统自动根据状态栏高度偏移内容，不压缩 Toolbar 内部空间，所有按钮完整可见

### 布局文件变更
- `activity_news_detail.xml` — CollapsingToolbarLayout 属性、按钮样式优化
- `activity_main.xml` — CoordinatorLayout + AppBarLayout 添加 fitsSystemWindows
- `activity_search.xml` — 根布局添加 fitsSystemWindows
- `activity_settings.xml` — 根布局添加 fitsSystemWindows
- `activity_login.xml` — 根布局添加 fitsSystemWindows
- `activity_register.xml` — 根布局添加 fitsSystemWindows

---

## 2026-05-11 — 国内 API 切换

### 数据源切换
- **放弃 NewsAPI** → 改用**天行数据** (tianapi.com)，HTTP 协议国内可直连
- 10 个分类无缝映射到天行栏目（头条/all、国内/guonei、国际/world 等）
- API 不可达或密钥未配置时自动降级到内置中文模拟数据

### Python 模块精简
- 移除 `_fetch_from_newsapi` / `_parse_newsapi_data` / `_parse_datetime` 等 NewsAPI 专属代码
- 新增 `_fetch_from_tianapi` / `_parse_tianapi` 天行 API 调用
- `search_news()` 先走 API 搜索，失败降级到模拟数据过滤
- 清理 `config.py`，仅保留天行密钥和栏目映射

