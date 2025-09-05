package com.ilyavorontsov.lab25

import android.content.Context
import android.content.res.ColorStateList
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.method.LinkMovementMethod
import android.text.style.ForegroundColorSpan
import android.text.style.URLSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class DbHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
    companion object {
        const val DB_NAME = "books.db"
        const val DB_VERSION = 1
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS books(" +
                "id INTEGER PRIMARY KEY, " +
                "title TEXT, " +
                "authors TEXT, " +
                "isRead INTEGER DEFAULT 0)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
// Апгрейд базы, если требуется
    }
}

data class Book(
    val id: Int,
    val title: String,
    val authors: String,
    val isRead: Int,
)

class BooksHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    var ivBook: ImageView
    var tvBookTitle: TextView
    var tvBookAuthors: TextView

    init {
        ivBook = itemView.findViewById(R.id.ivBook)
        tvBookTitle = itemView.findViewById(R.id.tvBookTitle)
        tvBookAuthors = itemView.findViewById(R.id.tvBookAuthors)
    }
}

class OldBooksAdapter(val repos: MutableList<Book>) : RecyclerView.Adapter<BooksHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BooksHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.book_list_item, parent, false)

        val holder = BooksHolder(view)
        return holder
    }

    override fun onBindViewHolder(holder: BooksHolder, position: Int) {

        holder.ivBook.imageTintList = ColorStateList.valueOf(holder.ivBook.context.getColor(R.color.green))
        holder.tvBookTitle.text = repos[position].title
        holder.tvBookAuthors.text = repos[position].authors
    }

    override fun getItemCount(): Int {
        return repos.filter { it.isRead == 1 }.size
    }
}

class NewBooksAdapter(val repos: MutableList<Book>) : RecyclerView.Adapter<BooksHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BooksHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.book_list_item, parent, false)

        val holder = BooksHolder(view)
        return holder
    }

    override fun onBindViewHolder(holder: BooksHolder, position: Int) {

        holder.ivBook.imageTintList = ColorStateList.valueOf(holder.ivBook.context.getColor(R.color.grey))
        holder.tvBookTitle.text = repos[position].title
        holder.tvBookAuthors.text = repos[position].authors
    }

    override fun getItemCount(): Int {
        return repos.filter { it.isRead == 0 }.size
    }
}

class MainActivity : AppCompatActivity() {

    val books = mutableListOf<Book>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val helper = DbHelper(this)
        val db = helper.writableDatabase

        val c = db.query("books", arrayOf("id", "title", "authors", "isRead"), null, null, null, null, null)
        while (c.moveToNext()) {
            val book = Book(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3))
            books.add(book)
        }
        c.close()

        val oldBooksAdapter = OldBooksAdapter(books)
        val newBooksAdapter = NewBooksAdapter(books)

        val oldBooksList = findViewById<RecyclerView>(R.id.rvOldBooks)
        val newBooksList = findViewById<RecyclerView>(R.id.rvNewBooks)


        oldBooksList.adapter = oldBooksAdapter
        newBooksList.adapter = newBooksAdapter

        oldBooksList.layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.VERTICAL, false)
        newBooksList.layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.VERTICAL, false)
    }
}