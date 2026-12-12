# Design Specification

## 1. Scope and service boundary

The application implements one course offering's learner registration, enrollment, drop and FIFO waitlist-promotion workflow. It is a bounded service slice for the assessment, not a complete registration platform.

Responsibilities:
- `EnrollmentController`: exposes REST endpoints, validates request bodies and delegates to the service.
- `EnrollmentService`: owns enrollment, drop, eligibility, capacity and promotion rules. Its public operations are synchronized to protect shared state within one JVM.
- `EnrollmentRepository`: owns the in-memory course, learner, enrollment and waitlist data structures.
- `GlobalExceptionHandler`: maps expected application, validation, conversion and unreadable-body exceptions to a consistent HTTP error response.

## 2. Component overview

```mermaid
flowchart TD
    Client[REST Client] --> Controller[EnrollmentController]
    Controller --> Service[EnrollmentService]
    Service --> Repository[EnrollmentRepository]
    Repository --> Course[(Course in memory)]
    Repository --> Learners[(Learners in memory)]
    Repository --> Enrollments[(Enrollments in memory)]
    Repository --> Waitlist[FIFO waitlist]
    Controller -. exceptions .-> Advice[GlobalExceptionHandler]
```

The exception handler is invoked when controller argument resolution, request validation or application processing raises a handled exception; it is not a normal sequential step in every request.

## 3. Data model and storage

- `Course`: course ID, name and maximum capacity.
- `Learner`: learner ID, name and prerequisite eligibility.
- `Enrollment`: learner ID and enrollment timestamp.
- `RegisterLearnerRequest`: validated learner-registration input.
- `EnrollmentResponse` and `CourseStatusResponse`: API response records.

The repository stores:
- One course offering.
- Learners keyed by learner ID in a `LinkedHashMap`.
- Enrollments keyed by learner ID in a `LinkedHashMap`.
- Waitlist order in an `ArrayDeque`.
- Waitlist membership in a `LinkedHashSet` to prevent duplicate queue entries.

The repository is intentionally in-memory; it does not provide persistence across application restarts.

## 4. Business assumptions and invariants

1. Only the seeded course offering is supported.
2. A learner must be registered before enrollment or drop operations.
3. A learner must satisfy the prerequisite to enroll or join the waitlist.
4. An enrolled learner cannot also be waitlisted.
5. A learner can have at most one enrollment.
6. A learner can appear in the waitlist at most once.
7. The enrolled count must not exceed course capacity.
8. A failed or repeated drop does not alter enrollment or waitlist state.
9. If a waitlisted learner is no longer eligible when a seat opens, that learner is skipped and removed; the next eligible learner is considered.
10. FIFO order is the order in which requests enter the synchronized service operation. It is not based on learner ID and does not guarantee network-arrival order.

## 5. Enrollment workflow

```mermaid
flowchart TD
    Start[Enrollment request] --> Course{Course exists?}
    Course -- No --> NotFound[Return 404]
    Course -- Yes --> Learner{Learner exists?}
    Learner -- No --> NotFound
    Learner -- Yes --> Enrolled{Already enrolled?}
    Enrolled -- Yes --> Already[Return ALREADY_ENROLLED]
    Enrolled -- No --> Waiting{Already waitlisted?}
    Waiting -- Yes --> Existing[Return ALREADY_WAITLISTED]
    Waiting -- No --> Eligible{Prerequisite satisfied?}
    Eligible -- No --> Rejected[Return PREREQUISITE_FAILED]
    Eligible -- Yes --> Capacity{Seat available?}
    Capacity -- Yes --> Add[Create enrollment]
    Capacity -- No --> Queue[Append to FIFO waitlist]
    Add --> Done[Return ENROLLED]
    Queue --> Waitlisted[Return WAITLISTED]
```

The service checks course and learner existence, prevents duplicate enrollment/waitlist entries, enforces prerequisite eligibility, then either enrolls the learner or appends them to the waitlist.

## 6. Drop and promotion workflow

```mermaid
flowchart TD
    Start[Drop request] --> Exists{Course and learner exist?}
    Exists -- No --> NotFound[Return 404]
    Exists -- Yes --> Active{Learner enrolled?}
    Active -- No --> NoChange[Return NOT_ENROLLED; state unchanged]
    Active -- Yes --> Remove[Remove enrollment]
    Remove --> Poll[Poll waitlist head]
    Poll --> Candidate{Candidate available?}
    Candidate -- No --> Open[Seat remains available]
    Open --> Dropped[Return DROPPED]
    Candidate -- Yes --> Eligible{Candidate still eligible?}
    Eligible -- No --> Poll
    Eligible -- Yes --> Promote[Enroll candidate]
    Promote --> Result[Return DROPPED_AND_PROMOTED]
```

When an enrolled learner drops, the service removes that enrollment and examines waitlist entries in FIFO order. Each polled entry is removed from waitlist membership. Missing or ineligible candidates are skipped. The first eligible candidate is enrolled and the response status is `DROPPED_AND_PROMOTED`. If no eligible candidate remains, the seat stays available and the response status is `DROPPED`. If the learner was not enrolled, the service returns `NOT_ENROLLED` without changing enrollment or waitlist state.

## 7. API design

| Method | Endpoint | Responsibility |
|---|---|---|
| `POST` | `/api/learners` | Register a learner |
| `POST` | `/api/courses/{courseId}/enroll/{learnerId}` | Enroll or waitlist a learner |
| `DELETE` | `/api/courses/{courseId}/enroll/{learnerId}` | Drop and attempt promotion |
| `GET` | `/api/courses/{courseId}` | Return course, capacity, enrollments and waitlist |
| `GET` | `/api/courses/{courseId}/waitlist` | Return FIFO waitlist IDs |

### Learner registration request

```json
{
  "learnerId": 1001,
  "name": "Learner One",
  "prerequisiteSatisfied": true
}
```

`learnerId` must be present and positive, `name` must not be blank, and `prerequisiteSatisfied` must be present.

### Enrollment response examples

Enrolled:

```json
{
  "status": "ENROLLED",
  "message": "Enrollment successful",
  "learnerId": 1001,
  "waitlistPosition": null
}
```

Waitlisted:

```json
{
  "status": "WAITLISTED",
  "message": "Course is full; learner added to waitlist",
  "learnerId": 1004,
  "waitlistPosition": 1
}
```

Drop with successful promotion:

```json
{
  "status": "DROPPED_AND_PROMOTED",
  "message": "Enrollment dropped; learner 1004 was promoted",
  "learnerId": 1002,
  "waitlistPosition": null
}
```

Drop when no eligible learner remains:

```json
{
  "status": "DROPPED",
  "message": "Enrollment dropped; no eligible learner was waiting",
  "learnerId": 1002,
  "waitlistPosition": null
}
```

A repeated or invalid drop for a registered learner returns `NOT_ENROLLED` and leaves state unchanged. These examples show the response record shape; runtime IDs and waitlist positions depend on current application state.

## 8. Error handling

`GlobalExceptionHandler` returns a response with `timestamp`, `status`, `error` and `message`.

- `ResourceNotFoundException` maps to HTTP `404`.
- `BusinessException` maps to HTTP `409`.
- `MethodArgumentNotValidException` maps to HTTP `400` with the first validation field error.
- `MethodArgumentTypeMismatchException` maps to HTTP `400` with a path-variable conversion message.
- `HttpMessageNotReadableException` maps to HTTP 400 with the message: `Invalid request body. Please check the supplied values.` This applies to invalid JSON values, including values that cannot be converted to the expected field type.
- `IllegalArgumentException` maps to HTTP `400`.

The Jackson-specific extraction is intentional and depends on the actual deserialization exception exposing an `InvalidFormatException` and field path. The corresponding controller and exception-handler tests should assert the behavior observed with the project's configured Jackson version.

## 9. Concurrency and persistence

All public service operations that access related state are synchronized. This makes each operation mutually exclusive on the same `EnrollmentService` instance and protects check-then-update logic within one JVM. For concurrent enrollment requests, FIFO order is therefore the order in which calls are processed under that service lock; it is not guaranteed to match network-arrival order or learner ID order.

The repository is in-memory. State is lost on restart and is not shared across application instances. Java `synchronized` does not provide distributed coordination and must not be presented as a multi-replica solution.

A production multi-instance implementation would need shared durable storage and transactional coordination. One option is to lock the relevant course row in a transaction (for example, `SELECT ... FOR UPDATE` or JPA `PESSIMISTIC_WRITE`), update enrollment and waitlist state in the same transaction, and enforce uniqueness with a database constraint. This infrastructure is intentionally not added to this assessment.

## 10. Tests and acceptance criteria

The current automated suite includes:
- Service: `enrollmentCoversAvailableCapacityFullCourseDuplicatesAndPrerequisiteFailure`, `droppingLearnerPromotesTheFirstEligibleLearnerInFifoOrder`, `droppingLearnerPromotesEarliestEligibleAndSkipsLearnerWhoseEligibilityChanged`, `invalidAndRepeatedDropsDoNotChangeEnrollmentOrWaitlistState`, `missingCourseAndLearnerReturnNotFound`, `duplicateLearnerRegistrationIsRejected`, `concurrentEnrollmentsNeverExceedCapacityOrCreateDuplicateWaitlistEntries`, and `concurrentDropsAndEnrollmentsKeepCapacityWithinLimit`.
- Repository: lookup behavior, FIFO insertion order, duplicate membership prevention, polling and immutable waitlist snapshots.
- Controller: registration, validation, enroll/drop/status/waitlist endpoints, invalid JSON learner ID and invalid numeric path variables.
- Exception handler: not-found, business conflict, illegal argument, Bean Validation, path-variable conversion and invalid JSON field type mappings.
- Model/request validation: course, learner and registration-request constraints.
- Application context startup.

Concurrency tests exercise the single-JVM synchronized service. They do not establish multi-process or multi-instance safety.

## 11. Tradeoffs and limitations

The implementation favors clarity and bounded scope over production infrastructure. It supports one course and in-memory state only. Authentication, authorization, identity integration, multi-course support, durable persistence, distributed locking, frontend, payments and deployment are outside the assessment scope.
