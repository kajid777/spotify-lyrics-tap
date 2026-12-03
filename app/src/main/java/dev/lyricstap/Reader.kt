package dev.lyricstap

import java.util.Locale

data class Track(val title: String, val artist: String, val album: String = "", val durationMs: Long = 0, val id: String = "") {
    private fun String.norm() = trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
    fun key() = listOf(title.norm(), artist.norm(), album.norm(), durationMs.toString(), id).joinToString("\u001f")
}
data class LyricLine(val original: String, val chinese: String)
data class Song(val track: Track, val lines: List<LyricLine>)

object Demos {
    val songs = listOf(
        Song(Track("Last Train Glow", "Lyrics Tap Demo"), listOf(
            LyricLine("The last train carries the glow of the town", "末班车载着整座城的微光"),
            LyricLine("I let the window hold what I can't say", "那些说不出口的话，我都留给了车窗"),
            LyricLine("Your name drifts by like a station in the rain", "你的名字掠过，像雨中一闪而逝的车站"),
            LyricLine("I get off before the sky turns blue", "天亮之前，我就下了车")
        )),
        Song(Track("Signals Underwater", "Lyrics Tap Demo"), listOf(
            LyricLine("The bass rolls in like weather under glass", "低音像隔着玻璃涌来的风暴"),
            LyricLine("We trade small signals in a room gone dark", "我们在暗下来的房间里，悄悄交换信号"),
            LyricLine("The floor remembers what the lights forgot", "灯光忘掉的事，舞池还记得"),
            LyricLine("One more break before we call it dawn", "再跳一段，才算天亮")
        ))
    )
}

class Reader {
    var track: Track? = null
        private set
    var lines: List<LyricLine> = emptyList()
        private set
    var selected: Int? = null
        private set

    fun load(next: Track?, text: List<LyricLine>): Boolean {
        if (next?.key() == track?.key() && text == lines) return false
        track = next
        lines = text
        selected = null
        return true
    }

    fun tap(index: Int): Boolean {
        if (index !in lines.indices) return false
        selected = if (selected == index) null else index
        return true
    }
}
