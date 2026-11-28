package com.vantedge.app.w5.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.vantedge.app.ui.screens.ScorePresentation;

class JobRequirementAdapterPhraseTest {

    private fun adapt(
        description: String = "",
        preferredSkills: List<String> = emptyList(),
        requiredSkills: List<String> = emptyList()
    ) = JobRequirementAdapter.adapt(
        jobDescription = description,
        jobTitle = "",
        requiredSkills = requiredSkills,
        preferredSkills = preferredSkills,
        educationRequired = null,
        skillTaxonomy = emptySet(),
        stopWords = emptySet(),
        correlationId = "TEST-CED-PHRASE"
    )

    @Test
    fun `must have security clearance is classified as security clearance`() {
        val result = adapt(description = "Must have security clearance.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `DV clearance phrase is classified as security clearance`() {
        val result = adapt(description = "Candidates must hold a DV clearance.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `SC clearance phrase is classified as security clearance`() {
        val result = adapt(description = "Must currently hold SC clearance.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `BPSS baseline is classified as security clearance`() {
        val result = adapt(description = "BPSS clearance required.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `security analyst is not classified as security clearance`() {
        val result = adapt(description = "Experienced security analyst.")
        assertFalse(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `every security alternative is not classified as security clearance`() {
        val result = adapt(description = "All security products training.")
        assertFalse(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `background check is not classified as security clearance`() {
        val result = adapt(description = "Must pass a DBS background check.")
        assertFalse(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.SECURITY_CLEARANCE
        })
    }

    @Test
    fun `driving licence is classified as licence`() {
        val result = adapt(description = "Valid UK driving licence required.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.LICENCE
        })
    }

    @Test
    fun `driving license is classified as licence`() {
        val result = adapt(description = "Valid UK driving license required.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.LICENCE
        })
    }

    @Test
    fun `software license wording is not classified as professional licence`() {
        val result = adapt(description = "Hands-on with software license management experience.")
        assertFalse(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.LICENCE
        })
    }

    @Test
    fun `open source license wording is not classified as professional licence`() {
        val result = adapt(description = "Open source licence management knowledge.")
        assertFalse(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.LICENCE
        })
    }

    @Test
    fun `licensed civil engineer wording is classified as licence`() {
        val result = adapt(description = "Applicants must be licensed civil engineers.")
        assertTrue(result.validatedJob.requiredQualifications.any {
            it.category == RequirementCategory.LICENCE
        })
    }

    @Test
    fun `preferred clearance remains preferred and is not promoted to mandatory`() {
        val result = adapt(preferredSkills = listOf("security clearance"))
        val evidence = result.validatedJob.requiredQualifications
            .first { it.category == RequirementCategory.SECURITY_CLEARANCE }
        assertEquals("PREFERRED", evidence.importance)
    }

    @Test
    fun `preferred professional licence remains preferred and is not promoted to mandatory`() {
        val result = adapt(preferredSkills = listOf("driving licence"))
        val evidence = result.validatedJob.requiredQualifications
            .first { it.category == RequirementCategory.LICENCE }
        assertEquals("PREFERRED", evidence.importance)
    }
}
