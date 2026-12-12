# Course Registration and FIFO Waitlist

## Overview

A bounded Spring Boot service implementing learner registration, enrollment, dropping, and FIFO waitlist promotion for one course offering. The application uses an in-memory repository and is intended for the supplied assessment, not as a complete registration platform.

## Scope and assumptions

- One seeded course offering: course ID `101`, capacity `3`.
- Learners must be registered before enrollment or drop operations.
- A learner must satisfy the prerequisite to enroll or join the waitlist.
- A learner can be enrolled or waitlisted only once.
- If the course is full, an eligible learner is appended to the waitlist.
- When a seat opens, the service checks waitlisted learners from the head of the queue. A learner who is missing or no longer eligible is skipped and removed; the next eligible learner is considered.
- FIFO order is the order in which enrollment requests are processed by the synchronized service operation. It is not based on learner ID and does not guarantee network-arrival order.
- When a seat opens, missing or no-longer-eligible waitlist entries are skipped and removed. The first eligible learner is promoted; if none remains, the seat stays available.
- A failed or repeated drop returns `NOT_ENROLLED` and leaves enrollment and waitlist state unchanged.
- State is in memory and is lost when the application stops.

## Technology

- Java 21
- Spring Boot 4.2.0
- Spring MVC
- Jakarta Bean Validation
- Gradle
- JUnit 5 and Spring MVC Test / MockMvc

## Run the application

Windows:

```bat
gradlew.bat bootRun
```

macOS/Linux:

```bash
./gradlew bootRun
```

The application starts on the default Spring Boot port (`8080`).

## API

### 1. Register a learner

`POST /api/learners`

Request:

```json
{
  "learnerId": 1001,
  "name": "Learner One",
  "prerequisiteSatisfied": true
}
```

The endpoint returns HTTP `201 Created` with the registered learner.

Validation:
- `learnerId` is required and must be positive.
- `name` must not be blank.
- `prerequisiteSatisfied` is required.
- Registering an existing learner ID returns HTTP `409 Conflict`.

### 2. Enroll a learner

`POST /api/courses/{courseId}/enroll/{learnerId}`

Example:

```http
POST /api/courses/101/enroll/1001
```

Successful enrollment response:

```json
{
  "status": "ENROLLED",
  "message": "Enrollment successful",
  "learnerId": 1001,
  "waitlistPosition": null
}
```

When the course is full:

```json
{
  "status": "WAITLISTED",
  "message": "Course is full; learner added to waitlist",
  "learnerId": 1004,
  "waitlistPosition": 1
}
```

Other business outcomes are returned in `EnrollmentResponse`, including `ALREADY_ENROLLED`, `ALREADY_WAITLISTED`, and `PREREQUISITE_FAILED`. These are business outcomes in the response body; the endpoint returns the response record.

### 3. Drop an enrollment

`DELETE /api/courses/{courseId}/enroll/{learnerId}`

Example:

```http
DELETE /api/courses/101/enroll/1001
```

If a learner is enrolled, the service removes the enrollment and checks the waitlist in FIFO order. The response is `DROPPED_AND_PROMOTED` when an eligible learner is promoted, or `DROPPED` when no eligible learner remains. Missing or ineligible waitlist entries are skipped and removed. A repeated drop returns `NOT_ENROLLED` and does not change enrollment or waitlist state.

Possible drop responses include:

```json
{
  "status": "DROPPED_AND_PROMOTED",
  "message": "Enrollment dropped; learner 1004 was promoted",
  "learnerId": 1002,
  "waitlistPosition": null
}
```

If no eligible learner is waiting, the response status is `DROPPED`. If the learner was not enrolled, the response status is `NOT_ENROLLED` and no state is changed.

### 4. Get course status

`GET /api/courses/{courseId}`

Example:

```http
GET /api/courses/101
```

The response contains the course, enrolled count, available seats, enrolled records and waitlist IDs. Example shape:

```json
{
  "course": {
    "id": 101,
    "name": "Java Backend",
    "capacity": 3
  },
  "enrolledCount": 2,
  "availableSeats": 1,
  "enrolled": [
    {
      "learnerId": 1001,
      "enrolledAt": "2026-12-12T08:00:00Z"
    },
    {
      "learnerId": 1002,
      "enrolledAt": "2026-12-12T08:05:00Z"
    }
  ],
  "waitlist": [1004]
}
```

The enrollment timestamp and values are illustrative; actual timestamps are generated at runtime.

### 5. Get the FIFO waitlist

`GET /api/courses/{courseId}/waitlist`

Example response:

```json
[1004, 1005]
```

### Error responses

The global exception handler returns a consistent response containing `timestamp`, `status`, `error`, and `message`.

For example, a non-numeric JSON value supplied for `learnerId`:

```json
{
  "timestamp": "2026-12-12T08:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid request body. Please check the supplied values."
}
```

The field-specific message is produced when Jackson exposes an `InvalidFormatException` with a field path. Other unreadable request bodies use the generic message:

`Invalid request body. Please check the supplied values.`

Other mappings:
- Missing course or learner: HTTP `404 Not Found`.
- Duplicate learner registration/business conflict: HTTP `409 Conflict`.
- Bean Validation failure, invalid path-variable type, illegal argument or unreadable body: HTTP `400 Bad Request`.

## Assessment workflow to try manually

The seeded application contains course `101` with capacity `3` and learners `1001`–`1006`.

1. Check `GET /api/courses/101`.
2. Enroll eligible learners `1001`, `1002`, and `1003`.
3. Enroll `1004`; it should receive `WAITLISTED` with position `1`.
4. Enroll eligible learner `1006`; it should receive `WAITLISTED` with position `2`. Learner `1005` is seeded as ineligible and receives `PREREQUISITE_FAILED`.
5. Drop learner `1002`.
6. Check course status and the waitlist. Learner `1004` should have been promoted before `1006`.

Use the seeded learner eligibility values from the application when trying prerequisite scenarios.

## Automated tests

Run all tests:

Windows:

```bat
gradlew.bat clean test
```

macOS/Linux:

```bash
./gradlew clean test
```

Build the application:

```bat
gradlew.bat clean build
```

Test reports:
- HTML: `build/reports/tests/test/index.html`
- XML: `build/test-results/test/`

Latest verification (2026-12-12): `gradlew.bat clean test` and `gradlew.bat clean build` both completed successfully. The clean build ran all 40 tests across 8 suites with no failures or errors. The generated reports above are produced by these commands.

The test suite includes:
- Service tests for available capacity, full capacity, duplicate enrollment/waitlist, prerequisite failure, FIFO promotion, changed eligibility, invalid/repeated drops, missing resources, duplicate learner registration and concurrent operations.
- Repository tests for lookups, FIFO ordering, duplicate membership, polling and immutable snapshots.
- Controller tests for successful API behavior, validation failures, invalid path-variable values and invalid JSON learner ID types.
- Exception-handler tests for 404, 409, validation 400, path-variable conversion 400 and invalid JSON type 400.
- Model/request validation tests and application-context startup test.

A test method being present is not evidence that it passed. Retain the actual Gradle output or report from the final run as verification evidence.

## Design summary

`EnrollmentController` handles HTTP requests and delegates to `EnrollmentService`. The service owns business rules and synchronizes operations that access shared state. `EnrollmentRepository` maintains the in-memory course, learners, enrollments and FIFO waitlist. `GlobalExceptionHandler` maps expected exceptions to HTTP responses.

See [DESIGN.md](DESIGN.md) for component and workflow diagrams, invariants, concurrency behavior and tradeoffs.

## Limitations

- State is in-memory; application restart loses registrations, enrollments and waitlist entries.
- `synchronized` protects calls through the same service instance in one JVM only. It does not coordinate multiple application instances.
- A production multi-instance service would require shared durable storage, transactional updates, appropriate database locking or equivalent coordination, and uniqueness constraints.
- Authentication, authorization, frontend, payments, course catalog, deployment and multi-course support are intentionally outside the assessment scope.
