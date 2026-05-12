# -*- coding: utf-8 -*-
import http.client, urllib.parse, json
from datetime import datetime
from typing import Dict, List, Any
import hashlib, random
from config import TIANAPI_KEY, TIANAPI_HOST, ACTIVE_ENDPOINTS, SHOW_CATEGORIES
from config import SOURCE_CATEGORY_MAP, CATEGORY_KEYWORDS


class NewsFetcher:
    def __init__(self):
        self.api_key = TIANAPI_KEY
        self.host = TIANAPI_HOST

    # ---- 主入口 ----

    def fetch_all_news(self) -> Dict[str, List[Dict[str, Any]]]:
        # 从所有已开通端点获取文章
        raw = []
        for name, (endpoint, num) in ACTIVE_ENDPOINTS.items():
            try:
                articles = self._call_tianapi(endpoint, num=num)
                raw.extend(articles)
            except Exception as e:
                print(f"获取 {name} 失败: {e}")

        if not raw:
            return self._all_mock()

        # 去重
        seen = set()
        unique = []
        for a in raw:
            if a["id"] not in seen:
                seen.add(a["id"])
                unique.append(a)

        # 分配到 10 个分类
        result = {cat: [] for cat in SHOW_CATEGORIES}
        uncategorized = []

        for article in unique:
            cat = self._classify(article)
            if cat:
                article["category"] = cat
                result[cat].append(article)
            else:
                uncategorized.append(article)

        # 未分类的轮流填入 头条/国内/国际
        for i, article in enumerate(uncategorized):
            cat = ["头条", "国内", "国际"][i % 3]
            article["category"] = cat
            result[cat].append(article)

        return result

    def search_news(self, query: str) -> List[Dict[str, Any]]:
        try:
            all_articles = []
            for name, (endpoint, num) in ACTIVE_ENDPOINTS.items():
                articles = self._call_tianapi(endpoint, num=20, word=query)
                all_articles.extend(articles)
            if all_articles:
                for a in all_articles:
                    a["category"] = "搜索"
                return all_articles[:20]
        except Exception as e:
            print(f"搜索失败: {e}")
        return self._mock_search(query)

    # ---- 分类逻辑 ----

    def _classify(self, article: Dict) -> str:
        source = article.get("source", "")
        title = article.get("title", "")

        # 1. source 精确匹配（如"科技新闻"→"科技"）
        for src_keyword, cat in SOURCE_CATEGORY_MAP.items():
            if src_keyword in source:
                return cat

        # 2. 标题关键词匹配
        combined = title + source
        for cat, keywords in CATEGORY_KEYWORDS.items():
            for kw in keywords:
                if kw in combined:
                    return cat

        return ""  # 未匹配

    # ---- 天行 API (HTTPS POST) ----

    def _call_tianapi(self, endpoint: str, num: int = 10, word: str = "") -> List[Dict[str, Any]]:
        if self.api_key == "YOUR_TIANAPI_KEY":
            return []

        params = {"key": self.api_key, "num": str(num)}
        if word:
            params["word"] = word

        body = urllib.parse.urlencode(params)
        headers = {"Content-type": "application/x-www-form-urlencoded"}

        try:
            conn = http.client.HTTPSConnection(self.host, timeout=10)
            conn.request("POST", endpoint, body, headers)
            resp = conn.getresponse()
            data = json.loads(resp.read().decode("utf-8"))
            conn.close()

            if data.get("code") != 200:
                print(f"天行API 错误 [{endpoint}]: {data.get('msg')}")
                return []
            return self._parse_result(data)
        except Exception as e:
            print(f"天行API 请求失败 [{endpoint}]: {e}")
            return []

    def _parse_result(self, data: Dict) -> List[Dict[str, Any]]:
        result = data.get("result", {})
        # 不同端点用不同键：generalnews→list, guonei/world→newslist
        items = result.get("list", []) or result.get("newslist", [])

        articles = []
        for item in items:
            articles.append({
                "id": item.get("id", "") or hashlib.md5(
                    (item.get("url", "") or item.get("title", "")).encode()
                ).hexdigest()[:16],
                "title": item.get("title", ""),
                "description": item.get("description", ""),
                "content": item.get("description", ""),
                "source": item.get("source", "未知来源"),
                "imageUrl": item.get("picUrl", ""),
                "publishedAt": self._parse_ctime(item.get("ctime", "")),
                "url": item.get("url", "")
            })
        return articles

    def _parse_ctime(self, ctime: str) -> int:
        if not ctime:
            return int(datetime.now().timestamp() * 1000)
        for fmt in ["%Y-%m-%d %H:%M:%S", "%Y-%m-%d %H:%M",
                     "%Y-%m-%dT%H:%M:%S", "%Y-%m-%dT%H:%M:%SZ"]:
            try:
                return int(datetime.strptime(ctime, fmt).timestamp() * 1000)
            except ValueError:
                continue
        return int(datetime.now().timestamp() * 1000)

    # ---- 模拟降级 ----

    def _all_mock(self) -> Dict[str, List[Dict[str, Any]]]:
        return {cat: self._generate_mock(cat, 8) for cat in SHOW_CATEGORIES}

    def _generate_mock(self, category: str, count: int = 8) -> List[Dict[str, Any]]:
        sources = ["新华社", "人民日报", "央视新闻", "腾讯新闻", "网易新闻", "新浪新闻"]
        titles = {
            "头条": ["重大突破：科学家发现新型材料", "国家发布最新政策影响深远", "国际局势新变化多方关注"],
            "国内": ["国内经济持续向好发展", "各地推进基础设施建设", "教育改革新举措出台"],
            "国际": ["国际会议在多国举行", "全球气候变化应对措施", "国际贸易合作新进展"],
            "财经": ["股市今日震荡调整", "货币政策保持稳健", "消费市场持续回暖"],
            "科技": ["人工智能技术新突破", "5G应用场景不断拓展", "量子计算研究进展"],
            "体育": ["重要体育赛事圆满落幕", "运动员创下新纪录", "体育产业发展迅速"],
            "娱乐": ["最新电影票房创纪录", "文艺作品展现时代风貌", "文化产业创新发展"],
            "健康": ["健康生活方式推广", "医疗技术进步明显", "公共卫生体系完善"],
            "教育": ["教育公平持续推进", "教学质量不断提升", "职业教育改革深化"],
            "军事": ["国防建设稳步推进", "军事训练成效显著", "武器装备升级换代"],
        }
        news = []
        base = int(datetime.now().timestamp() * 1000)
        for i in range(count):
            t = random.choice(titles.get(category, titles["头条"]))
            news.append({
                "id": f"mock_{category}_{i}",
                "title": t,
                "description": f"关于「{t}」的详细报道。",
                "content": f"详细内容：{t}。",
                "source": random.choice(sources),
                "category": category,
                "imageUrl": f"https://picsum.photos/400/300?random={category}{i}",
                "publishedAt": base - i * 7200000,
                "url": f"https://example.com/{category}/news{i}.html"
            })
        return news

    def _mock_search(self, query: str) -> List[Dict[str, Any]]:
        all_news = []
        for cat in SHOW_CATEGORIES:
            all_news.extend(self._generate_mock(cat, 5))
        return [n for n in all_news if query.lower() in n["title"].lower()][:20]


# ---- Kotlin 调用入口 ----

def fetch_all_news() -> str:
    return json.dumps(NewsFetcher().fetch_all_news(), ensure_ascii=False)


def search_news(query: str) -> str:
    articles = NewsFetcher().search_news(query)
    return json.dumps({"articles": articles}, ensure_ascii=False)
