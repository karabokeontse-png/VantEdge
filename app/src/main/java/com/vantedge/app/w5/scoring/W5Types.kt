package com.vantedge.app.w5.scoring

data class W5TraceContext(
    val correlationId: String,
    val inputHash: String,
    val timestamp: Long
)

data class ValidatedProfile(
    val correlationId: String,
    val skills: List<String>,
    val qualifications: List<RequirementEvidence> = emptyList(),
    val roles: List<String>,
    val currentTitle: String?,
    val experienceYears: Int,
    val seniorityLevel: String?,
    val completedFields: Set<String>,
    val isAccepted: Boolean,
    val isDegraded: Boolean
)

data class ValidatedJob(
    val correlationId: String,
    val requiredSkills: List<String>,
    val requiredQualifications: List<RequirementEvidence> = emptyList(),
    val title: String,
    val keywords: List<String>,
    val requiredYears: Int?,
    val seniorityLevel: String?,
    val completedFields: Set<String>,
    val isAccepted: Boolean,
    val isDegraded: Boolean
)

data class W5Input(
    val profile: ValidatedProfile,
    val job: ValidatedJob,
    val trace: W5TraceContext
)

data class ScoreResult(
    val correlationId: String,
    val totalScore: Double,
    val confidence: Double,
    val axisScores: List<AxisScore>,
    val breakdown: ScoreBreakdown,
    val gapAnalysis: GapAnalysis,
    val hints: RecommendationHints,
    val trace: W5TraceContext,
    val unknownAxes: List<String> = emptyList(),
    val provisionalTotalScore: Double? = null
) {
    val isComplete: Boolean get() = unknownAxes.isEmpty()
}

data class AxisScore(
    val axisName: String,
    val score: Double,
    val isMeasured: Boolean = true
)

data class ScoreBreakdown(
    val axisBreakdowns: List<AxisBreakdown>
)

data class AxisBreakdown(
    val axisName: String,
    val score: Double,
    val weight: Double,
    val contributingFactors: List<Factor>
)

data class Factor(
    val field: String,
    val value: String,
    val contribution: Double
)

data class MatchEvidence(
    val name: String,
    val similarity: Double
)

data class QualificationGap(
    val required: RequirementEvidence,
    val isMatched: Boolean,
    val matchedProfileEvidence: RequirementEvidence?
)

data class GapAnalysis(
    val missing: List<String>,
    val weak: List<String>,
    val matched: List<MatchEvidence>,
    val qualificationGaps: List<QualificationGap> = emptyList(),
    val unassessed: List<UnassessedRequirement> = emptyList()
)

enum class UnassessedReason {
    PROFILE_SKILL_EVIDENCE_ABSENT,
    PROFILE_QUALIFICATION_EVIDENCE_ABSENT,
    TAXONOMY_MISS,
    UNSUPPORTED_CATEGORY,
    PREFERENCE_NOT_ASSESSED,
    WEAK_LEXICAL_MATCH,
    UNRECONCILED
}

data class UnassessedRequirement(
    val text: String,
    val reason: UnassessedReason
)

data class RecommendationHints(
    val hints: List<String>
)

data class ValidationAssets(
    val stopWords: Set<String>,
    val keywordDictionary: Map<String, List<String>>
)

data class AdaptedW5Input(
    val profile: ValidatedProfile,
    val job: ValidatedJob
)
