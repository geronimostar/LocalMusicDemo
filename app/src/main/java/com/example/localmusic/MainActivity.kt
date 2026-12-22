package com.example.localmusic

import android.app.Activity
import android.content.Intent
import android.database.Cursor
import android.graphics.Color
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private data class Track(val uri: Uri, val title: String)

    private val tracks = mutableListOf<Track>()
    private var player: MediaPlayer? = null
    private var currentIndex = -1
    private var dragging = false
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var root: LinearLayout
    private lateinit var trackList: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var statusText: TextView
    private lateinit var playButton: Button
    private lateinit var seekBar: SeekBar
    private lateinit var elapsedText: TextView
    private lateinit var durationText: TextView

    private val tick = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && p.isPlaying) {
                if (!dragging) seekBar.progress = p.currentPosition
                elapsedText.text = time(p.currentPosition)
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 17, 15)
        window.navigationBarColor = Color.rgb(16, 17, 15)
        buildUi()
        handler.post(tick)
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(18))
            setBackgroundColor(Color.rgb(16, 17, 15))
        }
        setContentView(root)

        val header = TextView(this).apply {
            text = "LOCAL MUSIC"
            textSize = 13f
            letterSpacing = .18f
            setTextColor(Color.rgb(183, 243, 107))
        }
        root.addView(header)

        val heading = TextView(this).apply {
            text = "Your sound.\nYour space."
            textSize = 32f
            setTextColor(Color.WHITE)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            setPadding(0, dp(12), 0, dp(18))
        }
        root.addView(heading)

        val addButton = Button(this).apply {
            text = "+  ADD MUSIC FILES"
            isAllCaps = false
            setTextColor(Color.rgb(16, 17, 15))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(183, 243, 107)))
            setOnClickListener { openPicker() }
        }
        root.addView(addButton, LinearLayout.LayoutParams(-1, dp(50)))

        val queueHeading = TextView(this).apply {
            text = "PLAYLIST"
            textSize = 12f
            letterSpacing = .15f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(24), 0, dp(10))
        }
        root.addView(queueHeading)

        val scroll = ScrollView(this)
        trackList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(trackList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        showEmptyState()

        val divider = View(this).apply { setBackgroundColor(Color.rgb(55, 57, 51)) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))

        titleText = TextView(this).apply {
            text = "Nothing playing"
            textSize = 17f
            setTextColor(Color.WHITE)
            setPadding(0, dp(14), 0, dp(2))
        }
        root.addView(titleText)
        statusText = TextView(this).apply {
            text = "Choose audio files to get started"
            textSize = 12f
            setTextColor(Color.GRAY)
        }
        root.addView(statusText)

        seekBar = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(183, 243, 107))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(183, 243, 107))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.DKGRAY)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(s: SeekBar?) { dragging = true }
                override fun onStopTrackingTouch(s: SeekBar?) {
                    player?.seekTo(s?.progress ?: 0)
                    dragging = false
                }
                override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {}
            })
        }
        root.addView(seekBar, LinearLayout.LayoutParams(-1, dp(34)))

        val timeRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        elapsedText = smallTime("0:00")
        durationText = smallTime("0:00")
        timeRow.addView(elapsedText)
        timeRow.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        timeRow.addView(durationText)
        root.addView(timeRow)

        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        val previous = controlButton("|◀") { playAt((currentIndex - 1).coerceAtLeast(0)) }
        playButton = controlButton("▶") { togglePlayback() }
        val next = controlButton("▶|") { playAt(if (currentIndex + 1 < tracks.size) currentIndex + 1 else 0) }
        controls.addView(previous)
        controls.addView(playButton)
        controls.addView(next)
        root.addView(controls)
    }

    private fun smallTime(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        setTextColor(Color.GRAY)
    }

    private fun controlButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 18f
        isAllCaps = false
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.TRANSPARENT)
        setOnClickListener { action() }
    }

    private fun openPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(intent, PICK_AUDIO)
    }

    @Deprecated("Deprecated by Android, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_AUDIO || resultCode != RESULT_OK || data == null) return
        val picked = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) picked.add(clip.getItemAt(i).uri)
        } ?: data.data?.let { picked.add(it) }

        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        picked.forEach { uri ->
            try { contentResolver.takePersistableUriPermission(uri, flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            if (tracks.none { it.uri == uri }) tracks.add(Track(uri, displayName(uri)))
        }
        renderTracks()
        if (currentIndex == -1 && tracks.isNotEmpty()) statusText.text = "${tracks.size} track(s) ready"
    }

    private fun displayName(uri: Uri): String {
        var name = "Audio track"
        val cursor: Cursor? = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        cursor?.use { if (it.moveToFirst()) name = it.getString(0) ?: name }
        return name.substringBeforeLast('.', name)
    }

    private fun renderTracks() {
        trackList.removeAllViews()
        if (tracks.isEmpty()) { showEmptyState(); return }
        tracks.forEachIndexed { index, track ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(8), dp(10))
                setBackgroundColor(if (index == currentIndex) Color.rgb(39, 45, 32) else Color.TRANSPARENT)
                setOnClickListener { playAt(index) }
            }
            val number = TextView(this).apply {
                text = String.format(Locale.getDefault(), "%02d", index + 1)
                setTextColor(Color.rgb(183, 243, 107))
                textSize = 12f
            }
            row.addView(number, LinearLayout.LayoutParams(dp(34), -2))
            val name = TextView(this).apply {
                text = track.title
                textSize = 14f
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            trackList.addView(row)
        }
    }

    private fun showEmptyState() {
        val empty = TextView(this).apply {
            text = "Your playlist is empty.\nAdd audio files from your phone."
            textSize = 14f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(35), dp(12), dp(35))
        }
        trackList.addView(empty)
    }

    private fun playAt(index: Int) {
        if (index !in tracks.indices) return
        releasePlayer()
        currentIndex = index
        titleText.text = tracks[index].title
        statusText.text = "Loading…"
        renderTracks()
        try {
            player = MediaPlayer().apply {
                setDataSource(this@MainActivity, tracks[index].uri)
                setOnPreparedListener { mp ->
                    mp.start()
                    playButton.text = "Ⅱ"
                    seekBar.max = mp.duration.coerceAtLeast(1)
                    durationText.text = time(mp.duration)
                    statusText.text = "Now playing"
                }
                setOnCompletionListener { playAt(if (currentIndex + 1 < tracks.size) currentIndex + 1 else 0) }
                setOnErrorListener { _, _, _ ->
                    statusText.text = "Couldn't play this file"
                    playButton.text = "▶"
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            statusText.text = "Unable to open this audio file"
            playButton.text = "▶"
        }
    }

    private fun togglePlayback() {
        val p = player
        if (p == null) {
            if (tracks.isNotEmpty()) playAt(if (currentIndex >= 0) currentIndex else 0)
            return
        }
        if (p.isPlaying) {
            p.pause()
            playButton.text = "▶"
            statusText.text = "Paused"
        } else {
            p.start()
            playButton.text = "Ⅱ"
            statusText.text = "Now playing"
        }
    }

    private fun releasePlayer() {
        try { player?.release() } catch (_: Exception) {}
        player = null
        playButtonOrNull("▶")
    }

    private fun playButtonOrNull(label: String) {
        if (::playButton.isInitialized) playButton.text = label
    }

    private fun time(ms: Int): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.getDefault(), "%d:%02d", total / 60, total % 60)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        releasePlayer()
        super.onDestroy()
    }

    companion object { private const val PICK_AUDIO = 41 }
}
