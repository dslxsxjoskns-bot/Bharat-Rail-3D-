package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `all bundled raw audio assets exist and are non-empty`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val resIds = listOf(
      R.raw.horn_wap7,
      R.raw.horn_vande_bharat,
      R.raw.horn_wdp4d,
      R.raw.chug_electric_loop,
      R.raw.chug_diesel_loop,
      R.raw.chug_vande_bharat_loop,
      R.raw.sfx_air_brake,
      R.raw.sfx_station_chime,
      R.raw.sfx_bonus_ding,
      R.raw.sfx_signal_bell,
    )
    resIds.forEach { id ->
      context.resources.openRawResource(id).use { stream ->
        assertTrue("Expected non-empty audio asset for id=$id", stream.available() > 1000)
      }
    }
  }

  @Test
  fun `wap7 simulator assets are bundled offline with native audio bridge`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val html = context.assets.open("wap7_sim.html").bufferedReader().use { it.readText() }
    assertTrue("Expected local three.min.js script reference", html.contains("<script src=\"three.min.js\"></script>"))
    assertTrue("Expected no external cdnjs dependency", !html.contains("cdnjs.cloudflare.com"))
    assertTrue("Expected AndroidAudio bridge wiring", html.contains("window.AndroidAudio"))
    context.assets.open("three.min.js").use { stream ->
      assertTrue("Expected bundled three.min.js > 100KB", stream.available() > 100_000)
    }
  }
}
