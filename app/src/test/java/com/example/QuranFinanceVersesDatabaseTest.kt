package com.example

import com.example.core.grounding.QuranFinanceCategory
import com.example.core.grounding.QuranFinanceVersesDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranFinanceVersesDatabaseTest {

    @Test
    fun allVerses_haveUniqueIdsAndCompleteFieldsWithoutEllipses() {
        val verses = QuranFinanceVersesDatabase.allVerses
        assertTrue("Expected at least 35 Quranic finance verses, got ${verses.size}", verses.size >= 35)

        val uniqueIds = verses.map { it.id }.toSet()
        assertEquals("Duplicate verse IDs detected", verses.size, uniqueIds.size)

        for (v in verses) {
            assertTrue("Missing surahName for ${v.id}", v.surahName.isNotBlank())
            assertTrue("Missing title for ${v.id}", v.title.isNotBlank())
            assertTrue("Missing arabicText for ${v.id}", v.arabicText.isNotBlank())
            assertTrue("Missing transliteration for ${v.id}", v.transliteration.isNotBlank())
            assertTrue("Missing translationId for ${v.id}", v.translationId.isNotBlank())
            assertTrue("Missing asbabunNuzul for ${v.id}", v.asbabunNuzul.length >= 40)
            assertTrue("Missing detailedExplanation for ${v.id}", v.detailedExplanation.length >= 60)
            assertTrue("Missing additionalSources for ${v.id}", v.additionalSources.isNotEmpty())
            assertFalse("Abbreviated Arabic text found in ${v.id}", v.arabicText.contains("..."))
            assertFalse("Abbreviated transliteration found in ${v.id}", v.transliteration.contains("..."))
            assertFalse("Abbreviated translation found in ${v.id}", v.translationId.contains("..."))
        }
    }

    @Test
    fun allCategories_arePopulated() {
        val verses = QuranFinanceVersesDatabase.allVerses
        for (cat in QuranFinanceCategory.entries) {
            val count = verses.count { it.category == cat }
            assertTrue("Category ${cat.name} should have at least 1 verse", count >= 1)
        }
        assertTrue(QuranFinanceVersesDatabase.makkiyahCount > 0)
        assertTrue(QuranFinanceVersesDatabase.madaniyahCount > 0)
        assertTrue(QuranFinanceVersesDatabase.totalSurahCount >= 10)
    }
}
