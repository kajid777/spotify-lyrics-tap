package dev.lyricstap

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Button

class MainActivity : Activity() {
    private val background = Color.rgb(16, 20, 16)
    private val card = Color.rgb(27, 34, 27)
    private val cardOpen = Color.rgb(36, 48, 35)
    private val white = Color.rgb(240, 246, 236)
    private val muted = Color.rgb(181, 197, 177)
    private val neon = Color.rgb(186, 244, 159)
    private val reader = Reader()
    private lateinit var source: SpotifySource
    private lateinit var mode: TextView
    private lateinit var title: TextView
    private lateinit var artist: TextView
    private lateinit var help: TextView
    private lateinit var permission: Button
    private lateinit var cycle: Button
    private lateinit var scroll: ScrollView
    private lateinit var lines: LinearLayout
    private val rowViews = mutableListOf<Pair<LinearLayout, TextView>>()
    private var demo = true
    private var demoIndex = 0
    private var spotifyTrack: Track? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        demo = savedInstanceState?.getBoolean("demo", true) ?: true
        demoIndex = savedInstanceState?.getInt("song", 0) ?: 0
        source = SpotifySource(this) { track ->
            spotifyTrack = track
            if (!demo) render()
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val sys = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
                view.setPadding(sys.left, sys.top, sys.right, sys.bottom)
                insets
            }
            if (android.os.Build.VERSION.SDK_INT < 35) root.setOnApplyWindowInsetsListener(null)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(8))
        }
        header.addView(label("LYRICS TAP", 13, neon, true).apply { letterSpacing = .14f })
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        controls.addView(button("Demo") { if (!demo) { demo = true; source.stop(); render() } })
        controls.addView(button("Spotify") { if (demo) { demo = false; spotifyTrack = null; render(); source.start() } })
        header.addView(controls)
        mode = label("", 12, neon, true).apply { letterSpacing = .1f }
        header.addView(mode)
        title = label("", 30, white, true)
        title.maxLines = 2
        title.ellipsize = android.text.TextUtils.TruncateAt.END
        header.addView(title)
        artist = label("", 15, muted)
        header.addView(artist)
        cycle = button("Next demo song") {
            demoIndex = (demoIndex + 1) % Demos.songs.size
            render()
        }
        permission = button("Open notification access") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        header.addView(cycle)
        header.addView(permission)
        help = label("", 14, muted).apply { setPadding(0, dp(8), 0, dp(5)); setLineSpacing(dp(3).toFloat(), 1f) }
        header.addView(help)
        root.addView(header)
        scroll = ScrollView(this).apply { isFillViewport = false }
        lines = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(4), dp(22), dp(18))
        }
        scroll.addView(lines)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        render()
    }

    override fun onStart() {
        super.onStart()
        if (!demo) { source.start(); render() }
    }

    override fun onResume() {
        super.onResume()
        if (!demo) render()
    }

    override fun onStop() {
        source.stop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("demo", demo)
        outState.putInt("song", demoIndex)
        super.onSaveInstanceState(outState)
    }

    private fun render() {
        val allowed = !demo && source.hasAccess()
        val sample = if (demo) Demos.songs[demoIndex] else null
        val track = sample?.track ?: if (allowed) spotifyTrack else null
        mode.text = if (demo) "DEMO  •  BUNDLED LYRICS" else "SPOTIFY  •  NOW PLAYING"
        title.text = track?.title ?: if (allowed) "No Spotify track" else "Connect Spotify"
        artist.text = track?.artist.orEmpty()
        artist.visibility = if (track == null) View.GONE else View.VISIBLE
        cycle.visibility = if (demo) View.VISIBLE else View.GONE
        permission.visibility = if (!demo && !allowed) View.VISIBLE else View.GONE
        help.text = when {
            demo -> "Tap a line to reveal its Chinese translation."
            !allowed -> "Enable Lyrics Tap in Android’s notification access settings. The permission is broad; this app reads only Spotify media-session metadata, not notification content."
            track == null -> "Start a song in the Spotify app on this phone, then come back here."
            else -> "Track detected. This prototype has no lyric catalog for real songs yet. Switch to Demo to try tap-to-translate."
        }
        if (!reader.load(track, sample?.lines.orEmpty())) return
        lines.removeAllViews()
        rowViews.clear()
        scroll.scrollTo(0, 0)
        reader.lines.forEachIndexed { index, line ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
                minimumHeight = dp(54)
                setPadding(dp(14), dp(13), dp(14), dp(13))
                isFocusable = true
                setOnClickListener {
                    val previouslySelected = reader.selected
                    if (reader.tap(index)) {
                        previouslySelected?.let { updateRow(it) }
                        if (previouslySelected != index) updateRow(index)
                    }
                }
            }
            row.addView(label(line.original, 17, white))
            val translation = label(line.chinese, 16, neon).apply {
                textLocale = java.util.Locale.SIMPLIFIED_CHINESE
                setPadding(0, dp(8), 0, 0)
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            row.addView(translation)
            rowViews.add(row to translation)
            updateRow(index)
            lines.addView(row)
        }
    }

    private fun updateRow(index: Int) {
        val (row, translated) = rowViews[index]
        val open = reader.selected == index
        row.background = RippleDrawable(ColorStateList.valueOf(0x33BAF49F), GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(if (open) cardOpen else card)
        }, null)
        row.isSelected = open
        translated.visibility = if (open) View.VISIBLE else View.GONE
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }
}
