package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.AureliaMediaRegistry
import com.example.model.CuratedShowcaseCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    assertEquals("Aurelia", appName)
  }

  @Test
  fun `curated showcase catalog and media assets resolve`() {
    assertTrue(CuratedShowcaseCatalog.posts.isNotEmpty())
    assertTrue(CuratedShowcaseCatalog.creators.isNotEmpty())
    assertTrue(CuratedShowcaseCatalog.stories.isNotEmpty())
    AureliaMediaRegistry.curatedKeys.forEach { (key, _) ->
      assertNotNull("Missing drawable for $key", AureliaMediaRegistry.drawableForKey(key))
    }
  }
}
