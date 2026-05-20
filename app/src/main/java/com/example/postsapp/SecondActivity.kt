package com.example.postsapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.TextView
import androidx.appcompat.widget.Toolbar

class SecondActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        // Получение данных из Intent
        val postId = intent.getIntExtra("POST_ID", 0)
        val postTitle = intent.getStringExtra("POST_TITLE") ?: ""
        val postBody = intent.getStringExtra("POST_BODY") ?: ""

        // Нахождение TextView
        val textPostId = findViewById<TextView>(R.id.textDetailId)
        val textPostTitle = findViewById<TextView>(R.id.textDetailTitle)
        val textPostBody = findViewById<TextView>(R.id.textDetailBody)

        // Установка данных
        textPostId.text = "ID: $postId"
        textPostTitle.text = postTitle
        textPostBody.text = postBody

        // Toolbar сверху
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Пост №$postId"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    // Возврат на главный экран
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}