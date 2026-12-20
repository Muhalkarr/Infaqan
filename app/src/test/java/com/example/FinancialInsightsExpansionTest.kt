package com.example

import com.example.core.grounding.FinancialInsightsDatabase
import com.example.core.grounding.FiqhQuizEngine
import com.example.core.grounding.FiqhStudySourceFilter
import com.example.core.grounding.GlossaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialInsightsExpansionTest {

    @Test
    fun `extra grounded rulings are unique, complete, and cover contemporary Islamic finance`() {
        val rulings = FinancialInsightsDatabase.extraGroundedRulings
        assertTrue(rulings.size >= 14)
        assertEquals(rulings.size, rulings.map { it.id }.toSet().size)

        val validCategories = setOf("ZAKAT", "RIBA_DAN_HUTANG", "INVESTASI", "ISRAF_KONSUMSI", "SYUBHAT", "TATA_KELOLA")
        for (r in rulings) {
            assertTrue("Empty title on ${r.id}", r.title.isNotBlank())
            assertTrue("Invalid category ${r.category} on ${r.id}", r.category in validCategories)
            assertTrue("Missing authority on ${r.id}", r.authority.isNotBlank())
            assertTrue("Missing summary on ${r.id}", r.summary.isNotBlank())
            assertTrue("Missing detailedRuling on ${r.id}", r.detailedRuling.isNotBlank())
            assertTrue("Missing dalilSource on ${r.id}", !r.dalilSource.isNullOrBlank())
            assertTrue("Missing tags on ${r.id}", r.tags.isNotEmpty())
        }
    }

    @Test
    fun `extra financial literature covers classical books, regulations, and modern personal finance`() {
        val literature = FinancialInsightsDatabase.extraFinancialLiterature
        assertTrue(literature.size >= 14)
        assertEquals(literature.size, literature.map { it.id }.toSet().size)

        val categories = literature.map { it.category }.toSet()
        assertTrue("KITAB_KLASIK" in categories)
        assertTrue("FATWA_REGULASI" in categories)
        assertTrue("MANAJEMEN_MODERN" in categories)

        for (lit in literature) {
            assertTrue(lit.title.isNotBlank())
            assertTrue(lit.author.isNotBlank())
            assertTrue(lit.corePrinciple.isNotBlank())
            assertTrue(lit.detailedSummary.isNotBlank())
            assertTrue(lit.referenceCitation.isNotBlank())
            assertTrue(lit.primaryTopics.isNotEmpty())
        }
    }

    @Test
    fun `glossary entries cover all categories and integrate into flashcards`() {
        val glossary = FinancialInsightsDatabase.allGlossaryEntries
        assertTrue(glossary.size >= 22)
        assertEquals(glossary.size, glossary.map { it.id }.toSet().size)

        for (cat in GlossaryCategory.entries) {
            assertTrue("Missing category ${cat.name}", glossary.any { it.category == cat })
        }

        val glossaryCards = FiqhQuizEngine.buildFlashcards(FiqhStudySourceFilter.GLOSSARY)
        assertEquals(glossary.size, glossaryCards.size)
        assertTrue(FiqhQuizEngine.masterQuizBank.size >= 20)
        assertTrue(FiqhQuizEngine.masterQuizBank.all { it.correctIndex in it.options.indices })
    }
}
