package com.vantedge.app.data.domain

import com.vantedge.app.data.model.RequirementAssessmentState
import com.vantedge.app.data.model.UserProfile
import com.vantedge.app.w5.scoring.ClassificationStatus
import com.vantedge.app.w5.scoring.DiagnosticsSummary
import com.vantedge.app.w5.scoring.NormalizedProfile
import com.vantedge.app.w5.scoring.RequirementCategory
import com.vantedge.app.w5.scoring.RequirementDiagnostics
import com.vantedge.app.w5.scoring.RequirementEvidence
import com.vantedge.app.w5.scoring.SanitizationAudit
import com.vantedge.app.w5.scoring.ValidatedJob
import com.vantedge.app.w5.scoring.ValidatedProfile
import com.vantedge.app.w5.scoring.ValidationAssets
import com.vantedge.app.w5.scoring.W5ScoreEngine
import com.vantedge.app.w5.scoring.W5TraceContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityRecordMapperUnknownQualificationTest {

    private val assets = ValidationAssets(stopWords = emptySet(), keywordDictionary = emptyMap())

    private fun profile(
        skills: List<String> = listOf("Kotlin"),
        qualifications: List<RequirementEvidence> = emptyList()
    ) = ValidatedProfile(
        correlationId = "ced2",
        skills = skills,
        qualifications = qualifications,
        roles = listOf("Developer"),
        currentTitle = "Developer",
        experienceYears = 5,
        seniorityLevel = "senior",
        completedFields = setOf("skills", "roles", "currentTitle", "experienceYears", "seniorityLevel"),
        isAccepted = true,
        isDegraded = false
    )

    private fun job(
        requiredSkills: List<String> = listOf("Kotlin"),
        requiredQualifications: List<RequirementEvidence> = emptyList()
    ) = ValidatedJob(
        correlationId = "ced2",
        requiredSkills = requiredSkills,
        requiredQualifications = requiredQualifications,
        title = "Developer",
        keywords = requiredSkills,
        requiredYears = 5,
        seniorityLevel = "senior",
        completedFields = setOf("requiredSkills", "title", "keywords", "requiredYears", "seniorityLevel"),
        isAccepted = true,
        isDegraded = false
    )

    private fun evidence(
        text: String,
        category: RequirementCategory,
        importance: String? = "MANDATORY"
    ) = RequirementEvidence(
        originalText = text,
        category = category,
        classificationStatus = ClassificationStatus.NORMALIZED,
        importance = importance
    )

    private fun degree(text: String, importance: String? = "MANDATORY") =
        evidence(text, RequirementCategory.DEGREE, importance)

    private fun map(p: ValidatedProfile, j: ValidatedJob) = CompatibilityRecordMapper().map(
        scoreResult = W5ScoreEngine(assets).evaluate(p, j, W5TraceContext("ced2", "", 0L)),
        profile = UserProfile(),
        normalizedProfile = NormalizedProfile(
            skills = p.skills,
            certifications = emptyList(),
            workHistory = emptyList(),
            education = emptyList(),
            languages = emptyList(),
            summary = "",
            audit = SanitizationAudit(emptyList())
        ),
        validatedProfile = p,
        jobTitle = j.title,
        company = "Acme",
        jobDescription = "Developer with Kotlin",
        roleSummary = "",
        eligibilitySummary = "",
        currentYear = 2026,
        validatedJob = j,
        diagnostics = RequirementDiagnostics(emptyList(), DiagnosticsSummary(0, 0, 0))
    )

    private fun assessment(mapped: CompatibilityMappingResult, text: String) =
        mapped.record.requirementAssessments!!.first { it.text == text }

    @Test
    fun `absent category is not confirmed absence`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(degree("Bachelor of Science"))))
        val a = assessment(mapped, "Bachelor of Science")
        assertEquals(RequirementAssessmentState.UNASSESSED, a.state)
        assertEquals("PROFILE_QUALIFICATION_EVIDENCE_ABSENT", a.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `present but nonmatching degree is unreconciled and reachable`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Master of Business Administration"))),
            job(requiredQualifications = listOf(degree("Bachelor of Law")))
        )
        val a = assessment(mapped, "Bachelor of Law")
        assertEquals(RequirementAssessmentState.UNASSESSED, a.state)
        assertEquals("UNRECONCILED", a.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `qualification confirmed gap is never produced`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Master of Business Administration"))),
            job(requiredQualifications = listOf(degree("Bachelor of Law")))
        )
        assertTrue(mapped.record.requirementAssessments!!.none {
            it.category == "DEGREE" && it.state == RequirementAssessmentState.CONFIRMED_GAP
        })
        assertTrue(mapped.record.gaps.none { it.skill.contains("DEGREE") })
    }

    @Test
    fun `matching degree stays matched`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Bachelor of Science"))),
            job(requiredQualifications = listOf(degree("Bachelor of Science")))
        )
        assertEquals(RequirementAssessmentState.MATCHED, assessment(mapped, "Bachelor of Science").state)
        assertEquals(true, mapped.record.evaluationComplete)
    }

    @Test
    fun `licence is unsupported and blocking`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(evidence("Driving licence", RequirementCategory.LICENCE))))
        val a = assessment(mapped, "Driving licence")
        assertEquals(RequirementAssessmentState.UNASSESSED, a.state)
        assertEquals("UNSUPPORTED_CATEGORY", a.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `security clearance is unsupported and blocking`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(evidence("Security clearance", RequirementCategory.SECURITY_CLEARANCE))))
        val a = assessment(mapped, "Security clearance")
        assertEquals("UNSUPPORTED_CATEGORY", a.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `empty qualification inventory stays incomplete`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(degree("Bachelor of Science"))))
        assertFalse(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.isEmpty())
    }

    @Test
    fun `unresolved qualifications excluded from all confirmed aggregates`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Master of Business Administration"))),
            job(requiredQualifications = listOf(degree("Bachelor of Law")))
        )
        assertEquals(0, mapped.record.criticalGapCount)
        assertEquals(0, mapped.record.profileStats.gapCount)
        assertEquals(0, mapped.record.qualificationRatio.gaps)
        assertEquals(1, mapped.record.qualificationRatio.matched)
        assertEquals(1, mapped.record.qualificationRatio.total)
    }

    @Test
    fun `preferred unresolved qualification is unreconciled and nonblocking`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Master of Business Administration", "PREFERRED"))),
            job(requiredQualifications = listOf(degree("Bachelor of Law", "PREFERRED")))
        )
        val a = assessment(mapped, "Bachelor of Law")
        assertEquals(RequirementAssessmentState.UNASSESSED, a.state)
        assertEquals("UNRECONCILED", a.reason)
        assertEquals("PREFERRED", a.importance)
    }

    @Test
    fun `blocking note count uses exact wording and final assessments`() {
        val mapped = map(profile(skills = emptyList()), job(requiredSkills = listOf("Kotlin")))
        val expected = mapped.record.requirementAssessments!!.count {
            it.state == RequirementAssessmentState.UNASSESSED && it.importance != "PREFERRED"
        }
        assertTrue(expected > 0)
        assertTrue(mapped.record.dataIntegrityNote.contains("Partial assessment: $expected blocking unresolved requirement(s)."))
    }

    @Test
    fun `preferred entries are excluded from blocking note count`() {
        val p = profile(qualifications = listOf(degree("Master of Business Administration", "PREFERRED")))
        val j = job(requiredQualifications = listOf(degree("Bachelor of Law", "PREFERRED")))
        val mapped = map(p, j)
        assertFalse(mapped.record.dataIntegrityNote.contains("Partial assessment:"))
    }

    @Test
    fun `qualification reclassification leaves ratio and provisional score unchanged`() {
        val p = profile(qualifications = listOf(degree("Master of Business Administration")))
        val j = job(requiredQualifications = listOf(degree("Bachelor of Law")))
        val mapped = map(p, j)
        assertEquals(1, mapped.record.qualificationRatio.total)
        assertNotNull(mapped.record.provisionalScore)
        val control = map(profile(), job())
        assertEquals(control.record.qualificationRatio.total, mapped.record.qualificationRatio.total)
        assertEquals(control.record.provisionalScore, mapped.record.provisionalScore)
    }

    @Test
    fun `note generation is idempotent`() {
        val a = map(profile(skills = emptyList()), job(requiredSkills = listOf("Kotlin")))
        val b = map(profile(skills = emptyList()), job(requiredSkills = listOf("Kotlin")))
        assertEquals(a.record.dataIntegrityNote, b.record.dataIntegrityNote)
        assertEquals(1, Regex("Partial assessment:").findAll(a.record.dataIntegrityNote).count())
    }
}
