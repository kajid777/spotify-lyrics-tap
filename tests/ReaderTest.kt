import dev.lyricstap.*

fun main() {
    val reader = Reader()
    val (first, second) = Demos.songs
    check(reader.load(first.track, first.lines))
    check(reader.selected == null && reader.lines.size == 4)
    check(!reader.tap(-1) && !reader.tap(10))
    check(reader.tap(0) && reader.selected == 0)
    check(reader.lines[reader.selected!!].chinese.startsWith("末班车"))
    check(reader.tap(1) && reader.selected == 1)
    check(!reader.load(first.track, first.lines) && reader.selected == 1)
    check(reader.tap(1) && reader.selected == null)
    check(reader.tap(2) && reader.load(second.track, second.lines) && reader.selected == null)
    check(reader.load(Track("No match", "Spotify artist"), emptyList()) && reader.lines.isEmpty())
    check(reader.load(null, emptyList()) && reader.track == null)
    check(Track("Song", "Band", id = "1").key() != Track("Song", "Band", id = "2").key())
    println("PASS: initial hide, reveal, replace, collapse, track reset, empty catalog, and distinct track IDs")
}
