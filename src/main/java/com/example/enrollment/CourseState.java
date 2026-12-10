package com.example.enrollment;

import java.util.List;

public record CourseState(
        String courseId,
        int capacity,
        List<String> enrolled,
        List<String> waitlist
) {}
