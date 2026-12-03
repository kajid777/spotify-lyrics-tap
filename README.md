# Lyrics Tap

A private Android proof of concept. Read the original lines first. Tap one line to reveal its Simplified Chinese translation; tap it again to hide it, or tap another line to switch.

## Try it on Android 8.0 or newer

1. Install the debug APK, or open this project in Android Studio and run the `app` configuration. Use Android SDK 35, JDK 17 and Gradle 8.9 for the project build.
2. In **Demo**, tap one line, tap another, and tap the second again. Use **Next demo song** to check that a new song starts with all translations hidden. The two songs and translations are original samples bundled with the app.
3. To test **Spotify**, play music in Spotify on the same phone. In Lyrics Tap, tap **Spotify** > **Open notification access**, enable **Lyrics Tap**, then return. Check the title and artist, switch songs in Spotify, and return to verify the new title. With both apps in split screen, try skipping without leaving Lyrics Tap.
4. If Android blocks notification access for a sideloaded app, check the app info screen for **Allow restricted settings**, if offered. Only grant it to the build you intended to install. If you prefer not to grant it, Demo works without it. You can revoke access in Android settings.

## Scope

Spotify mode reads local media-session metadata only while the reader is visible. It does not collect notification content, read audio, use the network, or ask for a Spotify login. This prototype does not fetch lyrics or translations for real Spotify songs. Spotify mode tests track detection; Demo tests the lyrics interaction.

`Reader.kt` holds the pure Kotlin reveal state and the bundled fixtures. `MediaAccess.kt` adapts Android media-session changes, and `MainActivity.kt` displays the state.

## State tests

With Kotlin 2.0 and a JDK installed:

~~~sh
kotlinc app/src/main/java/dev/lyricstap/Reader.kt tests/ReaderTest.kt -include-runtime -d /tmp/lyrics-tap-tests.jar
java -jar /tmp/lyrics-tap-tests.jar
~~~
