package com.vantedge.app.data.domain

import com.vantedge.app.data.model.RequirementAssessmentState
import com.vantedge.app.data.model.UserProfile
import com.vantedge.app.w5.scoring.ClassificationStatus
import com.vantedge.app.w5.scoring.DiagnosticsSummary
import com.vantedge.app.w5.scoring.GapAnalysis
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
import org.junit.Assert.assertTrue
import org.junit.Test
import com.vantedge.app.ui.screens.ScorePresentation;

class WeakMatchPartialPresentationTest {

    private val assets = ValidationAssets(stopWords = emptySet(), keywordDictionary = emptyMap())

    private fun profile(
        skills: List<String> = listOf("Kotlin"),
        qualifications: List<RequirementEvidence> = emptyList(),
        requiredYears: Int? = 5
    ) = ValidatedProfile(
        correlationId = "ced-test",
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
        requiredQualifications: List<RequirementEvidence> = emptyList(),
        requiredYears: Int? = 5
    ) = ValidatedJob(
        correlationId = "ced-test",
        requiredSkills = requiredSkills,
        requiredQualifications = requiredQualifications,
        title = "Developer",
        keywords = requiredSkills,
        requiredYears = requiredYears,
        seniorityLevel = "senior",
        completedFields = setOf("requiredSkills", "title", "keywords", "requiredYears", "seniorityLevel"),
        isAccepted = true,
        isDegraded = false
    )

    private fun degree(text: String) = RequirementEvidence(
        originalText = text,
        category = RequirementCategory.DEGREE,
        classificationStatus = ClassificationStatus.NORMALIZED,
        importance = "MANDATORY"
    )

    private fun licence(text: String) = RequirementEvidence(
        originalText = text,
        category = RequirementCategory.LICENCE,
        classificationStatus = ClassificationStatus.NORMALIZED,
        importance = "MANDATORY"
    )

    private fun clearance(text: String) = RequirementEvidence(
        originalText = text,
        category = RequirementCategory.SECURITY_CLEARANCE,
        classificationStatus = ClassificationStatus.NORMALIZED,
        importance = "MANDATORY"
    )

    private fun preferred(text: String, category: RequirementCategory = RequirementCategory.DEGREE) = RequirementEvidence(
        originalText = text,
        category = category,
        classificationStatus = ClassificationStatus.NORMALIZED,
        importance = "PREFERRED"
    )

    private fun map(
        validatedProfile: ValidatedProfile,
        validatedJob: ValidatedJob
    ) = CompatibilityRecordMapper().map(
        scoreResult = W5ScoreEngine(assets).evaluate(
            validatedProfile,
            validatedJob,
            W5TraceContext("ced-test", "", 0L)
        ),
        profile = UserProfile(),
        normalizedProfile = NormalizedProfile(
            skills = validatedProfile.skills,
            certifications = emptyList(),
            workHistory = emptyList(),
            education = emptyList(),
            languages = emptyList(),
            summary = "",
            audit = SanitizationAudit(emptyList())
        ),
        validatedProfile = validatedProfile,
        jobTitle = validatedJob.title,
        company = "Acme",
        jobDescription = "A job description",
        roleSummary = "",
        eligibilitySummary = "",
        currentYear = 2026,
        validatedJob = validatedJob,
        diagnostics = RequirementDiagnostics(emptyList(), DiagnosticsSummary(0, 0, 0), inventory = emptyList())
    )

    @Test
    fun `weak match becomes unreconciled unassessed and blocks evaluation`() {
        val mapped = map(profile(skills = listOf("data science")), job(requiredSkills = listOf("data analysis")))
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "SKILL" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNRECONCILED", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `weak matches are excluded from confirmed gaps and counts`() {
        val mapped = map(profile(skills = listOf("data science")), job(requiredSkills = listOf("data analysis")))
        assertTrue(mapped.record.gaps.isEmpty())
        assertEquals(0, mapped.record.criticalGapCount)
        assertEquals(0, mapped.record.profileStats.gapCount)
    }

    @Test
    fun `preferred qualification is not promoted to mandatory and does not block`() {
        val mapped = map(
            profile(),
            job(requiredQualifications = listOf(preferred("Bachelor of Science")))
        )
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "DEGREE" }
        assertEquals("PREFERRED", assessment.importance)
        assertTrue(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `mandatory licence category is unsupported and never a confirmed gap`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(licence("Valid medical licence"))))
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "LICENCE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNSUPPORTED_CATEGORY", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.isEmpty())
    }

    @Test
    fun `mandatory security clearance category is unsupported and never a confirmed gap`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(clearance("Security clearance"))))
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "SECURITY_CLEARANCE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNSUPPORTED_CATEGORY", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.isEmpty())
    }

    @Test
    fun `degree evidence does not establish licence assessment`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Bachelor of Science"))),
            job(requiredQualifications = listOf(licence("Valid medical licence")))
        )
        val assessment = mapped.record.requirementAssessments!!
            .first { it.category == "LICENCE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNSUPPORTED_CATEGORY", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `degree evidence does not establish security clearance assessment`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Bachelor of Science"))),
            job(requiredQualifications = listOf(clearance("Security clearance")))
        )
        val assessment = mapped.record.requirementAssessments!!
            .first { it.category == "SECURITY_CLEARANCE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNSUPPORTED_CATEGORY", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `zero qualification inventory does not establish confirmed gap`() {
        val mapped = map(profile(), job(requiredQualifications = listOf(degree("Bachelor of Science"))))
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "DEGREE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("PROFILE_QUALIFICATION_EVIDENCE_ABSENT", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.isEmpty())
    }

    @Test
    fun `supported category with explicitly assessed absent evidence produces gap`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Master of Business Administration"))),
            job(requiredQualifications = listOf(degree("Bachelor of Law")))
        )
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "DEGREE" }
        assertEquals(RequirementAssessmentState.UNASSESSED, assessment.state)
        assertEquals("UNRECONCILED", assessment.reason)
        assertFalse(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.none { it.skill.contains("DEGREE") })
    }

    @Test
    fun `positive qualification matching remains functional`() {
        val mapped = map(
            profile(qualifications = listOf(degree("Bachelor of Science"))),
            job(requiredQualifications = listOf(degree("Bachelor of Science")))
        )
        val assessment = mapped.record.requirementAssessments!!.first { it.category == "DEGREE" }
        assertEquals(RequirementAssessmentState.MATCHED, assessment.state)
        assertTrue(mapped.record.evaluationComplete!!)
        assertTrue(mapped.record.gaps.isEmpty())
    }

    @Test
    fun `resolved ratio excludes unresolved requirements`() {
        val mapped = map(
            profile(skills = listOf("data science", "Kotlin")),
            job(requiredSkills = listOf("data analysis", "Kotlin"))
        )
        // "data science" weak vs "data analysis"; "Kotlin" matched.
        assertEquals(1, mapped.record.qualificationRatio.total)
        assertEquals(1, mapped.record.qualificationRatio.matched)
        assertEquals(0, mapped.record.qualificationRatio.gaps)
        assertEquals(0, mapped.record.profileStats.gapCount)
        assertFalse(mapped.record.evaluationComplete!!)
    }

    @Test
    fun `repeated mapping does not duplicate partial note`() {
        // Mapping is pure; same input yields identical note exactly once.
        val a = map(profile(skills = listOf("data science")), job(requiredSkills = listOf("data analysis")))
        val b = map(profile(skills = listOf("data science")), job(requiredSkills = listOf("data analysis")))
        listOf(a, b).forEach { mapped ->
            val occurrences = Regex("Partial assessment:").findAll(mapped.record.dataIntegrityNote).count()
            assertEquals(1, occurrences)
            assertTrue(mapped.record.dataIntegrityNote.contains("blocking unresolved requirement(s)."))
        }
    }

    @Test
    fun `provisional score remains available where W5 permits it`() {
        val mapped = map(
            profile(skills = listOf("data science")),
            job(requiredSkills = listOf("data analysis"), requiredYears = null)
        )
        assertFalse(mapped.record.evaluationComplete!!)
        // W5 provisional score is expected to be present since SkillMatch is measured.
        assertTrue(mapped.record.provisionalScore != null)
    }
}
