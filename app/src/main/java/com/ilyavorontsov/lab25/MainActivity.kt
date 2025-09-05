package com.ilyavorontsov.lab25

import android.content.ContentValues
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
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Adapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.RecyclerView.NO_POSITION
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlin.text.get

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

    fun addBook(title: String, authors: String): Int {
        val db = this.writableDatabase

        val cv = ContentValues()
        cv.put("title", title)
        cv.put("authors", authors)
        cv.put("isRead", 0)
        val rowID = db.insert("books", null, cv)
        return rowID.toInt()
    }

    fun updateBook(book: Book) {
        val db = this.writableDatabase

        db.execSQL("UPDATE books SET title=?, authors=?, isRead=? WHERE id=?", arrayOf(book.title, book.authors, book.isRead.toString(), book.id.toString()))
    }

    fun deleteBook(id: Int) {
        val db = this.writableDatabase

        db.execSQL("DELETE FROM books WHERE id=?", arrayOf(id.toString()))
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

class BooksAdapter(val repos: MutableList<Book>) : RecyclerView.Adapter<BooksHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BooksHolder {
        val inflater = LayoutInflater.from(parent.context)
        val view = inflater.inflate(R.layout.book_list_item, parent, false)

        val holder = BooksHolder(view)

        view.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != NO_POSITION) {
                onItemClickListener?.invoke(pos)
            }
        }

        return holder
    }

    override fun onBindViewHolder(holder: BooksHolder, position: Int) {

        if (repos[position].isRead == 1) {
            holder.ivBook.imageTintList = ColorStateList.valueOf(holder.ivBook.context.getColor(R.color.green))
        } else {
            holder.ivBook.imageTintList = ColorStateList.valueOf(holder.ivBook.context.getColor(R.color.grey))
        }
        holder.tvBookTitle.text = repos[position].title
        holder.tvBookAuthors.text = repos[position].authors
    }

    override fun getItemCount(): Int {
        return repos.size
    }

    private var onItemClickListener: ((Int) -> Unit)? = null
    fun setOnItemClickListener(f: (Int) -> Unit) {
        onItemClickListener = f
    }
}

class MainActivity : AppCompatActivity() {

    val oldBooks = mutableListOf<Book>()
    val newBooks = mutableListOf<Book>()

    lateinit var dbHelper: DbHelper
    lateinit var oldBooksAdapter: BooksAdapter
    lateinit var newBooksAdapter: BooksAdapter

    private fun createSwipeCallback(list: MutableList<Book>, adapter: RecyclerView.Adapter<BooksHolder>): ItemTouchHelper {
        return ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0,
            ItemTouchHelper.LEFT + ItemTouchHelper.RIGHT) {

            override fun onMove(recyclerView: RecyclerView,
                                viewHolder: RecyclerView.ViewHolder,
                                target: RecyclerView.ViewHolder): Boolean {
                return false
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.adapterPosition
                dbHelper.deleteBook(list[pos].id)
                list.removeAt(pos)
                adapter.notifyItemRemoved(pos)
            }
        })
    }

    private fun attachOnClickListener(list: MutableList<Book>, adapter: BooksAdapter) {
        adapter.setOnItemClickListener {
            val builder = AlertDialog.Builder(this)

            val view = LayoutInflater.from(this).inflate(R.layout.dialog_add_book, null)
            val etTitle = view.findViewById<EditText>(R.id.etTitle)
            val etAuthors = view.findViewById<EditText>(R.id.etAuthors)

            etTitle.setText(list[it].title)
            etAuthors.setText(list[it].authors)

            var changeStatusButtonText = "Прочитано"
            if (list[it].isRead == 1) {
                changeStatusButtonText = "Не прочитано"
            }

            builder
                .setView(view)
                .setNeutralButton(changeStatusButtonText) { dialog, _ ->
                    val updatedBook: Book
                    if (list[it].isRead == 1) {
                        updatedBook = Book(list[it].id, etTitle.text.toString(), etAuthors.text.toString(), 0)
                        oldBooksAdapter.notifyItemRemoved(it)
                        oldBooks.removeAt(it)
                        newBooks.add(updatedBook)
                        newBooksAdapter.notifyItemInserted(newBooks.size-1)
                    } else {
                        updatedBook = Book(list[it].id, etTitle.text.toString(), etAuthors.text.toString(), 1)
                        newBooksAdapter.notifyItemRemoved(it)
                        newBooks.removeAt(it)
                        oldBooks.add(updatedBook)
                        oldBooksAdapter.notifyItemInserted(oldBooks.size-1)

                    }
                    dbHelper.updateBook(updatedBook)
                    adapter.notifyItemChanged(it)
                }
                .setPositiveButton("Изменить") { dialog, _ ->
                    val updatedBook = Book(list[it].id, etTitle.text.toString(), etAuthors.text.toString(), list[it].isRead)
                    dbHelper.updateBook(updatedBook)
                    list[it] = updatedBook
                    adapter.notifyItemChanged(it)
                }
                .setNegativeButton("Отмена") { dialog, _ ->
                    dialog.cancel()
                }

            val dialog: AlertDialog = builder.create()
            dialog.show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = DbHelper(this)
        val db = dbHelper.writableDatabase

        val c = db.query("books", arrayOf("id", "title", "authors", "isRead"), null, null, null, null, null)
        while (c.moveToNext()) {
            val book = Book(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3))
            if (book.isRead == 1) {
                oldBooks.add(book)
            } else {
                newBooks.add(book)
            }
        }
        c.close()

        oldBooksAdapter = BooksAdapter(oldBooks)
        newBooksAdapter = BooksAdapter(newBooks)

        attachOnClickListener(oldBooks, oldBooksAdapter)
        attachOnClickListener(newBooks, newBooksAdapter)

        val oldBooksList = findViewById<RecyclerView>(R.id.rvOldBooks)
        val newBooksList = findViewById<RecyclerView>(R.id.rvNewBooks)

        oldBooksList.adapter = oldBooksAdapter
        newBooksList.adapter = newBooksAdapter

        val oldBooksSwipeHelper = createSwipeCallback(oldBooks, oldBooksAdapter)
        val newBooksSwipeHelper = createSwipeCallback(newBooks, newBooksAdapter)

        oldBooksSwipeHelper.attachToRecyclerView(oldBooksList)
        newBooksSwipeHelper.attachToRecyclerView(newBooksList)

        oldBooksList.layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.VERTICAL, false)
        newBooksList.layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.VERTICAL, false)

        val btnAddBook = findViewById<FloatingActionButton>(R.id.btnAddBook)

        btnAddBook.setOnClickListener {
            val builder = AlertDialog.Builder(it.context)

            val view = LayoutInflater.from(it.context).inflate(R.layout.dialog_add_book, null)
            val etTitle = view.findViewById<EditText>(R.id.etTitle)
            val etAuthors = view.findViewById<EditText>(R.id.etAuthors)

            builder
                .setView(view)
                .setPositiveButton("Добавить") { dialog, which ->
                    val id = dbHelper.addBook(etTitle.text.toString(), etAuthors.text.toString())
                    newBooks.add(Book(id, etTitle.text.toString(), etAuthors.text.toString(), 0))
                    newBooksAdapter.notifyItemInserted(newBooks.size - 1)
                }
                .setNegativeButton("Отмена") { dialog, which ->
                    dialog.cancel()
                }

            val dialog: AlertDialog = builder.create()
            dialog.show()
        }
    }
}