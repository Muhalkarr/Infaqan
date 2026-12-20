package com.example

import com.example.core.grounding.HadithAuthenticityGrade
import com.example.core.grounding.HadithFinanceCategory
import com.example.core.grounding.HadithFinanceDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HadithFinanceDatabaseTest {

    @Test
    fun allHadiths_haveMinimumCountAndUniqueIds() {
        val entries = HadithFinanceDatabase.allHadiths
        assertTrue("Expected at least 30 curated hadith entries, got ${entries.size}", entries.size >= 30)
        assertEquals("Hadith IDs must be unique", entries.size, entries.map { it.id }.toSet().size)
    }

    @Test
    fun allHadiths_containCompleteTextSanadAsbabulWurudSyarahAndNoEllipses() {
        for (h in HadithFinanceDatabase.allHadiths) {
            assertTrue("Title blank for ${h.id}", h.title.isNotBlank())
            assertTrue("Collection blank for ${h.id}", h.collection.isNotBlank())
            assertTrue("Companion blank for ${h.id}", h.companionNarrator.isNotBlank())
            assertTrue("Sanad too short for ${h.id}", h.sanadChain.length >= 40)
            assertTrue("Arabic blank for ${h.id}", h.arabicText.isNotBlank())
            assertTrue("Transliteration blank for ${h.id}", h.transliteration.isNotBlank())
            assertTrue("Translation blank for ${h.id}", h.translationId.isNotBlank())
            assertTrue("Asbabul wurud too short for ${h.id}", h.asbabulWurud.length >= 60)
            assertTrue("Detailed explanation too short for ${h.id}", h.detailedExplanation.length >= 80)
            assertTrue("Additional sources empty for ${h.id}", h.additionalSources.isNotEmpty())
            assertTrue("Financial application blank for ${h.id}", h.financialApplication.isNotBlank())
            assertTrue("Tags empty for ${h.id}", h.tags.isNotEmpty())

            assertFalse("Ellipsis found in arabicText of ${h.id}", h.arabicText.contains("..."))
            assertFalse("Ellipsis found in transliteration of ${h.id}", h.transliteration.contains("..."))
            assertFalse("Ellipsis found in translationId of ${h.id}", h.translationId.contains("..."))
        }
    }

    @Test
    fun allCategories_andMuttafaqCount_arePopulated() {
        val entries = HadithFinanceDatabase.allHadiths
        for (cat in HadithFinanceCategory.entries) {
            val count = entries.count { it.category == cat }
            assertTrue("Category ${cat.name} must have at least 1 entry", count >= 1)
        }
        assertTrue(
            "Expected multiple Muttafaq 'Alaih entries",
            HadithFinanceDatabase.muttafaqAlaihCount >= 5
        )
        assertTrue(
            "Expected multiple distinct collections",
            HadithFinanceDatabase.totalCollectionsCount >= 4
        )
        assertTrue(
            entries.any { it.grade == HadithAuthenticityGrade.SHAHIH_BUKHARI } &&
                entries.any { it.grade == HadithAuthenticityGrade.SHAHIH_MUSLIM }
        )
    }
}
