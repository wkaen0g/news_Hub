package com.example.myapplication.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.NewsDetailActivity
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.databinding.FragmentNewsBinding
import com.example.myapplication.ui.adapter.NewsAdapter
import com.example.myapplication.ui.viewmodel.BookmarkViewModel
import com.example.myapplication.ui.viewmodel.NewsViewModel

class NewsFragment : Fragment() {

    private var _binding: FragmentNewsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: NewsAdapter
    private var category: String? = null

    // 使用 Activity 级别的 ViewModel 共享数据
    private val newsViewModel: NewsViewModel by viewModels(ownerProducer = { requireActivity() })
    private val bookmarkViewModel: BookmarkViewModel by viewModels(ownerProducer = { requireActivity() })

    companion object {
        private const val ARG_CATEGORY = "category"

        fun newInstance(category: String): NewsFragment {
            val fragment = NewsFragment()
            val args = Bundle()
            args.putString(ARG_CATEGORY, category)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        category = arguments?.getString(ARG_CATEGORY)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNewsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = NewsAdapter(emptyList()) { article ->
            val intent = Intent(context, NewsDetailActivity::class.java).apply {
                putExtra("article_id", article.id)
            }
            startActivity(intent)
        }

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@NewsFragment.adapter
        }

        // 左滑收藏、右滑分享
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val article = adapter.getItemAt(position)
                when (direction) {
                    ItemTouchHelper.LEFT -> bookmarkViewModel.addBookmark(article.id)
                    ItemTouchHelper.RIGHT -> {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${article.title}\n${article.url}")
                        }
                        startActivity(Intent.createChooser(shareIntent, "分享到"))
                    }
                }
                adapter.notifyItemChanged(position)
            }
        })
        itemTouchHelper.attachToRecyclerView(binding.recyclerView)

        // 观察分类新闻数据
        category?.let { cat ->
            newsViewModel.getArticlesByCategory(cat).observe(viewLifecycleOwner) { articles ->
                updateNews(articles)
            }
        }
    }

    fun updateNews(newsList: List<ArticleEntity>) {
        if (isAdded) {
            binding.emptyView.visibility = if (newsList.isEmpty()) View.VISIBLE else View.GONE
            binding.recyclerView.visibility = if (newsList.isEmpty()) View.GONE else View.VISIBLE
            adapter.updateData(newsList)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
