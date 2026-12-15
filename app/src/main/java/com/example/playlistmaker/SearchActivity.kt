package com.example.playlistmaker

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextWatcher
import android.widget.EditText
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.text.Editable
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import retrofit2.Call
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.Callback
import java.net.URLEncoder


class SearchActivity : AppCompatActivity() {

    private lateinit var inputEditText: EditText
    private lateinit var TittleSearch: MaterialToolbar
    private lateinit var clearHistiry: MaterialButton
    private lateinit var  mesBreakConnect : LinearLayout
    private lateinit var  mesBreakSearch: LinearLayout
    private lateinit var rvTrack :RecyclerView
    private lateinit var rvTrackHistory :RecyclerView
    private lateinit var  searchBlock: ConstraintLayout
    private lateinit var  historyBlock: LinearLayout
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var searchHistoryHelper: SearchHistory
    private var searchInput: String = AMOUNT_DEF
    private var isClickAllowed = true
    private val handler = Handler(Looper.getMainLooper())
    private val searchRunnable = Runnable {commonSearch()}
    private lateinit var progressBarBlock : ConstraintLayout
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PRODUCT_AMOUNT, searchInput)
    }

    companion object {
        const val PRODUCT_AMOUNT = "PRODUCT_AMOUNT"
        const val AMOUNT_DEF = ""
        const val HISTORY_TRACKS_KEY = "history_tracks"  // ключ для списка треков
        const val MAX_HISTORY_SIZE = 10  // максимум треков в истории
        private const val CLICK_DEBOUNCE_DELAY = 1000L //задержка на повторное нажатие списка
        private const val SEARCH_DEBOUNCE_DELAY = 2000L // задержка на ввод последнего символа с клавиатуры
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        // Вторым параметром мы передаём значение по умолчанию
        searchInput = savedInstanceState.getString(PRODUCT_AMOUNT, AMOUNT_DEF)
    }
    private var retrofit: Retrofit? = null
    private var tracksService: trackApi? = null
    private val tracks = ArrayList<Track>()
    private val adapter = TracksAdapter { selectedTrack ->
        if (clickDebounce()) {
            addTrackToHistory(selectedTrack) // Сохраняем только выбранный трек
            val mediaIntent = Intent(this, MediaActivity::class.java)
            mediaIntent.putExtra("TRACK_NAME", selectedTrack.trackName)
            mediaIntent.putExtra("TRACK_ARTIST_NAME", selectedTrack.artistName)
            mediaIntent.putExtra("TRACK_TIME", selectedTrack.trackTimeMillis)
            mediaIntent.putExtra("TRACK_ARTWORK_URL", selectedTrack.artworkUrl100)
            mediaIntent.putExtra("TRACK_YEAR", selectedTrack.releaseDate)
            mediaIntent.putExtra("TRACK_GENRE", selectedTrack.primaryGenreName)
            mediaIntent.putExtra("TRACK_COUNTRY", selectedTrack.country)
            mediaIntent.putExtra("TRACK_ALBUM", selectedTrack.collectionName)
            mediaIntent.putExtra("TRACK_PREVIEWURL", selectedTrack.previewUrl)
            startActivity(mediaIntent)
        }
    }
    private var tracksHistory = ArrayList<Track>()
    private lateinit var adapterHistoryList: TracksAdapter
    private fun loadHistoryFromPreferences() {
        val loadedList = searchHistoryHelper.loadHistory()
        tracksHistory.clear()
        tracksHistory.addAll(loadedList)
        adapterHistoryList.tracks = tracksHistory
        adapterHistoryList.refresh()
    }
    private fun addTrackToHistory(track: Track) {
        val updatedList = searchHistoryHelper.addTrack(tracksHistory, track)
        tracksHistory.clear()
        tracksHistory.addAll(updatedList)
        searchHistoryHelper.saveHistory(tracksHistory)
        adapterHistoryList.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.search)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val trackBaseUrl = getString(R.string.UrlSource)
        retrofit = Retrofit.Builder()
            .baseUrl(trackBaseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        tracksService = retrofit?.create(trackApi::class.java)

        TittleSearch = findViewById<MaterialToolbar>(R.id.TittleSearch)
        TittleSearch.setNavigationOnClickListener {
            finish()
        }

        rvTrack = findViewById<RecyclerView>(R.id.rvTrack)
        adapter.tracks = tracks
        rvTrack.adapter = adapter

        rvTrackHistory = findViewById<RecyclerView>(R.id.historyList)
        adapterHistoryList = TracksAdapter()
        adapterHistoryList.tracks = tracksHistory
        rvTrackHistory.adapter = adapterHistoryList

        adapterHistoryList.clickListener = { selectedTrack ->
            if (clickDebounce()) {
                val mediaIntent = Intent(this, MediaActivity::class.java)
                mediaIntent.putExtra("TRACK_NAME", selectedTrack.trackName)
                mediaIntent.putExtra("TRACK_ARTIST_NAME", selectedTrack.artistName)
                mediaIntent.putExtra("TRACK_TIME", selectedTrack.trackTimeMillis)
                mediaIntent.putExtra("TRACK_ARTWORK_URL", selectedTrack.artworkUrl100)
                mediaIntent.putExtra("TRACK_YEAR", selectedTrack.releaseDate)
                mediaIntent.putExtra("TRACK_GENRE", selectedTrack.primaryGenreName)
                mediaIntent.putExtra("TRACK_COUNTRY", selectedTrack.country)
                mediaIntent.putExtra("TRACK_ALBUM", selectedTrack.collectionName)
                mediaIntent.putExtra("TRACK_PREVIEWURL", selectedTrack.previewUrl)
                startActivity(mediaIntent)

                val updatedList = searchHistoryHelper.addTrack(tracksHistory, selectedTrack)
                tracksHistory.clear()
                tracksHistory.addAll(updatedList)
                searchHistoryHelper.saveHistory(tracksHistory)
                adapterHistoryList.refresh()
            }
        }

        sharedPreferences  = getSharedPreferences(HISTORY_TRACKS_KEY, MODE_PRIVATE)
        searchHistoryHelper = SearchHistory(sharedPreferences)

        loadHistoryFromPreferences()

        inputEditText = findViewById<EditText>(R.id.inputEditText)
        inputEditText.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableRight = inputEditText.compoundDrawables[2]
                if (drawableRight != null) {
                    val clickAreaStart =
                        inputEditText.right - drawableRight.bounds.width() - inputEditText.paddingRight
                    if (event.rawX >= clickAreaStart) {
                        inputEditText.setText("")
                        val keyboardOff = inputEditText.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        keyboardOff.hideSoftInputFromWindow(inputEditText.windowToken, 0)
                        tracks.clear()
                        adapter.notifyDataSetChanged()
                        rvTrack.visibility= View.GONE
                        showBlock(isTextEmpty = true, isInFocus = inputEditText.hasFocus(), waitResponse = false)
                        return@setOnTouchListener true
                    }
                }
            }
            false
        }

        mesBreakConnect = findViewById<LinearLayout>(R.id.BreakConnect)
        mesBreakSearch = findViewById<LinearLayout>(R.id.BreakSearch)
        val buttonUpdate = findViewById<MaterialButton>(R.id.Update)
        searchBlock = findViewById<ConstraintLayout>(R.id.searchBlock)
        historyBlock= findViewById<LinearLayout>(R.id.historyBlock)
        clearHistiry= findViewById<MaterialButton>(R.id.clearHistiry)
        progressBarBlock= findViewById<ConstraintLayout>(R.id.progressBarBlock)
        inputEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                commonSearch()
                true
            }
            false
        }
        buttonUpdate.setOnClickListener {
            commonSearch()
        }

         clearHistiry.setOnClickListener {
            tracksHistory.clear()
            adapterHistoryList.notifyDataSetChanged()
            searchHistoryHelper.saveHistory(emptyList())
            showBlock(isTextEmpty = true, isInFocus = inputEditText.hasFocus(), waitResponse = false)
         }

        val simpleTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchDebounce()
                searchInput = s.toString()
                showBlock(isTextEmpty = s.isNullOrEmpty(), isInFocus = inputEditText.hasFocus(), waitResponse = false)
                if (s.isNullOrEmpty()) {
                    inputEditText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.loupe, 0, 0, 0)
                } else {
                    inputEditText.setCompoundDrawablesWithIntrinsicBounds(R.drawable.loupe, 0, R.drawable.ic_menu_close_clear_cancel, 0)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        // логика по работе с введённым значением
        inputEditText.addTextChangedListener(simpleTextWatcher)
        inputEditText.setText(searchInput)

        inputEditText.setOnFocusChangeListener { view, hasFocus ->
            showBlock(isTextEmpty = inputEditText.text.isEmpty(), isInFocus = hasFocus, waitResponse = false)
        }
    }

    private fun commonSearch() {

        if (inputEditText.text.isNotEmpty() && tracksService != null) {
            handler.removeCallbacks(searchRunnable)
            showBlock(isTextEmpty = inputEditText.text.isEmpty(), isInFocus = inputEditText.hasFocus(), waitResponse = true)
            tracksService!!.findTrack(inputEditText.text.toString())
                .enqueue(object : Callback<TrackResponse> {
                    override fun onResponse(
                        call: Call<TrackResponse>,
                        response: Response<TrackResponse>
                    ) {
                        showBlock(isTextEmpty = inputEditText.text.isEmpty(), isInFocus = inputEditText.hasFocus(), waitResponse = false)
                        if (response.code() == 200) {
                            tracks.clear()
                            if (response.body()?.results?.isNotEmpty() == true) {
                                val results = response.body()?.results
                                if (results != null) {
                                    tracks.addAll(results)
                                }
                                mesBreakConnect.visibility= View.GONE
                                mesBreakSearch.visibility= View.GONE
                                rvTrack.visibility= View.VISIBLE
                            }
                            if (tracks.isEmpty()) {
                                mesBreakConnect.visibility= View.GONE
                                mesBreakSearch.visibility= View.VISIBLE
                            }
                        } else {
                            tracks.clear()
                            mesBreakConnect.visibility= View.VISIBLE
                            mesBreakSearch.visibility= View.GONE
                        }
                        adapter.notifyDataSetChanged()
                    }
                    override fun onFailure(call: Call<TrackResponse>, t: Throwable) {
                        showBlock(isTextEmpty = inputEditText.text.isEmpty(), isInFocus = inputEditText.hasFocus(), waitResponse = false)
                        tracks.clear()
                        adapter.notifyDataSetChanged()
                        mesBreakConnect.visibility= View.VISIBLE
                        mesBreakSearch.visibility= View.GONE
                    }
                })
        }
    }
    fun showBlock(isTextEmpty: Boolean, isInFocus: Boolean, waitResponse : Boolean) {

        val historyMode = isTextEmpty && isInFocus && !tracksHistory.isEmpty() && !waitResponse
        val searchMode =  !(isTextEmpty && isInFocus && !tracksHistory.isEmpty()) && !waitResponse
        val waitResponseMode = waitResponse

            historyBlock.visibility = if (historyMode)  View.VISIBLE else View.GONE
            searchBlock.visibility  = if (searchMode) View.VISIBLE else View.GONE
            progressBarBlock.visibility  = if (waitResponseMode) View.VISIBLE else View.GONE
    }

    private fun clickDebounce(): Boolean {
        val current = isClickAllowed
        if (isClickAllowed) {
            isClickAllowed = false
            handler.postDelayed({ isClickAllowed = true }, CLICK_DEBOUNCE_DELAY)
        }
        return current
    }

    private fun searchDebounce() {
        handler.removeCallbacks(searchRunnable)
        handler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_DELAY)
    }
    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(searchRunnable)
    }
}
