package com.example.postsapp.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.postsapp.R
import com.example.postsapp.SecondActivity
import com.example.postsapp.models.Post

class PostsAdapter : RecyclerView.Adapter<PostsAdapter.PostViewHolder>() {

    private var posts = emptyList<Post>()

    fun submitList(newPosts: List<Post>) {
        posts = newPosts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_post, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        holder.bind(posts[position])
    }

    override fun getItemCount() = posts.size

    inner class PostViewHolder(itemView: android.view.View) :
        RecyclerView.ViewHolder(itemView) {

        private val textPostId = itemView.findViewById<android.widget.TextView>(R.id.textPostId)
        private val textPostTitle = itemView.findViewById<android.widget.TextView>(R.id.textPostTitle)
        private val textPostBody = itemView.findViewById<android.widget.TextView>(R.id.textPostBody)

        fun bind(post: Post) {
            textPostId.text = "ID: ${post.id}"
            textPostTitle.text = post.title
            textPostBody.text = post.body

            // Обработчик клика по карточке
            itemView.setOnClickListener {
                val context = itemView.context
                val intent = Intent(context, SecondActivity::class.java).apply {
                    putExtra("POST_ID", post.id)
                    putExtra("POST_TITLE", post.title)
                    putExtra("POST_BODY", post.body)
                }
                context.startActivity(intent)
            }
        }
    }
}