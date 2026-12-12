# AI-Assisted Engineering Use Record

## 1. Purpose, scope and disclosure

AI assistance was used as an engineering aid during the course-registration and FIFO waitlist assessment.

AI suggestions were reviewed against the supplied assessment. The developer retained responsibility for reviewing the code, choosing which suggestions to apply, and verifying the resulting behavior.

**Record accuracy:** Activity 1 reproduces the assessment-review prompt supplied for this work. For Activities 2–5, the original prompts and full AI responses are not retained in this record. Their prompt text is reconstructed from the documented activity, and their response sections are concise, author-written summaries—not verbatim transcripts. They describe the recorded use of AI and should not be read as exact conversation history.

The work remained within the assessment's bounded scope: one course offering, learner registration, enrollment, dropping and FIFO waitlist promotion.

## 2. Prompt and use record

### Activity 1 — Decompose the assessment requirements

**Prompt supplied**

> Review the course-registration assessment. Extract the required user flows, acceptance criteria, business rules, edge cases, deliverables and explicit scope exclusions. Distinguish mandatory behavior from optional production enhancements. Identify assumptions that must be documented, especially prerequisite eligibility and what should happen when an ineligible learner reaches the front of the waitlist.

**Summary of AI response (not verbatim)**

AI organized the required learner registration, prerequisite eligibility, available capacity, duplicate prevention, waitlisting, dropping, FIFO promotion and invalid requests. It highlighted that the prerequisite and ineligible-waitlist policies must be explicit and consistently applied.

**Decision and use**

- **Accepted:** The implementation was kept to the one-course workflow described by the assessment.
- **Accepted:** The ineligible-at-promotion policy was documented as skip and remove the ineligible entry, then continue to the next FIFO candidate.
- **Rejected / not adopted:** Building a multi-course registration platform, frontend, authentication, payments, deployment or new persistence infrastructure, because these are outside the stated scope.

**Files and decisions informed**

- `README.md` — scope, assumptions, API usage and run instructions.
- `DESIGN.md` — service boundary, policies and invariants.
- Service and model implementation — bounded enrollment workflow.

### Activity 2 — Review service responsibilities and state invariants

**Reconstructed prompt (not verbatim)**

> Inspect the enrollment service and repository design for correctness. Evaluate where course and learner existence checks, prerequisite validation, duplicate prevention, capacity checks, enrollment changes, waitlist insertion and promotion should occur. Check whether the data structures preserve FIFO order and prevent duplicate waitlist membership. Identify the invariants that should remain true after successful and unsuccessful operations. Keep the design appropriate for an in-memory, single-JVM assessment.

**Author-written summary of AI assistance **

AI recommended keeping business rules in the service, using an ordered queue for FIFO behavior, and maintaining a separate membership structure to prevent duplicate waitlist entries. It also highlighted the need to protect related check-and-update operations from concurrent calls.

**Decision and use**

- **Accepted:** `EnrollmentService` owns enrollment, drop, eligibility, capacity and promotion rules.
- **Accepted:** `ArrayDeque` represents waitlist order; a membership set prevents duplicate queue entries.
- **Accepted with a scope qualification:** Synchronized service operations provide mutual exclusion for calls using the same service instance in one JVM.
- **Rejected / not adopted:** Treating JVM synchronization as distributed locking or as protection across multiple application replicas.

**Files and decisions informed**

- `EnrollmentService.java` — business rules and synchronized operations.
- `EnrollmentRepository.java` — in-memory maps, FIFO queue and membership set.
- `DESIGN.md` — component responsibilities, invariants and concurrency limitations.

### Activity 3 — Derive focused service and repository tests

**Reconstructed prompt (not verbatim)**

> Create a focused JUnit 5 test plan for the course-registration workflow. Include enrollment with available capacity, full-course waitlisting, duplicate enrollment and waitlist requests, prerequisite rejection, FIFO promotion, a waitlisted learner becoming ineligible before promotion, missing resources, duplicate learner registration, invalid/repeated drops and concurrent operations. For each test, state the observable result and the state invariants that should be asserted. Avoid tests that only repeat getters or implementation details.

**Author-written summary of AI assistance**

AI produced a scenario-based test checklist and emphasized checking state after both successful and rejected operations. It also identified capacity and duplicate-waitlist membership as useful concurrency invariants.

**Decision and use**

- **Accepted:** Service tests cover capacity, duplicates, prerequisites, promotion, invalid drops, missing resources and concurrent calls.
- **Accepted:** Repository tests cover FIFO order, duplicate membership, polling and immutable waitlist snapshots.
- **Edited:** Concurrency assertions were kept aligned with the actual single-JVM synchronization model and the mixed drop/enrollment test setup.
- **Rejected / not claimed:** Treating these tests as evidence of multi-process or distributed concurrency safety.

**Files and decisions informed**

- `EnrollmentServiceTest.java`
- `EnrollmentRepositoryTest.java`
- `DESIGN.md`
- `README.md`

### Activity 4 — Review API validation and exception mapping

**Reconstructed prompt (not verbatim)**

> Review the REST API's invalid-input behavior and the existing Spring exception-handling structure. Distinguish Bean Validation errors, path-variable conversion errors and unreadable JSON request bodies. Recommend clear HTTP status codes and a consistent response shape. Include tests for a non-numeric learner ID in a JSON request and a non-numeric path variable. Avoid changing service business rules to handle HTTP deserialization failures.

**Author-written summary of AI assistance **

AI identified that request-body deserialization, Bean Validation and path-variable conversion follow different exception paths. It recommended handling these cases at the API boundary and testing them independently.

**Decision and use**

- **Accepted:** `GlobalExceptionHandler` maps invalid path-variable types and unreadable JSON request bodies to HTTP 400.
- **Accepted:** Jackson `InvalidFormatException` is inspected when available to provide a field-specific message for invalid JSON field types.
- **Accepted:** A generic 400 message remains as a fallback when the unreadable body does not expose the expected Jackson field information.
- **Accepted:** Controller and exception-handler tests cover invalid JSON and path-variable conversion.
- **Rejected / not adopted:** Moving request parsing or HTTP-specific exception handling into the enrollment service.

**Files and decisions informed**

- `GlobalExceptionHandler.java`
- `EnrollmentControllerTest.java`
- `GlobalExceptionHandlerTest.java`
- `build.gradle` — Jackson DataBind dependency used by the field-specific exception inspection.
- `README.md` and `DESIGN.md` — documented error behavior.

### Activity 5 — Review documentation against the implemented project

**Reconstructed prompt (not verbatim)**

> Compare the current README, design specification and AI-use record with the actual project source and automated test names. Identify stale references, claims that are not demonstrated by the implementation, missing assumptions and useful examples for a reviewer. Keep the documentation proportionate to the assessment. Suggest concise component and workflow diagrams only where they clarify the enrollment and promotion behavior.

**Author-written summary of AI assistance **

AI identified the need to align the documentation with actual endpoint names, DTO response fields, current test method names, exception messages, FIFO policy and single-JVM limitations. It recommended component, enrollment and drop/promotion diagrams, plus representative request and response examples.

**Decision and use**

- **Accepted:** Documentation was aligned with the current implementation and test names.
- **Accepted:** Mermaid diagrams were added to the design specification to explain component boundaries and the two principal workflows.
- **Accepted:** README examples show learner registration, enrollment, waitlisting, course status and error response shapes.
- **Rejected / not adopted:** Additional architecture or infrastructure diagrams that would imply components not present in the project.

**Files and decisions informed**

- `README.md`
- `DESIGN.md`
- `AI-USAGE.md`

## 3. Verification evidence

The current project contains the following focused service tests in `EnrollmentServiceTest.java`:

- `enrollmentCoversAvailableCapacityFullCourseDuplicatesAndPrerequisiteFailure`
- `droppingLearnerPromotesTheFirstEligibleLearnerInFifoOrder`
- `droppingLearnerPromotesEarliestEligibleAndSkipsLearnerWhoseEligibilityChanged`
- `invalidAndRepeatedDropsDoNotChangeEnrollmentOrWaitlistState`
- `missingCourseAndLearnerReturnNotFound`
- `duplicateLearnerRegistrationIsRejected`
- `concurrentEnrollmentsNeverExceedCapacityOrCreateDuplicateWaitlistEntries`
- `concurrentDropsAndEnrollmentsKeepCapacityWithinLimit`

Additional test coverage in the current project includes:

- **Repository:** `returnsCourseAndLearnerOnlyWhenIdsMatch`, `waitlistPreservesInsertionOrderAndPreventsDuplicateMembership`, `pollingRemovesMembershipAndAllowsLearnerToBeAddedAgainAtTail`, and `waitlistSnapshotsCannotMutateRepositoryState`.
- **Controller:** request validation, endpoint delegation/response behavior, invalid JSON learner ID, and non-numeric learner/course path variables.
- **Exception handler:** not-found, business conflict, illegal argument, Bean Validation, path-variable conversion and invalid JSON field type mappings.
- **Models and DTOs:** constructor/field validation and request DTO validation tests.
- **Application:** application-context startup test.

**Verification performed**

Windows:

```bat
gradlew.bat clean test
```

macOS/Linux:

```bash
./gradlew clean test
```

**Observed result:** On 2026-12-12, both `gradlew.bat clean test` and `gradlew.bat clean build` completed with `BUILD SUCCESSFUL`. The clean build executed all 40 tests across 8 suites, with 0 failures and 0 errors. The test report generated by that run is available at:

- HTML: `build/reports/tests/test/index.html`
- XML: `build/test-results/test/`

The clean build also completed the assemble and check tasks, including `bootJar`. The reports are generated build artifacts and may need to be regenerated by running the commands above.

## 4. Limitations and follow-up risks identified

- **In-memory persistence:** Learners, enrollments and waitlist state are lost when the application restarts.
- **Single-JVM concurrency:** `synchronized` protects operations using the same service instance in one JVM. It does not coordinate multiple application instances.
- **Production multi-instance design:** A production deployment would need shared durable storage, transactional updates and appropriate database locking or equivalent coordination. A uniqueness constraint on `(course_id, learner_id)` would also help enforce enrollment uniqueness.
- **FIFO interpretation under concurrency:** FIFO means the order in which requests are processed by the synchronized service operation. It does not guarantee ordering by learner ID or by the time an HTTP request first reaches the server.
- **Jackson-specific error detail:** The field-specific invalid-format message depends on Jackson exposing an `InvalidFormatException` with a field path. The generic unreadable-body message is the fallback for other cases.
- **Bounded feature scope:** The implementation is intentionally limited to one course and does not provide authentication, distributed locking or a general multi-course registration platform.

## 5. Developer review and accountability

AI output was used as a source of suggestions and review, not as an authority. Suggestions were checked against the assessment, project code and tests; some were adapted or rejected to preserve the bounded scope. The recorded test run independently verified the current test suite; it does not establish production persistence or multi-instance concurrency guarantees.
