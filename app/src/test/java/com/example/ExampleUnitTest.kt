package com.example

import com.example.model.AureliaMediaRegistry
import com.example.model.CreatorTier
import com.example.model.CuratedShowcaseCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun curatedCatalogAndMediaResolve() {
        assertTrue(CuratedShowcaseCatalog.posts.size >= 4)
        assertTrue(CuratedShowcaseCatalog.creators.size >= 4)
        assertTrue(CuratedShowcaseCatalog.stories.size >= 4)
        AureliaMediaRegistry.curatedKeys.forEach { (key, _) ->
            assertNotNull("Drawable missing for $key", AureliaMediaRegistry.drawableForKey(key))
        }
    }

    @Test
    fun creatorTierSafeParseHandlesSchemaDrift() {
        assertEquals(CreatorTier.PATRON, CreatorTier.safeParse("PATRON"))
        assertEquals(CreatorTier.MEMBER, CreatorTier.safeParse("UNKNOWN_FUTURE_TIER"))
    }
}
