package com.assessment.courseregistration.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CourseTest {

    @Test
    void createsCourseWithValidValues() {
        Course course = new Course(101L, "Java", 3);

        assertEquals(101L, course.id());
        assertEquals("Java", course.name());
        assertEquals(3, course.capacity());
    }

    @Test
    void rejectsNullOrNonPositiveCourseId() {
        assertThrows(IllegalArgumentException.class, () -> new Course(null, "Java", 3));
        assertThrows(IllegalArgumentException.class, () -> new Course(0L, "Java", 3));
        assertThrows(IllegalArgumentException.class, () -> new Course(-1L, "Java", 3));
    }

    @Test
    void rejectsBlankCourseName() {
        assertThrows(IllegalArgumentException.class, () -> new Course(101L, null, 3));
        assertThrows(IllegalArgumentException.class, () -> new Course(101L, "  ", 3));
    }

    @Test
    void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new Course(101L, "Java", 0));
        assertThrows(IllegalArgumentException.class, () -> new Course(101L, "Java", -1));
    }
}
