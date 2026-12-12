package com.assessment.courseregistration.repository;

import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Learner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentRepositoryTest {

    private EnrollmentRepository repository;

    @BeforeEach
    void setUp() {
        repository = new EnrollmentRepository();
        repository.saveCourse(new Course(101L, "Java", 2));
        repository.saveLearner(new Learner(1L, "Learner 1", true));
        repository.saveLearner(new Learner(2L, "Learner 2", true));
    }

    @Test
    void returnsCourseAndLearnerOnlyWhenIdsMatch() {
        assertTrue(repository.findCourse(101L).isPresent());
        assertTrue(repository.findCourse(999L).isEmpty());
        assertEquals("Learner 1", repository.findLearner(1L).orElseThrow().name());
        assertTrue(repository.findLearner(999L).isEmpty());
    }

    @Test
    void waitlistPreservesInsertionOrderAndPreventsDuplicateMembership() {
        repository.addToWaitlist(1L);
        repository.addToWaitlist(2L);
        repository.addToWaitlist(1L);

        assertEquals(List.of(1L, 2L), repository.findWaitlist());
        assertTrue(repository.isWaiting(1L));
        assertEquals(1, repository.waitlistPosition(1L));
        assertEquals(2, repository.waitlistPosition(2L));
    }

    @Test
    void pollingRemovesMembershipAndAllowsLearnerToBeAddedAgainAtTail() {
        repository.addToWaitlist(1L);
        repository.addToWaitlist(2L);

        assertEquals(1L, repository.pollWaitlist());
        assertFalse(repository.isWaiting(1L));

        repository.addToWaitlist(1L);

        assertEquals(List.of(2L, 1L), repository.findWaitlist());
        assertEquals(2, repository.waitlistPosition(1L));
    }

    @Test
    void waitlistSnapshotsCannotMutateRepositoryState() {
        repository.addToWaitlist(1L);

        List<Long> snapshot = repository.findWaitlist();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(2L));
        assertEquals(List.of(1L), repository.findWaitlist());
    }
}
