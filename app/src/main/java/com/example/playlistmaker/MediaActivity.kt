package com.example.playlistmaker

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners

import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.time.Duration

class MediaActivity : AppCompatActivity() {
    private lateinit var  trackName : TextView
    private lateinit var  artistName : TextView
    private lateinit var  trackTimeMillis : TextView
    private lateinit var  trackYear : TextView
    private lateinit var  trackGenre : TextView
    private lateinit var  trackCountry : TextView
    private lateinit var  trackAlbum : TextView
    private lateinit var  buttonBack : ImageView
    private lateinit var  buttonTrackPlay : ImageView
    private lateinit var  buttonTrackAdd : ImageView
    private lateinit var  buttonTrackLike : ImageView
    private lateinit var imageUrl : String
    private lateinit var previewUrl : String
    private lateinit var playbackTime : TextView
    private var playbackTimeRunnable = Runnable {playbackTimeUpdate()}
    private val handler = Handler(Looper.getMainLooper())
    private var mediaPlayer = MediaPlayer()
    private var playerState = STATE_DEFAULT
    companion object {
        private const val STATE_DEFAULT = 0
        private const val STATE_PREPARED = 1
        private const val STATE_PLAYING = 2
        private const val STATE_PAUSED = 3
        private const val UPDATE_PLAYBACK_DELAY = 1000L
        private const val START_PLAYBACK_DELAY = 300L
        private const val DURATION_PLAYBACK_DELAY = 30000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_media)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initTrack()
        catchDataFromSearchActivity()

        Glide.with(this)
            .load(imageUrl ?: "")
            .placeholder(R.drawable.placeholder)
            .transform(RoundedCorners(dpToPx(8.toFloat())))
            .into(findViewById(R.id.tvArtworkUrl500))
            buttonBack=findViewById<ImageView>(R.id.Back)
            buttonBack.setOnClickListener {
                finish()
            }
        buttonTrackPlay=findViewById<ImageView>(R.id.buttonTrackPlay)
        buttonTrackPlay.setOnClickListener {
        playbackControl()
        }
        var  trackAdded : Boolean = true
        buttonTrackAdd=findViewById<ImageView>(R.id.buttonTrackAdd)
        buttonTrackAdd.setOnClickListener {
            trackAdded = !trackAdded
            buttonTrackAdd.setImageResource(if (trackAdded) R.drawable.button_track_add else R.drawable.button_track_added)
        }

        var  trackLiked : Boolean = true
        buttonTrackLike=findViewById<ImageView>(R.id.buttonTrackLike)
        buttonTrackLike.setOnClickListener {
            trackLiked = !trackLiked
            buttonTrackLike.setImageResource(if (trackLiked) R.drawable.button_track_nolike else R.drawable.button_track_like)
        }
        if (previewUrl!=null) preparePlayer()
    }
    private fun dpToPx(dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            resources.displayMetrics  // <-- берём метрики из ресурсов самой Activity
        ).toInt()
    }
    private fun trackTimeRecalculation(time: Long): String {
        if (time == 0L) return getString(R.string.withoutData)
        else if (3600000L > time)
            return SimpleDateFormat("mm:ss", Locale.getDefault()).format(time.toLong())
        else
            return  ((SimpleDateFormat("hh", Locale.getDefault()).format(time.toLong())
                        .toInt() * 60) + SimpleDateFormat("mm", Locale.getDefault()).format(time.toLong())
                            .toInt()).toString() + ':' + SimpleDateFormat("ss", Locale.getDefault()).format(time.toLong())

        }
    private fun initTrack() {
        trackName = findViewById<android.widget.TextView>(R.id.trackName)
        artistName = findViewById<android.widget.TextView>(R.id.artistName)
        trackTimeMillis = findViewById<android.widget.TextView>(R.id.trackTimeMillis)
        trackYear = findViewById<android.widget.TextView>(R.id.trackYear)
        trackGenre = findViewById<android.widget.TextView>(R.id.trackGenre)
        trackCountry = findViewById<android.widget.TextView>(R.id.trackCountry)
        trackAlbum = findViewById<android.widget.TextView>(R.id.trackAlbum)
        playbackTime=findViewById<TextView>(R.id.playbackTime)
    }
    private fun catchDataFromSearchActivity() {
        trackName.text= intent.getStringExtra("TRACK_NAME") ?: getString(R.string.withoutTrack)
        artistName.text= intent.getStringExtra("TRACK_ARTIST_NAME") ?: getString(R.string.withoutData)
        trackTimeMillis.text= trackTimeRecalculation((intent.getStringExtra("TRACK_TIME") ?: "0").toLong())
        trackGenre.text= intent.getStringExtra("TRACK_GENRE") ?: getString(R.string.withoutData)
        trackCountry.text= intent.getStringExtra("TRACK_COUNTRY") ?: getString(R.string.withoutData)
        trackAlbum.text= intent.getStringExtra("TRACK_ALBUM") ?: getString(R.string.withoutData)
        previewUrl=  intent.getStringExtra("TRACK_PREVIEWURL") ?: getString(R.string.withoutData)
        val artworkUrl = intent.getStringExtra("TRACK_ARTWORK_URL")
        imageUrl = artworkUrl?.replaceAfterLast("/", "512x512bb.jpg") ?: getString(R.string.withoutData)
        trackYear.text= when {
            (intent.getStringExtra("TRACK_YEAR") !==null) -> (intent.getStringExtra("TRACK_YEAR")?.take(4))
            else -> getString(R.string.withoutData)
        }
    }
    override fun onPause() {
        super.onPause()
        pausePlayer()
    }
    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer.release()
        playerState = STATE_DEFAULT
        playbackTimeStopUpdate()
    }
    private fun playbackControl() {
        when(playerState) {
            STATE_PLAYING -> {
                pausePlayer()
            }
            STATE_PREPARED, STATE_PAUSED -> {
                startPlayer()
            }
        }
    }
    private fun preparePlayer() {
        try {
            mediaPlayer.setDataSource(previewUrl)
            mediaPlayer.prepareAsync()
            mediaPlayer.setOnPreparedListener {
                playerState = STATE_PREPARED
            }
            mediaPlayer.setOnCompletionListener {
                playerState = STATE_PREPARED
                playbackTime.text = getString(R.string.EndTimeTrack)
                buttonTrackPlay.setImageResource(R.drawable.button_track_play)
                playbackTimeStopUpdate()
            }
        } catch (e: Exception) {
            Log.e("MediaPlayer", e.message.toString())
            playerState = STATE_DEFAULT
        }
    }
    private fun startPlayer() {
        mediaPlayer.start()
        buttonTrackPlay.setImageResource  (R.drawable.button_track_pause)
        playerState = STATE_PLAYING
        playbackTime.text = getString(R.string.EndTimeTrack)
        playbackTimeUpdate()
    }
    private fun pausePlayer() {
        mediaPlayer.pause()
        buttonTrackPlay.setImageResource  (R.drawable.button_track_play)
        playerState = STATE_PAUSED
        playbackTimeStopUpdate()
    }
    fun playbackTimeUpdate(){
        val timePlayback = mediaPlayer.currentPosition
        playbackTime.text = SimpleDateFormat("mm:ss", Locale.getDefault()).format(timePlayback)
        if (timePlayback < DURATION_PLAYBACK_DELAY) {
            handler.postDelayed(playbackTimeRunnable, UPDATE_PLAYBACK_DELAY)
        } else {
            // Трек закончился — сбрасываем время и меняем кнопку
            playbackTime.text = getString(R.string.EndTimeTrack)
            pausePlayer()
        }
    }
    fun playbackTimeStopUpdate(){
        handler.removeCallbacks(playbackTimeRunnable)
    }
}

