package com.assessment.courseregistration.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LearnerTest {

    @Test
    void createsEligibleAndIneligibleLearners() {
        Learner eligible = new Learner(1L, "Asha", true);
        Learner ineligible = new Learner(2L, "Meera", false);

        assertTrue(eligible.prerequisiteSatisfied());
        assertFalse(ineligible.prerequisiteSatisfied());
    }

    @Test
    void rejectsNullOrNonPositiveLearnerId() {
        assertThrows(IllegalArgumentException.class, () -> new Learner(null, "Asha", true));
        assertThrows(IllegalArgumentException.class, () -> new Learner(0L, "Asha", true));
        assertThrows(IllegalArgumentException.class, () -> new Learner(-1L, "Asha", true));
    }

    @Test
    void rejectsMissingOrBlankLearnerName() {
        assertThrows(IllegalArgumentException.class, () -> new Learner(1L, null, true));
        assertThrows(IllegalArgumentException.class, () -> new Learner(1L, " ", true));
    }
}
