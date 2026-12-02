package com.example.playlistmaker

import android.os.Bundle
import android.util.TypedValue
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

        var  trackPlay : Boolean = true
        buttonTrackPlay=findViewById<ImageView>(R.id.buttonTrackPlay)
        buttonTrackPlay.setOnClickListener {
            trackPlay = !trackPlay
            buttonTrackPlay.setImageResource(if (trackPlay) R.drawable.button_track_play else R.drawable.button_track_pause)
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
    }
    private fun catchDataFromSearchActivity() {
        trackName.text= intent.getStringExtra("TRACK_NAME") ?: getString(R.string.withoutTrack)
        artistName.text= intent.getStringExtra("TRACK_ARTIST_NAME") ?: getString(R.string.withoutData)
        trackTimeMillis.text= trackTimeRecalculation((intent.getStringExtra("TRACK_TIME") ?: "0").toLong())
        trackGenre.text= intent.getStringExtra("TRACK_GENRE") ?: getString(R.string.withoutData)
        trackCountry.text= intent.getStringExtra("TRACK_COUNTRY") ?: getString(R.string.withoutData)
        trackAlbum.text= intent.getStringExtra("TRACK_ALBUM") ?: getString(R.string.withoutData)
        val artworkUrl = intent.getStringExtra("TRACK_ARTWORK_URL")
        imageUrl = artworkUrl?.replaceAfterLast("/", "512x512bb.jpg") ?: getString(R.string.withoutData)
        trackYear.text= when {
            (intent.getStringExtra("TRACK_YEAR") !==null) -> (intent.getStringExtra("TRACK_YEAR")?.take(4))
            else -> getString(R.string.withoutData)
        }
    }
}