# VANTEDGE-R2-UNSUPPORTED-WORK-RESTORATION-AND-REVIEW-01 — REVIEW FINDINGS

Authority: restoration and read-only review only. No patch applied, no source/test modified,
no build or test executed, no staging/commit/push, no register change.

## Basis

- Corrected register section 3 (Collection B D1-D8), section 4 (AC1-AC11, D/E separation),
  and Collection A D1-D6 in section 2 were used as the ruling authority.
- Before this directive those five artifacts were removed from the working tree; this
  directive restores review copies only. The removal itself was not authorized by the
  earlier directive; that defect is recorded here.
- Current HEAD source was read directly (`git show HEAD:<path>`) for mapping. Tests were
  NOT re-run; the 47-test result and individual failures are taken from the preserved
  JUnit XML and log in this destination.

## 1. CycleViewModel.unsupported.patch

Intended target: `app/src/main/java/com/vantedge/app/data/viewmodel/CycleViewModel.kt`.
Original source at HEAD: `improvementContext` set in `improveFromCycle`; no rerun field.
Proposed change: adds `gapRerunInstruction` property and sets it in `improveFromCycle`
to "After any profile updates, rerun the compatibility analysis manually to assess changes."
when `cycle.compatibility.gaps` is non-blank.
Assertions: none (no test supplied).
Ruling mapping considered: Collection B D2 ("This blocking rule must be paired with a
genuine user clarification path. VantEdge must not leave users permanently unable to
resolve an incomplete assessment") and D5 (three destinations: address confirmed gaps,
clarify related terms, supply missing information).
Finding: the property has zero read sites in the whole Kotlin tree (only declaration and
assignment). A manual-rerun instruction is not one of the D5 destinations and does not by
itself provide a clarification path. It changes no behavior.
Previous classification: UNSUPPORTED. Remains justified.
Status: INCOMPLETE / dead code. Recommendation: REJECT WITH EVIDENCE as implemented; if a
clarification path is wanted, seek a specific CED that wires an actual destination.

## 2. ScorePresentation.S2.unsupported.txt

Intended target: `app/src/main/java/com/vantedge/app/ui/screens/ScorePresentation.kt` at
lines following `eligibilityClaimAllowed`.
Original source at HEAD: no coverage/ratio helpers.
Proposed change: `assessmentCoverage(record)` returns `requirementAssessments?.size`;
`liveMatchRatio(record)` computes matched*100/covered where covered excludes UNASSESSED.
Assertions: none; no call sites outside the declarations.
Ruling mapping: Collection B D7 (match ratio must not be presented without assessment
coverage when unresolved MANDATORY requirements exist; measurements must not become
alternative scoring authorities; existing integrity equations and contractual meaning
must be reconciled before implementation).
Finding: the helpers compute a ratio from requirement assessments rather than the defined
ratio contract, are not wired to any presentation gate, and no evidence of the D7 integrity
reconciliation exists. D7's "confirmed match ratio" is defined over applicable assessed
requirements under the defined ratio contract; no such contract is evidenced for this helper.
Previous classification: UNSUPPORTED. Remains justified.
Status: INCOMPLETE building block. Recommendation: SEEK SPECIFIC GOVERNANCE CLARIFICATION
on the ratio contract and whether this helper would be an alternative scoring authority;
retain as reference only.

## 3. CompatibilityRecordMapperUnknownQualificationTest.kt.unsupported.patch

Intended target: new test file `app/src/test/java/com/vantedge/app/data/domain/...`.
Original source: new file (did not exist); patch reconstructs the 229-line snapshot exactly.
Proposed change: 13 tests over `CompatibilityRecordMapper().map(...)`.
Preserved result: 13 tests, 5 pass, 8 fail, 0 errors, 0 skipped.

Assertion-by-assertion mapping:
- `absent category is not confirmed absence` — UNASSESSED + PROFILE_QUALIFICATION_EVIDENCE_ABSENT
  + incomplete: SUPPORTED by B D8 parts 1-2, Collection A D2 reason list, AC9. PASSED.
- `present but nonmatching degree is unreconciled and reachable` — UNASSESSED/UNRECONCILED,
  no confirmed gap: SUPPORTED in outcome by B D8 part 1; the specific UNRECONCILED reason is
  not a settled ruling. FAILED (actual CONFIRMED_GAP) -> implementation defect, not test invalidity.
- `qualification confirmed gap is never produced` — SUPPORTED by B D8 part 1 + AC9. FAILED
  (actual CONFIRMED_GAP) -> implementation defect.
- `matching degree stays matched` — SUPPORTED by AC11 regression + B D4. PASSED.
- `licence is unsupported and blocking` / `security clearance is unsupported and blocking` —
  expect UNSUPPORTED_CATEGORY when the profile qualification inventory is empty. CONTRADICTED
  by Collection A D3: "when job qualification requirements exist and profile qualifications
  are empty, those requirements are UNASSESSED with PROFILE_QUALIFICATION_EVIDENCE_ABSENT,
  not gaps." No ruling declares LICENCE/SECURITY_CLEARANCE unsupported categories. FAILED.
- `empty qualification inventory stays incomplete` — SUPPORTED by B D8, AC9. PASSED.
- `unresolved qualifications excluded from all confirmed aggregates` — no confirmed gap:
  SUPPORTED by B D8 + AC9; its ratio expectations mirror existing skill-ratio behavior and
  are not independently ruled. FAILED on confirmed-gap counts.
- `preferred unresolved qualification is unreconciled and nonblocking` — importance preserved
  and nonblocking: SUPPORTED by B D2 + B D4. FAILED (actual CONFIRMED_GAP) -> implementation defect.
- `blocking note count uses exact wording...` and `preferred entries are excluded from
  blocking note count` and `note generation is idempotent` (in part) — assert a literal
  "Partial assessment: N blocking unresolved requirement(s)." note. NOT FOUND in any ruling
  or in HEAD source (`git grep "Partial assessment" HEAD` returns nothing). UNSUPPORTED / invented wording.
- `qualification reclassification leaves ratio and provisional score unchanged` — SUPPORTED
  by AC7 (no renormalization) + AC11. PASSED.

Previous classification: UNSUPPORTED (red tests, mapper out of scope). Partly justified: the
file cannot be committed as-is because it mixes ruled assertions, contradicted assertions and
invented note wording, and the required implementation is outside the prior seven-file scope.
It is NOT justified to treat all 13 assertions as invalid; several are direct expressions of
B D8/AC9/B D4 and are useful evidence of an implementation gap.
Status: USEFUL BUT MIXED. Recommendation: REVISE — drop or re-source the invented note
assertions, correct the licence/clearance expectation against Collection A D3, and retain the
D8/AC9 assertions for a separately authorized mapper fix.

## 4. WeakMatchPartialPresentationTest.kt.unsupported.patch

Intended target: new test file in `com.vantedge.app.data.domain`.
Original source: new file; patch reconstructs the 265-line snapshot exactly.
Proposed change: 13 tests over mapper output plus one unused ScorePresentation import.
Preserved result: 13 tests, 3 pass, 10 fail, 0 errors, 0 skipped.

Assertion mapping:
- `weak match becomes unreconciled unassessed and blocks evaluation` — UNASSESSED + no
  authoritative completeness: SUPPORTED by B D1/D2. The reason UNRECONCILED does NOT satisfy
  D1's requirement that the lexical condition have an explicit distinguishing reason; D1's
  WEAK_LEXICAL_MATCH representation is expressly "a proposed representation ... not an
  authorization to change the data model". Reason assertion: UNRATIFIED / needs CED. FAILED.
- `weak matches are excluded from confirmed gaps and counts` — SUPPORTED by B D1. FAILED
  (actual CONFIRMED_GAP) -> implementation defect.
- `preferred qualification is not promoted to mandatory and does not block` — SUPPORTED by
  B D2 + B D4. FAILED -> implementation defect.
- `mandatory licence category is unsupported...`, `mandatory security clearance category is
  unsupported...`, `degree evidence does not establish licence assessment`, `degree evidence
  does not establish security clearance assessment` — CONTRADICTED by Collection A D3 for the
  empty-qualification case; D6 supports only the weaker claim that a category being present
  does not establish a match, not the UNSUPPORTED_CATEGORY reason. FAILED.
- `zero qualification inventory does not establish confirmed gap` — SUPPORTED by B D8 + AC9. PASSED.
- `supported category with explicitly assessed absent evidence produces gap` — UNASSESSED/
  UNRECONCILED/no confirmed gap: outcome SUPPORTED by B D8; test NAME is defective (says
  "produces gap" while asserting UNASSESSED); reason unrated. FAILED.
- `positive qualification matching remains functional` — SUPPORTED by AC11. PASSED.
- `resolved ratio excludes unresolved requirements` — concerns B D7; excluding unresolved
  requirements from a denominator is exactly the optimistic impression D7 warns against
  unless coverage is shown. NOT YET ASSESSABLE without the D7 ratio contract/integrity
  reconciliation. FAILED on aggregate counts.
- `repeated mapping does not duplicate partial note` — asserts the invented "Partial
  assessment:" note. UNSUPPORTED / invented wording.
- `provisional score remains available where W5 permits it` — SUPPORTED by AC7 clarification
  and AC11. PASSED.

Previous classification: UNSUPPORTED. Partly justified for the same reasons as artifact 3;
not justified as a blanket judgment on every assertion.
Status: USEFUL BUT MIXED. Recommendation: REVISE + SEEK CLARIFICATION on the distinct WEAK
reason code and the D7 ratio contract; retain the D1/D2/D8/AC11 assertions as gap evidence.

## 5. JobRequirementAdapterPhraseTest.kt.unsupported.patch

Intended target: new test file in `com.vantedge.app.w5.scoring`.
Original source: new file; patch reconstructs the 137-line snapshot exactly.
Proposed change: 14 tests over `JobRequirementAdapter.adapt(...)`.
Preserved result: 14 tests, 10 pass, 4 fail, 0 errors, 0 skipped.

Assertion mapping:
- Positive phrase classification (clearance, DV clearance, SC clearance, BPSS, driving
  licence/license, licensed civil engineer) and negative background-check classification:
  10 PASS against `classifyRequirement` token rules. No ruling in the corrected register
  defines these phrase-to-category rules; they are implementation-behavior pins, not
  authorized product criteria. Classification: NOT YET ASSESSABLE against a ruling (harmless
  regression pins, but not evidence of authorization).
- `security analyst is not classified as security clearance` and `every security alternative
  is not classified as security clearance`: expect narrower classification than HEAD's
  `tokens.contains("security")`. No ruling defines this boundary. FAILED but NOT demonstrated
  to be authorized or invalid.
- `software license wording is not classified as professional licence` and `open source
  license wording is not classified as professional licence`: same; no ruling. FAILED.
- `preferred clearance remains preferred and is not promoted to mandatory` and `preferred
  professional licence remains preferred...`: SUPPORTED by B D4 (preserve MANDATORY/IMPORTANT/
  PREFERRED; uncertainty must not silently change importance). FAILED: adapter hardcodes
  `importance = "MANDATORY"` for LICENCE/SECURITY_CLEARANCE even on the preferred path.
  Implementation defect outside the prior seven-file scope.

Previous classification: UNSUPPORTED. Justified as a commit decision (four red tests and
most assertions unruled); not justified as a claim that the assertions are invalid.
Status: PARTLY SUPPORTED, PARTLY UNRULED. Recommendation: RETAIN FOR FUTURE IMPLEMENTATION
the two D4 importance assertions; SEEK CLARIFICATION on phrase-classification boundaries
before treating the other failures as defects.

## Cross-cutting gaps and unresolved contract questions

1. No ruling or CED authorizes the literal "Partial assessment:" note asserted by six tests.
2. Collection B D1 requires a distinct WEAK reason but expressly does not authorize the
   data-model change; a specific CED is required.
3. Collection B D7 requires reconciliation of integrity equations and a defined ratio
   contract; no such source is in the archive or corrected register.
4. No ruling defines licence/security-clearance phrase classification; Collection A D3
   governs empty-profile qualification absence and contradicts the UNSUPPORTED_CATEGORY
   expectations in artifacts 3 and 4.
5. Original Gemini submission/database records remain unavailable; no database verification
   is claimed here.
6. The 145/145 passing final run covers 14 committed test classes only; it does NOT establish
   acceptance of any of these five artifacts. The 22 failures describe unimplemented behavior
   in out-of-scope production files and unruled assertions; neither validity nor invalidity
   is established by failure alone.

## Repository integrity

Preflight and final status are identical: branch r2/ci-draft-01, HEAD
ea901d4ae4d41a225ec169b1ad38e16d5cc38c1b, remote head identical, no staged changes,
two pre-existing deleted `.kotlin/sessions/*.salive`, untracked `OPENCODE.md`,
`VANTEDGE_CONTEXT_EXPORT/`, `docs/contracts/`, plus this new evidence directory.
No active source or test file was modified; no patch was applied; no build/test run.
