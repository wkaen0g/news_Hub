package com.example.myapplication.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.bumptech.glide.request.RequestOptions
import com.example.myapplication.R
import com.example.myapplication.data.entity.ArticleEntity
import com.example.myapplication.databinding.ItemNewsBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NewsAdapter(
    private var newsList: List<ArticleEntity>,
    private val onItemClick: (ArticleEntity) -> Unit
) : RecyclerView.Adapter<NewsAdapter.NewsViewHolder>() {

    inner class NewsViewHolder(val binding: ItemNewsBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        val binding = ItemNewsBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NewsViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        val item = newsList[position]
        holder.binding.apply {
            titleTextView.text = item.title
            descriptionTextView.text = item.description
            sourceTextView.text = "${item.sourceName}  ${formatTime(item.publishedAt)}"

            Glide.with(root.context)
                .load(item.imageUrl)
                .apply(RequestOptions().centerCrop().error(R.drawable.placeholder_news))
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(newsImageView)

            root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun getItemCount(): Int = newsList.size

    fun updateData(newList: List<ArticleEntity>) {
        this.newsList = newList
        notifyDataSetChanged()
    }

    fun getItemAt(position: Int): ArticleEntity = newsList[position]

    private fun formatTime(timestamp: Long): String {
        val date = Date(timestamp)
        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        return sdf.format(date)
    }
}
