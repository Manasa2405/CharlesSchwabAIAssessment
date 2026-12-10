package com.example.enrollment;

import java.util.LinkedHashMap;
import java.util.LinkedList;

public class CourseOffering {
    private final String courseId;
    private final int capacity;
    private final LinkedHashMap<String, Learner> enrolled = new LinkedHashMap<>();
    private final LinkedList<Learner> waitlist = new LinkedList<>();

    public CourseOffering(String courseId, int capacity) {
        this.courseId = courseId;
        this.capacity = capacity;
    }

    public String getCourseId() {
        return courseId;
    }

    public int getCapacity() {
        return capacity;
    }

    LinkedHashMap<String, Learner> enrolled() {
        return enrolled;
    }

    LinkedList<Learner> waitlist() {
        return waitlist;
    }
}
