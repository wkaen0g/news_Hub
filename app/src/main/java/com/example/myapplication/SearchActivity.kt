package com.example.myapplication

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.databinding.ActivitySearchBinding
import com.example.myapplication.ui.adapter.NewsAdapter
import com.example.myapplication.ui.viewmodel.SearchViewModel

class SearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchBinding
    private val searchViewModel by lazy { SearchViewModel(application) }
    private lateinit var adapter: NewsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""

        setupSearchView()
        setupResultsList()
        observeSearchResults()
        observeSearchHistory()
    }

    private fun setupSearchView() {
        binding.searchView.apply {
            requestFocus()
            setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean {
                    query?.let {
                        searchViewModel.saveSearchHistory(it)
                        searchViewModel.search(it)
                    }
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    newText?.let { searchViewModel.search(it) }
                    return true
                }
            })
        }
    }

    private fun setupResultsList() {
        adapter = NewsAdapter(emptyList()) { article ->
            val intent = android.content.Intent(this, NewsDetailActivity::class.java).apply {
                putExtra("article_id", article.id)
            }
            startActivity(intent)
        }
        binding.resultsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@SearchActivity)
            adapter = this@SearchActivity.adapter
        }
    }

    private fun observeSearchResults() {
        searchViewModel.searchResults.observe(this) { results ->
            adapter.updateData(results)
            binding.emptyView.visibility = if (results.isEmpty()) View.VISIBLE else View.GONE
            binding.resultsRecyclerView.visibility = if (results.isEmpty()) View.GONE else View.VISIBLE
        }
        searchViewModel.isSearching.observe(this) { searching ->
            binding.searchProgress.visibility = if (searching) View.VISIBLE else View.GONE
        }
    }

    private fun observeSearchHistory() {
        searchViewModel.searchHistory.observe(this) { history ->
            binding.historyChipGroup.removeAllViews()
            history.forEach { entry ->
                val chip = com.google.android.material.chip.Chip(this).apply {
                    text = entry.query
                    isCloseIconVisible = false
                    setOnClickListener {
                        binding.searchView.setQuery(entry.query, true)
                    }
                }
                binding.historyChipGroup.addView(chip)
            }
            binding.historySection.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
            binding.clearHistoryButton.setOnClickListener {
                searchViewModel.clearHistory()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
