<p align="center">
  МИНИСТЕРСТВО НАУКИ И ВЫСШЕГО ОБРАЗОВАНИЯ РОССИЙСКОЙ ФЕДЕРАЦИИ ФЕДЕРАЛЬНОЕ<br>
  ГОСУДАРСТВЕННОЕ БЮДЖЕТНОЕ ОБРАЗОВАТЕЛЬНОЕ УЧРЕЖДЕНИЕ ВЫСШЕГО ОБРАЗОВАНИЯ<br>
  «САХАЛИНСКИЙ ГОСУДАРСТВЕННЫЙ УНИВЕРСИТЕТ»
</p>

<br><br><br>

<p align="center">
  Институт естественных наук и техносферной безопасности<br>
  Кафедра информатики<br>
  Подковыров Алексей Игоревич
</p>

<br><br><br>

<p align="center">
  Лабораторная работа №13<br>
  «Создание простого API клиента. Запрос списка постов с jsonplaceholder.typicode.com».<br>
  01.03.02 Прикладная математика и информатика
</p>

<br><br><br><br><br><br><br><br><br><br>

<p align="right">
  Научный руководитель<br>
  Соболев Евгений Игоревич
</p>

<br><br><br><br>

<p align="center">
  г. Южно-Сахалинск<br>
  2026 г.
</p>

---

## Цель работы

Научиться выполнять сетевые запросы в Android-приложении с использованием библиотеки Retrofit и корутин, обрабатывать ответы сервера, парсить JSON-данные и отображать их в RecyclerView.

---

## Листинг класса данных `Post.kt`

```kotlin
package com.example.postsapp.models

data class Post(
    val id: Int,
    val title: String,
    val body: String
)
```

---

## Листинг интерфейса `ApiService.kt`

```kotlin
package com.example.postsapp.api

import com.example.postsapp.models.Post
import retrofit2.http.GET

interface ApiService {
    @GET("posts")
    suspend fun getPosts(): List<Post>
}
```

---

## Листинг объекта `RetrofitClient.kt`

```kotlin
package com.example.postsapp.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: ApiService = retrofit.create(ApiService::class.java)
}
```

---

## Листинг класса `PostsRepository.kt`

```kotlin
package com.example.postsapp.repositories

import com.example.postsapp.api.RetrofitClient
import com.example.postsapp.models.Post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PostsRepository {
    private val apiService = RetrofitClient.apiService

    suspend fun getPosts(): List<Post> = withContext(Dispatchers.IO) {
        apiService.getPosts()
    }
}
```

---

## Листинг файла `PostsViewModel.kt`

```kotlin
package com.example.postsapp.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.postsapp.models.Post
import com.example.postsapp.repositories.PostsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PostsUiState {
    object Loading : PostsUiState()
    data class Success(val posts: List<Post>) : PostsUiState()
    data class Error(val message: String) : PostsUiState()
}

class PostsViewModel : ViewModel() {
    private val repository = PostsRepository()

    private val _uiState = MutableStateFlow<PostsUiState>(PostsUiState.Loading)
    val uiState: StateFlow<PostsUiState> = _uiState.asStateFlow()

    init {
        loadPosts()
    }

    fun loadPosts() {
        viewModelScope.launch {
            _uiState.value = PostsUiState.Loading
            try {
                val posts = repository.getPosts()
                _uiState.value = PostsUiState.Success(posts)
            } catch (e: Exception) {
                _uiState.value = PostsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
```

---

## Листинг класса `PostsAdapter.kt`

```kotlin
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
```

---

## Листинг файла `MainActivity.kt`

```kotlin
package com.example.postsapp

import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.postsapp.adapters.PostsAdapter
import com.example.postsapp.viewmodels.PostsUiState
import com.example.postsapp.viewmodels.PostsViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val viewModel: PostsViewModel by viewModels()
    private lateinit var adapter: PostsAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var textError: TextView
    private lateinit var buttonRefresh: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recyclerViewPosts)
        progressBar = findViewById(R.id.progressBar)
        textError = findViewById(R.id.textError)
        buttonRefresh = findViewById(R.id.buttonRefresh)

        setupRecyclerView()
        observeUiState()

        buttonRefresh.setOnClickListener {
            viewModel.loadPosts()
        }
    }

    private fun setupRecyclerView() {
        adapter = PostsAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is PostsUiState.Loading -> showLoading()
                        is PostsUiState.Success -> showPosts(state.posts)
                        is PostsUiState.Error -> showError(state.message)
                    }
                }
            }
        }
    }

    private fun showLoading() {
        recyclerView.visibility = android.view.View.GONE
        progressBar.visibility = android.view.View.VISIBLE
        textError.visibility = android.view.View.GONE
    }

    private fun showPosts(posts: List<com.example.postsapp.models.Post>) {
        recyclerView.visibility = android.view.View.VISIBLE
        progressBar.visibility = android.view.View.GONE
        textError.visibility = android.view.View.GONE
        adapter.submitList(posts)
    }

    private fun showError(message: String) {
        recyclerView.visibility = android.view.View.GONE
        progressBar.visibility = android.view.View.GONE
        textError.visibility = android.view.View.VISIBLE
        textError.text = "Ошибка: $message"
    }
}
```

---

## Листинг файла `activity_main.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <Button
        android:id="@+id/buttonRefresh"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Обновить"/>

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent">

        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/recyclerViewPosts"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:visibility="gone"/>

        <ProgressBar
            android:id="@+id/progressBar"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:visibility="gone"/>

        <TextView
            android:id="@+id/textError"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:text="Ошибка загрузки"
            android:visibility="gone"/>

    </FrameLayout>

</LinearLayout>
```

---

## Листинг файла `item_post.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    app:cardCornerRadius="8dp"
    app:cardElevation="4dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="16dp">

        <TextView
            android:id="@+id/textPostId"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="ID: "
            android:textStyle="bold"
            android:textSize="14sp"/>

        <TextView
            android:id="@+id/textPostTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Title"
            android:textSize="18sp"
            android:textStyle="bold"
            android:layout_marginTop="4dp"/>

        <TextView
            android:id="@+id/textPostBody"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Body"
            android:textSize="14sp"
            android:layout_marginTop="8dp"/>

    </LinearLayout>
</androidx.cardview.widget.CardView>
```

---

## Индивидуальное задание №1 - листинг файла `SecondActivity.kt`

```kotlin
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
```

---

## Индивидуальное задание №1 - листинг файла `activity_second.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <androidx.appcompat.widget.Toolbar
        android:id="@+id/toolbar"
        android:layout_width="match_parent"
        android:layout_height="?attr/actionBarSize"
        android:background="?attr/colorPrimary"
        android:theme="@style/ThemeOverlay.AppCompat.Dark.ActionBar"
        app:popupTheme="@style/ThemeOverlay.AppCompat.Light" />

    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:padding="16dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical">

            <TextView
                android:id="@+id/textDetailId"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="ID: "
                android:textStyle="bold"
                android:textSize="16sp"
                android:layout_marginBottom="8dp"/>

            <View
                android:layout_width="match_parent"
                android:layout_height="1dp"
                android:background="@android:color/darker_gray"
                android:layout_marginBottom="16dp"/>

            <TextView
                android:id="@+id/textDetailTitle"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Title"
                android:textSize="22sp"
                android:textStyle="bold"
                android:layout_marginBottom="16dp"/>

            <TextView
                android:id="@+id/textDetailBody"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="Body"
                android:textSize="16sp"
                android:lineSpacingExtra="4dp"/>

        </LinearLayout>

    </ScrollView>

</LinearLayout>
```

---

## Скриншоты приложения

### Главный экран в состоянии загрузки

![Состояние загрузки](<Снимок экрана 2026-05-19 234958.png>)

### Главный экран в состоянии успеха (список постов)

![Список успеха](<Снимок экрана 2026-05-19 235216.png>)

### Главный экран в состоянии ошибки

![Состояние ошибки](<Снимок экрана 2026-05-19 235300.png>)

### Индивидуальное задание №1 - детальный экран поста

![Детали поста](<Снимок экрана 2026-05-19 235539.png>)

---

## Ответы на контрольные вопросы

**1. Для чего используется библиотека Retrofit? Какие аннотации вы знаете?**

Библиотека Retrofit используется для выполнения HTTP-запросов к REST API и автоматического преобразования JSON-ответов в Kotlin-объекты.

Retrofit позволяет:

* Декларативно описывать HTTP-запросы с помощью аннотаций

* Автоматически парсить JSON-ответы в Kotlin-объекты (через конвертеры, например Gson)

* Обрабатывать асинхронные запросы с поддержкой корутин

Основные аннотации библиотеки Retrofit:

|Аннотация      |Назначение                          |
|---------------|------------------------------------|
|`@GET`         |Получение данных                    |
|`@POST`        |Cоздание данных                     |
|`@PUT`/`@PATCH`|Обновление данных (полное/частичное)|
|`@DELETE`      |Удаление данных                     |
|`@Query`       |Параметры запроса                   |
|`@Header`      |Заголовки запроса                   |
|`@Body`        |Тело запроса                        |
|`@Path`        |Динамическая часть URL              |

*Пример из интерфейса `ApiService`:*

```kotlin
interface ApiService {
    @GET("posts") // GET-запрос для получения постов
    suspend fun getPosts(): List<Post>
}
```

<br>

---

**2. Почему сетевые запросы нельзя выполнять в главном потоке?**

Главный поток (UI-поток) отвечает за отрисовку интерфейса и обработку пользовательских событий (нажатия, скролл).

Если же выполнять сетевой запрос в главном потоке, происходит следующее:

* Приложение перестает реагировать на касания, то есть "зависает" на время ожидания ответа сервера, в свою очередь сетевой запрос может длиться несколько секунд

* Система выбрасывает исключение `NetworkOnMainThreadException` при попытке выполнить сетевой запрос в главном потоке

* Если главный поток заблокирован более 5 секунд, Android показывает диалог "Приложение не отвечает" и закрывает приложение

Таким образом, сетевые операции необходимо выполнять в фоновом потоке с помощью корутин (`Dispatchers.IO`).

*Пример из класса `PostsRepository`:*

```kotlin
suspend fun getPosts(): List<Post> = withContext(Dispatchers.IO) {
    apiService.getPosts()  // Выполняется в фоновом потоке
}
```

<br>

---

**3. Что такое `suspend` функция и как она работает с корутинами?**

`suspend` функция - это функция, которая может быть приостановлена и возобновлена позже без блокировки потока.

Особенности работы `suspend` функции с корутинами:

* Вызвать suspend функцию можно только внутри другой suspend функции или внутри корутины (например, `launch {}`) 

* В отличие от обычной блокировки потока, `suspend` функция освобождает поток для других задач

* После завершения асинхронной операции выполнение продолжается с того же места

*Пример из интерфейса `ApiService` и VievModel `PostViewModel`:*

```kotlin
// suspend функция в ApiService
interface ApiService {
    @GET("posts")
    suspend fun getPosts(): List<Post>
}

// Вызов из корутины в PostViewModel
viewModelScope.launch {  // Запуск корутины
    val posts = repository.getPosts()  // Вызов suspend функции
    _uiState.value = PostsUiState.Success(posts) // Обновление UI после получения данных
}
```

<br>

---

**4. Для чего нужен `Dispatchers.IO?`**

`Dispatchers.IO` — это планировщик (диспетчер) корутин, предназначенный для выполнения операций ввода-вывода.

Используется для следующих операций:

* Сетевые запросы - Retrofit, OkHttp

* Работа с БД - Room, SQLite

* Работа с файлами - чтение/запись в файловую систему

*Пример из класса `PostsRepository`:*

```kotlin
suspend fun getPosts(): List<Post> = withContext(Dispatchers.IO) {
    apiService.getPosts()  // Сетевой запрос в фоновом IO-потоке
}
```

Особенности `Dispatchers.IO`:

* Использует большой пул потоков (по умолчанию до 64 потоков), который оптимизирован для блокирующих операций ввода-вывода

* Предназначен для задач, которые могут долго ожидать внешний ресурс

* Потоки переиспользуются, что экономит ресурсы

* Не должен использоваться для обновления UI (для этого есть `Dispatchers.Main`)

<br>

---

**5. Как обрабатывать ошибки при сетевых запросах?**

Ошибки при сетевых запросах можно обрабатывать следующими способами:

1. Использование конструкции `try-catch` в корутине *(пример из файла `PostViewModel.kt`)*:

    ```kotlin
    viewModelScope.launch {
        _uiState.value = PostsUiState.Loading
        try {
            val posts = repository.getPosts()
            _uiState.value = PostsUiState.Success(posts)
        } catch (e: Exception) {
            // Блок для перехвата исключений
            _uiState.value = PostsUiState.Error(e.message ?: "Unknown error")
        }
    }
    ```

2. Использование Result-обёртки:

    ```kotlin
    // Возвращает либо успех, либо ошибку
    sealed class Result<out T> {
        data class Success<T>(val data: T) : Result<T>()
        data class Error(val exception: Exception) : Result<Nothing>()
        object Loading : Result<Nothing>()
    }
    ```

3. Использование логирования для отладки:

    ```kotlin
    Log.e("API_ERROR", "Ошибка загрузки: ${e.message}", e)
    ```

<br>

---

**6. Что такое JSONPlaceholder и для чего он используется?**

JSONPlaceholder - это бесплатный тестовый REST API для прототипирования и тестирования приложений.

Характеристики JSONPlaceholder:

* URL: https://jsonplaceholder.typicode.com/

* Предоставляет фейковые данные в формате JSON

* Поддерживает все основные HTTP-методы

JSONPlaceholder содержит следующие ресурсы:

|Ресурс     |Описание                                   |
|-----------|-------------------------------------------|
|`/posts`   |100 постов с полями userId, id, title, body|
|`/comments`|500 комментариев                           |
|`/albums`  |100 альбомов                               |
|`/photos`  |5000 фотографий                            |
|`/todos`   |200 задач                                  |
|`/users`   |10 пользователей                           |

*Пример запроса:*

```
GET https://jsonplaceholder.typicode.com/posts/1
```

*Ответ:*

```json
{
  "userId": 1,
  "id": 1,
  "title": "sunt aut facere repellat provident occaecati excepturi optio reprehenderit",
  "body": "quia et suscipit\nsuscipit recusandae consequuntur expedita et cum\nreprehenderit molestiae ut ut quas totam\nnostrum rerum est autem sunt rem eveniet architecto"
}
```

Таким образом, JSONPlaceholder используется для обучения работе с Retrofit, тестирования архитектуры приложения и отладки сетевых запросов без необходимости поднимать собственный сервер.

---

## Вывод

В ходе выполнения лабораторной работы №13 изучил основы создания сетевого клиента в Android с использованием библиотеки Retrofit и корутин.

Выполняя задание, создал модель данных `Post`, API-интерфейс `ApiService` с методом для получения списка постов, а также объект `RetrofitClient` для настройки HTTP-клиента с тестовым REST API JSONPlaceholder, предоставляющим фейковые данные для прототипирования и тестирования приложения. В классе `PostsRepository` реализовал выполнение сетевых запросов с переключением на поток `Dispatchers.IO`, а в `PostsViewModel` использовал `StateFlow` и sealed класс `PostsUiState` для управления состоянием интерфейса (загрузка, успех, ошибка).

В файле `MainActivity.kt` настроил RecyclerView с адаптером `PostsAdapter` и реализовал подписку на изменения состояния ViewModel с помощью `lifecycleScope` и `repeatOnLifecycle`. При успешной загрузке данные отображаются в виде карточек с ID, заголовком и текстом поста, при ошибке выводится соответствующее сообщение.

Кроме того, выполнено индивидуальное задание №1 - добавлен детальный экран каждого поста. При клике на элемент списка открывается `SecondActivity`, куда через Intent передаются ID, заголовок и содержимое поста для полного просмотра.

Результат работы *успешно* протестирован на эмуляторе - список постов загружается и отображается корректно, детальный экран открывается и показывает полную информацию, ошибки сети обрабатываются и выводятся на экран.