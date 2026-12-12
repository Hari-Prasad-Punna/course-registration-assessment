package com.assessment.courseregistration.config;

import com.assessment.courseregistration.model.Course;
import com.assessment.courseregistration.model.Learner;
import com.assessment.courseregistration.repository.EnrollmentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner loadSampleData(EnrollmentRepository repository) {
        return args -> {
            repository.saveCourse(new Course(101L, "Java Advanced Programming", 3));

            repository.saveLearner(new Learner(1001L, "Asha", true));
            repository.saveLearner(new Learner(1002L, "Rahul", true));
            repository.saveLearner(new Learner(1003L, "Priya", true));
            repository.saveLearner(new Learner(1004L, "Kiran", true));
            repository.saveLearner(new Learner(1005L, "Meera", false));
            repository.saveLearner(new Learner(1006L, "Arjun", true));
        };
    }
}
