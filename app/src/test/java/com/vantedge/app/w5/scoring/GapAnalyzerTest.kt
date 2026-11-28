package com.vantedge.app.w5.scoring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GapAnalyzerTest {

    private val assets = ValidationAssets(
        stopWords = emptySet(),
        keywordDictionary = emptyMap()
    )

    private fun profile(skills: List<String>): ValidatedProfile = ValidatedProfile(
        correlationId = "pref-gap",
        skills = skills,
        roles = emptyList(),
        currentTitle = null,
        experienceYears = 0,
        seniorityLevel = null,
        completedFields = emptySet(),
        isAccepted = true,
        isDegraded = false
    )

    private fun job(requiredSkills: List<String>): ValidatedJob = ValidatedJob(
        correlationId = "job-gap",
        requiredSkills = requiredSkills,
        title = "Test Job",
        keywords = emptyList(),
        requiredYears = null,
        seniorityLevel = null,
        completedFields = emptySet(),
        isAccepted = true,
        isDegraded = false
    )

    // CED-2.4.1: five boundary cases.
    @Test
    fun belowPoint3IsMissing() {
        val ga = GapAnalyzer.analyze(profile(listOf("one")), job(listOf("Two Three Four Five")), assets)
        assertEquals(listOf("Two Three Four Five"), ga.missing)
        assertTrue(ga.weak.isEmpty())
        assertTrue(ga.matched.isEmpty())
    }

    @Test
    fun exactlyPoint3IsWeak() {
        val ga = GapAnalyzer.analyze(profile(listOf("Python")), job(listOf("Python Go")), assets)
        assertEquals(listOf("Python Go"), ga.weak)
        assertTrue(ga.missing.isEmpty())
    }

    @Test
    fun betweenPoint3AndPoint6IsWeak() {
        val ga = GapAnalyzer.analyze(profile(listOf("java developer")), job(listOf("java")), assets)
        assertEquals(listOf("java"), ga.weak)
        assertTrue(ga.missing.isEmpty())
    }

    @Test
    fun exactlyPoint6IsWeak() {
        val ga = GapAnalyzer.analyze(profile(listOf("python programming")), job(listOf("python")), assets)
        assertEquals(listOf("python"), ga.weak)
    }

    @Test
    fun abovePoint6IsMatched() {
        val ga = GapAnalyzer.analyze(profile(listOf("Data Science")), job(listOf("Data Science")), assets)
        assertTrue(ga.matched.any { it.name == "Data Science" })
        assertTrue(ga.weak.isEmpty())
        assertTrue(ga.missing.isEmpty())
    }

    @Test
    fun jaccard_disjointSetsReturnZero() {
        assertEquals(0.0, GapAnalyzer.jaccard(setOf("a"), setOf("b")), 0.0)
    }

    @Test
    fun jaccard_identicalSetsReturnOne() {
        assertEquals(1.0, GapAnalyzer.jaccard(setOf("a", "b"), setOf("a", "b")), 0.0)
    }
}
