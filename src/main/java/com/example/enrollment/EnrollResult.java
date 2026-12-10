package com.example.enrollment;

public record EnrollResult(Status status, String message, String learnerId) {
    public enum Status {
        ENROLLED,
        WAITLISTED,
        PROMOTED,
        DROPPED,
        WAITLIST_CANCELLED,
        INVALID_ID,
        DUPLICATE,
        INELIGIBLE,
        COURSE_NOT_FOUND,
        NOT_FOUND
    }
}
