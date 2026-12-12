package com.assessment.courseregistration.service;

import com.assessment.courseregistration.dto.EnrollmentResponse;
import com.assessment.courseregistration.exception.BusinessException;
import com.assessment.courseregistration.exception.ResourceNotFoundException;
import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Learner;
import com.assessment.courseregistration.repository.EnrollmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentServiceTest {

    private EnrollmentRepository repository;
    private EnrollmentService service;

    @BeforeEach
    void setUp() {
        repository = new EnrollmentRepository();
        repository.saveCourse(new Course(101L, "Java", 2));

        for (long id = 1; id <= 12; id++) {
            repository.saveLearner(new Learner(id, "Learner " + id, true));
        }
        repository.saveLearner(new Learner(20L, "Ineligible", false));

        service = new EnrollmentService(repository);
    }

    @Test
    void enrollmentCoversAvailableCapacityFullCourseDuplicatesAndPrerequisiteFailure() {
        assertEquals("ENROLLED", service.enroll(101L, 1L).status());
        assertEquals("ALREADY_ENROLLED", service.enroll(101L, 1L).status());

        assertEquals("ENROLLED", service.enroll(101L, 2L).status());
        assertEquals("WAITLISTED", service.enroll(101L, 3L).status());
        assertEquals("ALREADY_WAITLISTED", service.enroll(101L, 3L).status());

        EnrollmentResponse ineligible = service.enroll(101L, 20L);
        assertEquals("PREREQUISITE_FAILED", ineligible.status());

        assertEquals(2, service.getCourseStatus(101L).enrolledCount());
        assertEquals(List.of(3L), service.getWaitlist(101L));
    }

    @Test
    void droppingLearnerPromotesTheFirstEligibleLearnerInFifoOrder() {
        service.enroll(101L, 1L);
        service.enroll(101L, 2L);
        service.enroll(101L, 3L);
        service.enroll(101L, 4L);

        EnrollmentResponse response = service.drop(101L, 1L);

        assertEquals("DROPPED_AND_PROMOTED", response.status());
        assertTrue(repository.isEnrolled(3L));
        assertFalse(repository.isEnrolled(4L));
        assertEquals(List.of(4L), service.getWaitlist(101L));
        assertEquals(2, service.getCourseStatus(101L).enrolledCount());
    }

    @Test
    void droppingLearnerPromotesEarliestEligibleAndSkipsLearnerWhoseEligibilityChanged() {
        service.enroll(101L, 1L);
        service.enroll(101L, 2L);
        service.enroll(101L, 3L);
        service.enroll(101L, 4L);

        // Eligibility can change after a learner has joined the waitlist.
        repository.saveLearner(new Learner(3L, "Learner 3", false));

        EnrollmentResponse dropResponse = service.drop(101L, 1L);

        assertEquals("DROPPED_AND_PROMOTED", dropResponse.status());
        assertFalse(repository.isEnrolled(3L));
        assertTrue(repository.isEnrolled(4L));
        assertEquals(2, service.getCourseStatus(101L).enrolledCount());
        assertTrue(service.getWaitlist(101L).isEmpty());
    }

    @Test
    void invalidAndRepeatedDropsDoNotChangeEnrollmentOrWaitlistState() {
        service.enroll(101L, 1L);
        service.enroll(101L, 2L);
        service.enroll(101L, 3L);

        // Dropping a learner who is only waitlisted must not change state.
        assertEquals("NOT_ENROLLED", service.drop(101L, 3L).status());

        // Dropping an enrolled learner promotes the next eligible learner.
        assertEquals("DROPPED_AND_PROMOTED", service.drop(101L, 1L).status());

        // Repeated drop must not change state.
        assertEquals("NOT_ENROLLED", service.drop(101L, 1L).status());

        assertEquals(2, service.getCourseStatus(101L).enrolledCount());
        assertTrue(service.getWaitlist(101L).isEmpty());
        assertTrue(repository.isEnrolled(3L));
    }

    @Test
    void missingCourseAndLearnerReturnNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> service.enroll(999L, 1L));
        assertThrows(ResourceNotFoundException.class, () -> service.enroll(101L, 999L));
        assertThrows(ResourceNotFoundException.class, () -> service.drop(999L, 1L));
        assertThrows(ResourceNotFoundException.class, () -> service.getCourseStatus(999L));
    }

    @Test
    void duplicateLearnerRegistrationIsRejected() {
        service.registerLearner(new Learner(30L, "New learner", true));

        assertThrows(BusinessException.class,
                () -> service.registerLearner(new Learner(30L, "Duplicate", true)));
    }

    @Test
    void concurrentEnrollmentsNeverExceedCapacityOrCreateDuplicateWaitlistEntries() throws Exception {
        int requestCount = 12;
        ExecutorService executor = Executors.newFixedThreadPool(6);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<EnrollmentResponse>> futures = new ArrayList<>();

        try {
            for (long id = 1; id <= requestCount; id++) {
                long learnerId = id;
                futures.add(executor.submit(() -> {
                    start.await();
                    return service.enroll(101L, learnerId);
                }));
            }

            start.countDown();
            for (Future<EnrollmentResponse> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertEquals(2, service.getCourseStatus(101L).enrolledCount());
            assertEquals(requestCount - 2, service.getWaitlist(101L).size());
            assertTrue(service.getCourseStatus(101L).enrolledCount() <= 2);
            assertEquals(requestCount - 2,
                    service.getWaitlist(101L).stream().distinct().count());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentDropsAndEnrollmentsKeepCapacityWithinLimit() throws Exception {
        // Fill the course and create a waitlist entry before starting concurrent work.
        service.enroll(101L, 1L);
        service.enroll(101L, 2L);
        service.enroll(101L, 3L);

        ExecutorService executor = Executors.newFixedThreadPool(4);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<?> dropOne = executor.submit(() -> {
                await(start);
                service.drop(101L, 1L);
            });
            Future<?> dropTwo = executor.submit(() -> {
                await(start);
                service.drop(101L, 2L);
            });
            Future<?> enrollFour = executor.submit(() -> {
                await(start);
                service.enroll(101L, 4L);
            });
            Future<?> enrollFive = executor.submit(() -> {
                await(start);
                service.enroll(101L, 5L);
            });

            start.countDown();
            dropOne.get(5, TimeUnit.SECONDS);
            dropTwo.get(5, TimeUnit.SECONDS);
            enrollFour.get(5, TimeUnit.SECONDS);
            enrollFive.get(5, TimeUnit.SECONDS);

            int enrolled = service.getCourseStatus(101L).enrolledCount();
            assertTrue(enrolled <= 2);
            assertTrue(enrolled >= 0);
            assertEquals(service.getWaitlist(101L).size(),
                    service.getWaitlist(101L).stream().distinct().count());
        } finally {
            executor.shutdownNow();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test thread interrupted", ex);
        }
    }

}
