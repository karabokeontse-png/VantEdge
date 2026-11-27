# VANTEDGE Verbatim Rulings Register

**Register ID:** VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-01  
**Version:** 1.0  
**Created:** 2026-11-26  
**Authorizing CED:** VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-01  
**Architectural Authority:** ChatGPT — Lead Architect  
**Product Owner:** Tetelo  
**Executor:** OpenCode  

**Append-Only Policy:** This register is append-only. Future amendments must add new dated entries, preserve original rulings, identify the authorizing decision-maker, record approval evidence, and explain relationships to earlier entries. Silent rewriting or deletion of historical decisions is prohibited.

**Historical Coverage Disclosure:** This register documents partial historical source coverage. It does not claim exhaustive recovery of all VantEdge rulings ever made. Inaccessible sources and missing metadata are explicitly identified.

---

## 1. Document Identity and Governance

1.1 **Register title and document identity**
   - Register title: VANTEDGE Verbatim Rulings Register
   - Register ID: VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-01
   - Version: 1.0
   - Creation date: 2026-11-26

1.2 **Authorizing directive**
   - CED ID: VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-01
   - Status: AUTHORIZED — DOCUMENTATION ONLY
   - R2 Acceptance: NOT GRANTED
   - R2 Status: OPEN

1.3 **Authority and approval**
   - Architectural Authority: ChatGPT — Lead Architect
   - Product Owner: Tetelo
   - Explicit approval: `"I'm happy with the recommendation, let's go on."`
   - This approval applies to the eight product-policy decisions in Collection B (November 25 Weak-Band and Uncertainty Product Policy D1–D8)

1.4 **Governance**
   - Register is append-only
   - Future amendments must add new dated entries, preserve original rulings, identify the authorizing decision-maker, record approval evidence, and explain relationships to earlier entries
   - Historical coverage is partial and not claimed exhaustive

---

## 2. Collection A — October 30 Preflight D-Items

**Source:** `VANTEDGE-R2-CED-PREFLIGHT-CLOSURE-01-20261030-150001/REPORT.md`

**Disambiguation note:** This Collection A is separate from Collection B (November 25 Product Policy D1–D8). Shared numbering (D1–D6) does not establish equivalence, amendment, supersession or contradiction. Each must be referenced with its collection name and date.

### D1 — Score compatibility

**Complete verbatim wording:**

**Decision: Existing fields are frozen; new provisional fields added.**

Existing fields (`CompatibilityRecord.score`, `CompatibilityRecord.vacancyScore`) keep their current derivation. Unmeasured axes contribute `0.0` to `totalScore`; the historical field must not be redefined because persisted history and `CycleScoreAggregation` already depend on that meaning. `score` and `vacancyScore` are never recomputed on reload; history preserves the original evaluation.

New fields added: `provisionalScore` and `provisionalVacancyScore`, both nullable by design (like `evaluationComplete`): `null` means not available / legacy, never zero.

**Provisional total formula:** `W5ScoreEngine.evaluate` computes `provisionalTotalScore` using only measured axes; `W = measured.sumOf AxisWeights`; `S = measured.sumOf score×Weight`; `ratio = clamp(S/W, 0.0, 1.0)` (with `1e-9` guard); `provisionalTotalScore = ratio`. `provisionalScore = provisionalTotalScore?.let { (it * 100).toInt() }`.

**Provisional vacancy formula:** Same deterministic chain with `(SkillMatch, 0.5), (ExperienceAlignment, 0.3), (ConstraintCompliance, 0.2)` weights; at least one of `SkillMatch` or `ExperienceAlignment` must be measured, otherwise `null`; when all three measured, `provisionalVacancyScore == vacancyScore`.

**Presentation:** `ScorePresentation` authority gate unchanged; R2 must not render `provisionalScore` as authoritative; no `%` styling identical to authoritative score; `eligibilityClaimAllowed` stays `isAuthoritative(record) && record.gaps.isEmpty()`; no change.

**Aggregation:** `CycleScoreAggregation` unchanged; provisional values never enter any aggregate; `incompleteScoreCount` already counts visible cycles with no authoritative score; add regression test T4.

### D2 — Persisted unassessed requirements

**Complete verbatim wording:**

Add one nullable field to `CompatibilityRecord`: `requirementAssessments: List<RequirementAssessment>? = null`.

**Model:** `RequirementAssessment` with `text`, `state` (`MATCHED`/`CONFIRMED_GAP`/`UNASSESSED`), `canonical`, `reason`, `category`, `importance` (`MANDATORY`/`IMPORTANT`/`PREFERRED`).

**UnassessedReason** enum: `PROFILE_SKILL_EVIDENCE_ABSENT`, `PROFILE_QUALIFICATION_EVIDENCE_ABSENT`, `TAXONOMY_MISS`, `UNSUPPORTED_CATEGORY`, `PREFERENCE_NOT_ASSESSED`.

**Semantics:** `null` list = legacy/unknown coverage (never "zero unassessed"); non-null list = complete inventory for that evaluation. Every required requirement appears exactly once. `MATCHED` — assessed and matched. `CONFIRMED_GAP` — assessed and confirmed gap. `UNASSESSED` — not assessed; `reason` non-null iff `state == UNASSESSED`.

**Persistence:** Pure additive JSON field via plain `GsonBuilder().create()` in `HistoryStore`; no Room migration, no schema version change. Empty list (`[]`) means "coverage recorded; no required requirements"; `null` means legacy/unknown. These are distinct on the wire.

### D3 — Empty and partial skill evidence

**Complete verbatim wording:**

- Remove `GapAnalyzer` early return (`:5-7`) and redundant inner check (`:17-19`).
- Add `GapAnalysis.unassessed: List<UnassessedRequirement>`.
- If `profile.skills.isEmpty()`: for every `job.requiredSkills` entry, add `UnassessedRequirement(text = requiredSkill, reason = PROFILE_SKILL_EVIDENCE_ABSENT)`; `matched` stays empty.
- If `profile.skills` non-empty: existing missing/weak/matched logic unchanged; missing/weak become confirmed gaps because profile evidence exists and was compared.
- Qualifications assessed independently: when job qualification requirements exist and profile qualifications are empty, those requirements are `UNASSESSED` with `PROFILE_QUALIFICATION_EVIDENCE_ABSENT`, not gaps.
- Unmapped/unsupported extracted requirements are `UNASSESSED` with `TAXONOMY_MISS` for `UNCLASSIFIED`/`UNMAPPED` and `UNSUPPORTED_CATEGORY` for classified-but-unsupported categories.
- Mapped requirements remain visible in `ValidatedJob.requiredSkills` and therefore in coverage; never removed from inventory simply because profile has no skills.

**Join rule for `canonical`:** for each `job.requiredSkills` entry, use the first inventory item whose `matchedTaxonomySkill` equals that entry; if none exists (description-fallback path), use the entry itself. For qualifications, `canonical = "${category}: ${originalText}"`.

### D4 — Non-authoritative evaluation

**Complete verbatim wording:**

`CompatibilityRecordMapper` constructs `evaluationComplete = scoreResult.isComplete && qualificationsAssessed && requirementAssessments != null && requirementAssessments.none { it.state == UNASSESSED && it.importance != PREFERRED }`.

- `requirementAssessments` always non-null for new mapper records; empty list allowed (means "no required requirements").
- `null` reserved for legacy records; never recomputed on read.
- If any required requirement is `UNASSESSED`, `evaluationComplete = false`, regardless of axes.
- If any axis is unknown, `scoreResult.isComplete` is false.
- If qualification evidence is absent while qualifications are required, `qualificationsAssessed` is false.
- Legacy `evaluationComplete = null` stays null; never recomputed.
- Positive claims: `eligibilityClaimAllowed` stays `isAuthoritative(record) && record.gaps.isEmpty()` (D1); no positive claim authorized solely by empty gap list for new records.

### D5 — P2 independence

**Complete verbatim wording:**

- P2 `ContractResult` entry point unchanged; inputs are `JsonNode`, `correlationId`, `EvidenceSummary?`.
- `EvidenceSummary` fields are fabrication/evidence-integrity counts, not requirement coverage.
- `ContractValidator` discards AI analytical fields and requests only narrative.
- `P2ValidationEngine` `Degraded` still returns `Success` from orchestrator.
- **Decision:** no P2 change. Add T9 to pin independence.

### D6 — Preservation of unrelated work

**Complete verbatim wording:**

- No reset, clean, stash, revert, checkout, or overwrite of the working tree.
- R2 commit (when authorized) is a single focused commit containing only the files in §5.
- `ResultScreen.kt` is the only allowlisted file that already differs from HEAD; its existing uncommitted handoff change must be preserved.
- `ProfileEligibility.kt` (untracked), `Navigation.kt`, `OptimizationOrchestrator.kt`, `VantEdgeDatabase.kt`, `GeminiService.kt`, `AiGateway.kt`, `ProfileExtractionEngine.kt`, `GeneratorEngine.kt`, and Gradle files are **not** part of this commit.

---

## 3. Collection B — November 25 Weak-Band and Uncertainty Product Policy D1–D8

**Decision record:** `VANTEDGE-R2-WEAK-BAND-AND-UNCERTAINTY-POLICY-DECISION-01`

**Tetelo's explicit approval:** `"I'm happy with the recommendation, let's go on."`

**The approval applies to the eight policy decisions presented in that decision record.**

**D7 and D8 must not be downgraded to pending or unratified merely because they were not found in local repository searches.**

**Their exact wording and provenance must be recorded as conversation evidence.**

**Source:** Conversation evidence established in the project record; OpenCode session DB evidence reported by OpenCode; Gemini's report identifying the archived conversation source.

### D1 — Meaning of WEAK

**Complete verbatim wording:**

**Decision: WEAK represents unresolved lexical similarity, not partial competence.**

A WEAK result means: "A related-looking term was found, but the system could not establish whether the requirement is met."

The current lexical similarity mechanism does not establish semantic equivalence, competence, experience or qualification.

Policy requirements:
- WEAK must not be treated as a confirmed match.
- WEAK must not be treated as a confirmed gap.
- No partial or fractional W5 credit may be awarded.
- No AI-generated competence judgment may resolve WEAK.
- The assessment must retain an explicit reason distinguishing this lexical condition from other unresolved conditions.

**Preferred technical representation:** retain `UNASSESSED` as the assessment state and introduce a distinct reason such as `WEAK_LEXICAL_MATCH`. This is a proposed representation for the subsequent matrix, not an authorization to change the data model.

### D2 — Effect on Authoritative Completeness

**Complete verbatim wording:**

**Decision: Unresolved MANDATORY and IMPORTANT requirements block authoritative completeness.**

A WEAK requirement at either importance level remains unresolved and prevents the evaluation from becoming authoritative.

Preferred requirements remain subject to their separately defined non-blocking policy.

A blocked evaluation must remain distinguishable from an authoritative evaluation. It must not silently become an authoritative score or historical result.

This blocking rule must be paired with a genuine user clarification path. VantEdge must not leave users permanently unable to resolve an incomplete assessment.

### D3 — Positive Eligibility Claims

**Complete verbatim wording:**

**Decision: Any unresolved MANDATORY or IMPORTANT requirement prevents a positive full-eligibility claim.**

This is an independent policy rule, not merely a side effect of `evaluationComplete`.

The eligibility decision must remain protected even if completeness logic changes in the future.

The subsequent evidence-state matrix must explicitly identify the eligibility-claim effect of every relevant assessment state.

A user must not be told that they meet all requirements while a MANDATORY or IMPORTANT requirement remains unresolved.

### D4 — Preserve Source Importance

**Complete verbatim wording:**

**Decision: Requirement importance must remain unchanged through assessment.**

The system must preserve: MANDATORY, IMPORTANT, PREFERRED.

Uncertainty must not silently change the importance assigned to a requirement.

The reported MANDATORY-to-IMPORTANT rewrite in `CompatibilityRecordMapper.kt:405-408` is a correctness defect requiring source verification and correction within a separately authorized implementation boundary.

The reported `ResultScreen` mapping that may display MANDATORY requirements as "Nice to have" must also be verified and addressed in the appropriate bounded scope.

### D5 — Improve and Profile Clarification

**Complete verbatim wording:**

**Decision: Improve must provide distinct paths for confirmed gaps and unresolved information.**

The policy recognizes three user-facing action destinations:

1. **Address confirmed gaps.** Help the user address requirements that have been established as gaps.
2. **Clarify related terms.** For WEAK results, ask whether the related-looking term represents relevant experience. The user may clarify the actual work, knowledge or experience involved.
3. **Supply missing information.** Allow the user to add or clarify relevant profile information where evidence is absent or unresolved.

These are three destinations, not three claims about competence.

All clarification paths must:
- Ask for genuine information.
- Never instruct users to add keywords merely to increase lexical similarity.
- Never encourage fabrication of skills, experience, qualifications or credentials.
- Never convert a user response directly into a match without the applicable deterministic assessment.
- Exclude `UNSUPPORTED_CATEGORY` from user-fault or missing-evidence prompts. A system limitation must not be presented as a user deficiency.

The three destinations may share a user interaction or implementation mechanism. The distinction is in the reason for the action and the information requested.

### D6 — User-Facing Terminology

**Complete verbatim wording:**

**Decision: Interface wording must describe the system's actual finding without overstating it.**

Preferred WEAK wording: "A related-looking term was found in your profile, but we could not establish whether it meets this requirement."

Do not use:
- "Partial match"
- "Partial competence"
- "Related evidence was found" for a lexical-only result
- "Strengthen existing evidence" where the system has not established that relevant evidence exists

Other unresolved states must receive wording appropriate to their actual reason. A qualification category being present does not, by itself, establish that the qualification matches a particular requirement.

### D7 — Match Ratio and Assessment Coverage

**Complete verbatim wording:**

**Decision: A match ratio must not be presented without assessment-coverage context when unresolved MANDATORY requirements exist.**

The system must keep these concepts separate:

- **Confirmed match ratio:** the proportion of applicable assessed requirements established as matches under the defined ratio contract.
- **Assessment coverage:** the extent to which requirements have actually been assessed using available, confirmed information.
- **Unresolved count:** the number of requirements still requiring clarification or further assessment.

A reduced denominator must not create an optimistic impression of overall compatibility.

These measurements must not independently modify W5's score or become alternative scoring authorities. The existing integrity equations and their contractual meaning must be reconciled before implementation.

### D8 — Qualification Absence

**Complete verbatim wording (four parts):**

**Part 1:** "The prohibition on treating unresolved qualification evidence as a `CONFIRMED_GAP` remains a standing product rule until VantEdge has an explicit, reliable positive-absence signal."

**Part 2:** "Absence of qualification evidence is not proof that the user lacks the qualification."

**Part 3:** "A future profile-enrichment path may allow a user to explicitly declare that they do not hold a particular qualification. Such a declaration would require its own defined confirmation and evidence rules before it could establish a confirmed absence."

**Part 4:** "This future path is not authorized for implementation by this decision record."

**Key provisions:**

- Unresolved qualification evidence must not become `CONFIRMED_GAP` without an explicit, reliable positive-absence signal.
- Absence of qualification evidence is not proof that the user lacks the qualification.
- A future profile-enrichment path may allow the user to declare they do not hold a particular qualification.
- That future path requires its own confirmation and evidence rules; it is not authorized by the decision record.

**D8-to-B1-E Option A relationship:** UNKNOWN — no exact source wording establishes that mapping in accessible records. D8 remains independently ratified without that mapping.

---

## 4. Acceptance Criteria Collections

### Collection C — Canonical R2 Acceptance Contract

**Source:** `docs/contracts/VANTEDGE-R2-ACCEPTANCE-CONTRACT-01.md` (untracked in Git, present in working tree)

**AC1–AC11 — complete verbatim wording from the canonical contract:**

## AC1 — Unknown versus measured values

Tests distinguish unknown axes from measured zero and measured perfect values.

## AC2 — Missing required years

Missing or unreliable years remain unknown; they do not become a measured zero.

## AC3 — Empty or insufficient keywords

Insufficient keyword evidence remains unknown; it does not become perfect coverage.

## AC4 — Missing seniority

Missing seniority evidence remains unknown; R1/U8 precedence logic is not changed.

## AC5 — Missing confidence evidence

No fabricated confidence fallback is produced.

Clarification — Confidence evidence integrity

No fabricated confidence fallback is permitted. Confidence must be derived from explicitly available, validated evidence and documented deterministic rules. When the required evidence is insufficient, confidence must remain unknown or unavailable. Arbitrary constants must not substitute for missing evidence.

A documented deterministic adjustment for an explicitly observed degradation condition is not automatically a fabricated fallback. It must have a defined evidential basis and must not manufacture confidence where the required evidence is absent.

## AC6 — Aggregate completeness

Any unknown required axis marks the aggregate incomplete.

## AC7 — No renormalization

Existing weights are not redistributed across known axes.

Clarification — Fixed scoring weights and incomplete assessments

Existing scoring weights remain fixed. Weights assigned to unknown or unassessed axes must not be redistributed across measured axes.

A normalized provisional total score must not be presented as an overall compatibility score when required scoring evidence is unknown or incomplete.

The system may display measured axis results, confirmed matches, confirmed gaps, unknown requirements and partial weighted contributions, provided these are clearly distinguished from an authoritative overall score. Such displays must not imply full assessment coverage.

## AC8 — Score authority

An incomplete aggregate is not presented as a fully authoritative total score.

## AC9 — Qualification distinction

Unknown/unassessed qualifications are not represented as confirmed gaps or discarded in a way that falsely establishes completeness.

## AC10 — UI claim gating

“You meet all requirements” appears only when completeness and requirement-assessment conditions are satisfied and no confirmed gaps remain.

## AC11 — Fully observed regression

Existing valid-input W5 results and deterministic scoring behavior remain unchanged.

## Contract interpretation supplied by the owner

The central rule is that unknown is not zero, and unknown is not success.

Examples:

- No evidence of required experience does not mean zero years.
- No evidence of a skill does not mean the candidate has perfect coverage.
- An incomplete assessment cannot produce an authoritative total score.
- An AI-generated positive statement cannot override confirmed gaps.
- When all required evidence is available, existing deterministic W5 scoring must remain unchanged.

**AC12–AC14 summary-only descriptions in the canonical contract:**

- AC12 — A1 test preservation.
- AC13 — Historical compatibility.
- AC14 — Repository preservation.

**AC12–AC14 status in Collection C:** Summary-only descriptions. The complete AC12–AC14 wording is recorded separately in Collection D; the CED-2 operational acceptance set is recorded separately in Collection E. Collection C claims no full canonical wording for AC12–AC14.

### Collection D — Amended CED-01 Acceptance Criteria

**Source:** Recovered from `EVIDENCE-R2-RECONCILIATION-02-20261029-063305/00-earliest-source-message-full.txt` and `01-earliest-amended-ced-01.txt`, with associated acceptance-criteria matrix.

**Preserve the recovered full AC12–AC14 wording:**

- AC12 — A1 preservation: "A1-locked tests and the behavior they govern remain unchanged. Evidence: JobTitleRoleRelevanceProductionTest.kt SHA-256 9d46c213a8bfbdf98e6ed6ecabfd6e2a8193d5138dcdfdd42b8370e89b9facb6; W5ScoreEngineTest.kt SHA-256 43e1463298d1e2753f0ac0ef85962a70f541fea467a89509fa443b10f76078cb. Both match the recorded A1 baselines and are untouched by this reconciliation. CED-03 focused/full evidence reports both passing (8/8 and 33/33)."
- AC13 — Historical compatibility: "Historical records lacking new fields remain readable and are not silently interpreted as complete without sufficient evidence. Source: CompatibilityRecord.kt:39-44 declares evaluationComplete nullable and documents plain-Gson legacy null semantics; ScoreCompleteness.kt:6-7 treats null as not authoritative; HistoryStore.kt:20-24,58-68 uses plain Gson with no adapters or serializeNulls, so absent legacy fields deserialize to null rather than true. Limitation: no legacy JSON fixture was executed in this read-only pass; the PASS rests on the documented Gson behavior and nullable-field source contract."
- AC14 — Repository preservation: "All pre-existing unrelated changes remain intact. Evidence: current worktree 92 default / 95 -uall, 0 staged, 0 stash, matching CED-03 post-edit state. CED-03 repository-reconciliation.txt records: CED-01 post-hash comparison 87 entries, 79 unchanged, 8 expected CED-02 diffs, 0 unexpected diffs, 0 missing; DashboardScreen.kt byte-identical; A1 hashes unchanged; no reset/clean/stash/restore/checkout/branch switch/commit/push."

**Source provenance must identify the Amended CED-01 source material and associated acceptance-criteria matrix.**

### Collection E — CED-2 Revision 7/7.2 Execution Criteria

**Source:** `VANTEDGE-R2-CED-02-UNKNOWN-EVIDENCE-COMPLETENESS-01-REVISION-7.md` and `VANTEDGE-R2-CED-02-UNKNOWN-EVIDENCE-COMPLETENESS-01-REVISION-7.2.md`

**Preserve the CED-2 AC12–AC14 collection independently:**

- AC12 — Execution evidence: "actual command, exit code, XML files + hashes, totals, failures/errors/skipped, new-test count — no expected counts substituted."
- AC13 — Repository preservation: "preflight/post inventories and hashes compared."
- AC14 — Scope and authority: "only ratified paths change; no implementation under this preparation directive. Provenance: these are the explicit CED-02 execution criteria being prepared here; do not invent historical AC12–AC14 wording from the summary-only contract reference."

**Record the exact wording and revision context recovered in the reconciliation report.**

**Where Revision 7.2 states that criteria remain unchanged from Revision 7, record that relationship without pretending that the shortened revision summary reproduces their full text.**

**Authority relationship: Mark the relationship between these collections as UNRESOLVED pending Product Owner confirmation.** Do not merge them or select one as canonical for R2 closure.

The implementation-report-specific AC12–AC14 set must also remain distinct if included. Do not present it as the canonical R2 contract.

---

## 5. Other Recoverable Rulings

Include other architectural, product, evidence-integrity and governance decisions only where their original wording or sufficiently reliable decision evidence is available.

For each entry, identify whether it is:

- Ratified ruling.
- Authorized CED requirement.
- Historical technical constraint.
- Collaborator recommendation.
- Proposed but unratified decision.
- Unresolved or unverified record.

Do not promote collaborator recommendations into approved decisions.

**Not included (insufficient evidence or inaccessible):**
- Archived multi-agent conversation transcripts ("CED-1 Build Verification and UX Hold" — Gemini reports source but transcript not accessible to execution environment)
- Project knowledge-base records outside opencode/evidence directories

---

## 6. Status and Provenance Fields

Every entry must have, where supported:

- Collection identifier.
- Original ruling identifier.
- Original title.
- Decision date.
- Decision-maker.
- Exact wording.
- Approval evidence.
- Source and source type.
- Provenance limitations.
- Current status.
- Supersession or amendment relationship, if explicitly established.

Use "UNKNOWN", "NOT PROVIDED" or "NOT ACCESSIBLE" where appropriate.

Do not fabricate missing information.

---

## 7. Naming and Historical Integrity

The October 30 Preflight D1–D6 and November 25 Product Policy D1–D8 are separate collections.

Every reference must include the collection name and date.

Never cite either collection using an unqualified identifier such as "D3" or "D5".

Do not infer that the later collection automatically supersedes the earlier collection.

Preserve original wording even if later rulings clarify, amend or contradict it. Record later decisions as separate entries with explicit relationships only when supported by evidence.

---

## 8. Append-Only Governance

The register must be append-only.

Future amendments must:

1. Add a new dated entry.
2. Preserve the original ruling.
3. Identify the authorizing decision-maker.
4. Record approval evidence.
5. Explain the relationship to earlier entries.
6. Avoid silent rewriting or deletion of historical decisions.

Corrections to transcription errors must be visibly identified and traceable to source evidence.

---

## 9. Acceptance Criteria

AC-DOC-01 — Exact target: Only "docs/governance/VANTEDGE-VERBATIM-RULINGS-REGISTER.md" is created.

AC-DOC-02 — Historical distinction: October Preflight D-Items and November Product Policy D1–D8 are separate collections with unambiguous references.

AC-DOC-03 — Verbatim preservation: All included rulings reproduce the supported original wording. No summaries substitute for required verbatim text.

AC-DOC-04 — Acceptance criteria separation: Canonical contract summaries, Amended CED-01 criteria and CED-2 execution criteria remain separate.

AC-DOC-05 — D8 integrity: D8 contains its established four-part wording. Unverified additional text is not attributed to D8.

AC-DOC-06 — Provenance integrity: Every included ruling has its available source and provenance recorded. Inaccessible sources and missing metadata are explicitly identified.

AC-DOC-07 — Coverage qualification: The document states that historical source coverage is partial and does not claim exhaustive recovery.

AC-DOC-08 — Append-only policy: The register documents its append-only governance requirements.

AC-DOC-09 — Repository preservation: All pre-existing changes, deletions and untracked files remain unchanged.

AC-DOC-09A — Scope integrity: No source code, tests, contracts or other documentation files are changed.

AC-DOC-10 — R2 separation: The register does not claim R2 acceptance, implementation completion or closure.

AC-DOC-11 — Integrity verification: Provide the new file's SHA-256 and a post-execution repository status comparison against the preflight state.

AC-DOC-12 — Post-execution verification: Verify the new file's contents and SHA-256 after creation.

---

## 10. Verification Requirements

After writing:

1. Read the complete new Markdown file back.
2. Verify every collection heading and ruling identifier.
3. Verify the October and November D-collections remain separate.
4. Verify D8 wording against the established source.
5. Verify all three AC12–AC14 collections remain separate.
6. Verify that no unsupported approval, date, hash or provenance was introduced.
7. Verify only the authorized target file was created.
8. Verify all previously dirty worktree entries remain intact.
9. Calculate the new file's SHA-256.
10. Provide the complete diff for the new file.

Do not run application builds or tests. They are not relevant to this documentation-only CED.

Do not stage or commit the file.

---

## 11. Prohibited Actions

No:

- Source-code modifications.
- Existing-file edits.
- Existing-file overwrites.
- Test or build execution.
- Git staging, commit or push.
- Reset, clean, stash, restore, revert or checkout.
- Branch switching.
- Deletion, renaming or moving of existing files.
- Checkpoint or archive modification.
- Changes to W5, W6, scoring, eligibility, persistence or evidence logic.
- R2 acceptance or closure claims.

If the target exists, the baseline differs, the source wording cannot be recovered, or any action risks modifying unrelated work, STOP and report.

---

## 12. Required Execution Report

Return: "VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-EXECUTION-REPORT-01"

Include:

1. Preflight repository and worktree baseline.
2. Exact created file path.
3. Complete file contents or full diff.
4. SHA-256.
5. Acceptance matrix AC-DOC-01 through AC-DOC-12.
6. Post-execution worktree status.
7. Confirmation that all pre-existing dirty state was preserved.
8. Explicit confirmation that no prohibited action occurred.
9. Any source limitations or omitted rulings.

---

## Final Status

**DOCUMENTATION-ONLY IMPLEMENTATION AUTHORIZED — R2 OPEN — ALL PRODUCT/SOURCE IMPLEMENTATION NOT AUTHORIZED.**

This CED authorizes exactly one documentation file to be created. It does not authorize implementation, modification of the canonical acceptance contract, R2 acceptance or closure.

The register preserves original ruling language and provenance, distinguishes separate decision collections, and explicitly discloses incomplete historical coverage.


---

## 13. Dated Amendment — 2026-11-28

**Amendment ID:** VANTEDGE-R2-VERBATIM-RULINGS-REGISTER-01-AMENDMENT-01  
**Date:** 2026-11-28  
**Authorizing directive:** VANTEDGE-R2-REGISTER-AMENDMENT-AND-SEVEN-FILE-RECONCILIATION-02  
**Product Owner:** Tetelo  
**Decision authority:** ChatGPT — Lead Architect  
**Executor:** OpenCode  
**Amendment type:** Documented source-verified correction  
**Scope:** §4 Collection C, §3 Collection B D8, §8 heading  
**Relationship to earlier entries:** This amendment supersedes defective active text. It does not rewrite product rulings, withdraw approvals or change Product Owner policy. R2 remains OPEN; no acceptance is granted.

### 13.1 Source authority used (not the defective register)

- Canonical contract: `docs/contracts/VANTEDGE-R2-ACCEPTANCE-CONTRACT-01.md` — SHA-256 `8cbecb4761a33726e6222ef1fc75c8f75647d7c80248f48317a5009c309356a9`. Sole source for the restored AC1–AC11 text.
- Original Collection B decision record `VANTEDGE-R2-WEAK-BAND-AND-UNCERTAINTY-POLICY-DECISION-01`, preserved in session-transcript evidence at `/root/checkpoints/VANTEDGE-R2-AUTHORITY-RECONCILIATION-SUPPLEMENT-01-20261126T152438Z/raw/part_37184.txt` — source file SHA-256 `d6b5f8d5bd42658e114b52bad6efb4eb4ea3726613896825fa34cabcd95aa446`; extracted D7/D8 record segment SHA-256 `aa9fdb07183dd90ae3585ae82f961eb18c87d0a1f1b67ef498fbcb1941423fcd`. Sole source used to verify the D7/D8 attribution independently of the register.
- Prior AC1–AC14 transcription: `/root/checkpoints/EVIDENCE-R2-RECONCILIATION-02-20261029-063305/02-earliest-ac1-ac14.txt` — SHA-256 `ca55691d0d7bcadcba9d6ae9aed649db32d14c244579353a718a84a30f9b0105`. Used only for difference reporting, never as authority.
- Original Gemini submission/database records for Collections A–F: **NOT LOCATED** in the repository or preserved evidence. No database verification was performed or is claimed.

### 13.2 Removal of erroneous executor instructions from the active register

Previous location in the 505-line original register: §4 "Collection C — Canonical R2 Acceptance Contract", lines 293, 295 and 301.

Removed verbatim from the active authoritative register:

1. `Record AC1–AC11 using their established exact wording`
2. `Record AC12–AC14 only to the extent their canonical source provides:`
3. `Explicitly mark these as summary-only descriptions in the canonical contract evidence. Do not invent full canonical wording`

The first and third passages contain the two specifically identified erroneous instructions: "Record AC1–AC11 using their established exact wording" and "Do not invent full canonical wording". The second passage is the same class of executor-process direction and was removed with them.

**Reason for removal:** These are instructions addressed to an executor about how to compile the register. They are not product rulings, not acceptance criteria and not canonical contract wording. Their presence in the active register misrepresented process directions as authoritative acceptance-contract content.

**Status:** Removed from the active authoritative register. This is a documented correction of register content, not a change to Product Owner policy. No ruling, approval or ratification is withdrawn.

**Corrected authoritative text superseding the defective active entry:** the complete AC1–AC11 wording is restored verbatim from the canonical contract in §13.3 and in the active Collection C section. AC12–AC14 remain summary-only in Collection C, with complete wording in Collection D and the separate CED-2 set in Collection E.

### 13.3 Restored AC1–AC11 — verbatim from the canonical contract

Source block SHA-256: `fa568edf05e6de54efbfb6f064d0bb50f870f8ba9ffc0929bfc8077c42a3661f`. Inserted word for word, including headings, clarification paragraphs, examples and contract interpretation.

## AC1 — Unknown versus measured values

Tests distinguish unknown axes from measured zero and measured perfect values.

## AC2 — Missing required years

Missing or unreliable years remain unknown; they do not become a measured zero.

## AC3 — Empty or insufficient keywords

Insufficient keyword evidence remains unknown; it does not become perfect coverage.

## AC4 — Missing seniority

Missing seniority evidence remains unknown; R1/U8 precedence logic is not changed.

## AC5 — Missing confidence evidence

No fabricated confidence fallback is produced.

Clarification — Confidence evidence integrity

No fabricated confidence fallback is permitted. Confidence must be derived from explicitly available, validated evidence and documented deterministic rules. When the required evidence is insufficient, confidence must remain unknown or unavailable. Arbitrary constants must not substitute for missing evidence.

A documented deterministic adjustment for an explicitly observed degradation condition is not automatically a fabricated fallback. It must have a defined evidential basis and must not manufacture confidence where the required evidence is absent.

## AC6 — Aggregate completeness

Any unknown required axis marks the aggregate incomplete.

## AC7 — No renormalization

Existing weights are not redistributed across known axes.

Clarification — Fixed scoring weights and incomplete assessments

Existing scoring weights remain fixed. Weights assigned to unknown or unassessed axes must not be redistributed across measured axes.

A normalized provisional total score must not be presented as an overall compatibility score when required scoring evidence is unknown or incomplete.

The system may display measured axis results, confirmed matches, confirmed gaps, unknown requirements and partial weighted contributions, provided these are clearly distinguished from an authoritative overall score. Such displays must not imply full assessment coverage.

## AC8 — Score authority

An incomplete aggregate is not presented as a fully authoritative total score.

## AC9 — Qualification distinction

Unknown/unassessed qualifications are not represented as confirmed gaps or discarded in a way that falsely establishes completeness.

## AC10 — UI claim gating

“You meet all requirements” appears only when completeness and requirement-assessment conditions are satisfied and no confirmed gaps remain.

## AC11 — Fully observed regression

Existing valid-input W5 results and deterministic scoring behavior remain unchanged.

## Contract interpretation supplied by the owner

The central rule is that unknown is not zero, and unknown is not success.

Examples:

- No evidence of required experience does not mean zero years.
- No evidence of a skill does not mean the candidate has perfect coverage.
- An incomplete assessment cannot produce an authoritative total score.
- An AI-generated positive statement cannot override confirmed gaps.
- When all required evidence is available, existing deterministic W5 scoring must remain unchanged.

**Source comparison:** AC1, AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10 and AC11 — 11/11 match the canonical contract exactly, criterion by criterion. No paraphrase, shortening or reconstruction was used.

**Difference from the prior transcription:** the prior transcription `ca55691d0d7bcadcba9d6ae9aed649db32d14c244579353a718a84a30f9b0105` renders each criterion as a single "title: text" line and omits the AC5 confidence-evidence clarification, the AC7 fixed-weights clarification and the "Contract interpretation supplied by the owner" section with its five examples. The canonical contract source was used, as directed; the omissions in the prior transcription are not reproduced.

### 13.4 D7/D8 attribution correction

**Original source provenance:** the preserved decision record segment (SHA-256 `aa9fdb07183dd90ae3585ae82f961eb18c87d0a1f1b67ef498fbcb1941423fcd`) places the sentence at the end of D7, immediately before the heading "### D8 — Qualification absence":

> These measurements must not independently modify W5's score or become alternative scoring authorities. The existing integrity equations and their contractual meaning must be reconciled before implementation.

D8 then consists of its four original parts, with no integrity-equations sentence:

1. "The prohibition on treating unresolved qualification evidence as a `CONFIRMED_GAP` remains a standing product rule until VantEdge has an explicit, reliable positive-absence signal."
2. "Absence of qualification evidence is not proof that the user lacks the qualification."
3. "A future profile-enrichment path may allow a user to explicitly declare that they do not hold a particular qualification. Such a declaration would require its own defined confirmation and evidence rules before it could establish a confirmed absence."
4. "This future path is not authorized for implementation by this decision record."

**Changes made to the active register:**

- Removed from §3 D8 "Key provisions" (former line 279): `- The existing integrity equations and their contractual meaning must be reconciled before implementation.`.
- Removed from active §3 D8 (former line 281): `**D8 correction:** Preserve the complete four-part D8 wording, including the future profile-enrichment limitation. Do not add the statement about reconciling existing integrity equations to D8 unless its independent original source is established. If that statement is retained as a separate constraint, record it separately with its own provenance and unresolved authority.` That note recorded the then-unverified attribution question and is superseded by this source-verified finding.
- Retained under §3 D7 only (former line 259), unchanged: "These measurements must not independently modify W5's score or become alternative scoring authorities. The existing integrity equations and their contractual meaning must be reconciled before implementation."
- D8's four-part wording is preserved verbatim.

**Provenance evidence used:** `/root/checkpoints/VANTEDGE-R2-AUTHORITY-RECONCILIATION-SUPPLEMENT-01-20261126T152438Z/raw/part_37184.txt`, extracted record segment SHA-256 `aa9fdb07183dd90ae3585ae82f961eb18c87d0a1f1b67ef498fbcb1941423fcd` (contains "### D7 — Match ratio and assessment coverage", the integrity-equations sentence, then "### D8 — Qualification absence" and the four parts). The location of the sentence in the register was **not** used as evidence.

**Verification:** D7/D8 attribution — **PASS**, based on the original decision record. Earlier reports that treated the register itself as D8 provenance are superseded on this point.

### 13.5 Section 8 heading typo correction

- Active text before: `## 8. Append-Only Governure`
- Active text after: `## 8. Append-Only Governance`
- Reason: transcription typo. No other section 8 text was changed.

### 13.6 Complete list of changed or superseded passages

| # | Location | Change | Superseded by |
|---|---|---|---|
| 1 | §4 Collection C, former line 293 | Removed executor instruction "Record AC1–AC11 using their established exact wording" | §13.3 verbatim AC1–AC11 |
| 2 | §4 Collection C, former line 295 | Removed executor instruction "Record AC12–AC14 only to the extent their canonical source provides:" | Declarative Collection C AC12–AC14 summary-only status |
| 3 | §4 Collection C, former line 301 | Removed executor instruction "Explicitly mark these as summary-only descriptions in the canonical contract evidence. Do not invent full canonical wording" | Declarative Collection C AC12–AC14 summary-only status |
| 4 | §4 Collection C | Inserted complete AC1–AC11 wording, clarifications, examples and contract interpretation from the canonical contract | §13.3 |
| 5 | §3 D8 Key provisions, former line 279 | Removed integrity-equations sentence from D8 | D7 only (§3, former line 259) |
| 6 | §3 D8, former line 281 | Removed unverified D8 attribution note | This §13.4 source-verified correction |
| 7 | §8 heading, former line 392 | "Governure" corrected to "Governance" | This §13.5 |
| 8 | End of register | Appended this dated amendment | — |

### 13.7 Collections and reconciled decisions status

- Collection A — present (§2, October 30 Preflight D1–D6): the six previously reconciled decisions remain with their verbatim wording.
- Collection B — present (§3, November 25 Product Policy D1–D8).
- Collection C — present (§4, canonical contract).
- Collection D — present (§4, Amended CED-01 complete AC12–AC14 wording).
- Collection E — present (§4, CED-2 Revision 7/7.2 operational execution criteria).
- Collection F — **NOT FOUND** in the register or in the authoritative sources reviewed.
- Collection D versus Collection E — kept separate: D holds the complete AC12–AC14 wording corresponding to Collection C's summary; E remains a separate CED-2 operational acceptance set. No merge performed.

### 13.8 Boundary

This amendment changes only the register. It grants no R2 acceptance, authorizes no implementation and leaves R2 OPEN.
