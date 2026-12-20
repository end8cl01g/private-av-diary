package dev.privateavdiary

import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class Media3PlaybackInstrumentedTest {
    @androidx.annotation.OptIn(UnstableApi::class)
    @Test
    fun media3PlaysBundledAudioToEnd() {
        withPlayer("tone.wav") { _, stateReference, errorReference, _, ended ->
            val finished = ended.await(15, TimeUnit.SECONDS)
            assertTrue(
                "Audio playback did not finish (state=${stateReference.get()}, error=${errorReference.get()})",
                finished,
            )
            assertNull("Audio playback error: ${errorReference.get()}", errorReference.get())
            assertEquals(Player.STATE_ENDED, stateReference.get())
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    @Test
    fun videoPipelineStartsWithoutError() {
        // Some headless emulators expose the video decoder but never render a frame to SurfaceView.
        // This positively checks extraction, player startup and decoder setup; full video
        // rendering to ENDED remains a physical-device verification item.
        withPlayer("clip.mp4") { _, stateReference, errorReference, started, _ ->
            assertTrue("Video pipeline did not start", started.await(15, TimeUnit.SECONDS))
            Thread.sleep(1_500)
            assertNull("Video pipeline error: ${errorReference.get()}", errorReference.get())
            assertTrue(
                "Unexpected video state: ${stateReference.get()}",
                stateReference.get() >= Player.STATE_BUFFERING,
            )
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun withPlayer(
        assetName: String,
        block: (
            playerReference: AtomicReference<ExoPlayer>,
            stateReference: AtomicReference<Int>,
            errorReference: AtomicReference<PlaybackException?>,
            started: CountDownLatch,
            ended: CountDownLatch,
        ) -> Unit,
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val media = File(context.cacheDir, assetName)
        InstrumentationRegistry.getInstrumentation().context.assets.open(assetName).use { input ->
            media.outputStream().use { output -> input.copyTo(output) }
        }
        val started = CountDownLatch(1)
        val ended = CountDownLatch(1)
        val playerReference = AtomicReference<ExoPlayer>()
        val errorReference = AtomicReference<PlaybackException?>()
        val stateReference = AtomicReference(Player.STATE_IDLE)
        val scenario = ActivityScenario.launch(ComponentActivity::class.java)
        try {
            scenario.onActivity { activity ->
                val playerView = PlayerView(activity).apply { useController = false }
                activity.setContentView(playerView)
                val player = ExoPlayer.Builder(activity).build()
                playerReference.set(player)
                playerView.player = player
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        stateReference.set(playbackState)
                        if (playbackState >= Player.STATE_BUFFERING) started.countDown()
                        if (playbackState == Player.STATE_ENDED) ended.countDown()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        errorReference.set(error)
                        started.countDown()
                        ended.countDown()
                    }
                })
                player.setMediaItem(MediaItem.fromUri(Uri.fromFile(media)))
                player.prepare()
                player.playWhenReady = true
            }
            block(playerReference, stateReference, errorReference, started, ended)
        } finally {
            scenario.onActivity { playerReference.get().release() }
            scenario.close()
            media.delete()
        }
    }
}
