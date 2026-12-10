package com.example.enrollment;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static com.example.enrollment.EnrollResult.Status;

@Service
public class WaitlistService {
    private static final String COURSE_ID = "CS501";
    private static final int CAPACITY = 5;

    private final ConcurrentHashMap<String, CourseOffering> offerings =
            new ConcurrentHashMap<>();

    public WaitlistService() {
        offerings.put(COURSE_ID, new CourseOffering(COURSE_ID, CAPACITY));
    }

    public synchronized EnrollResult enroll(String courseId, Learner learner) {
        if (isBlank(courseId) || learner == null || isBlank(learner.learnerId())) {
            return result(Status.INVALID_ID, "Course and learner IDs are required",
                    learner == null ? null : learner.learnerId());
        }

        CourseOffering offering = offerings.get(courseId);
        if (offering == null) {
            return result(Status.COURSE_NOT_FOUND, "Course offering not found",
                    learner.learnerId());
        }

        String learnerId = learner.learnerId();
        if (offering.enrolled().containsKey(learnerId)
                || isWaitlisted(offering, learnerId)) {
            return result(Status.DUPLICATE,
                    "Learner is already enrolled or waitlisted", learnerId);
        }

        if (!learner.prerequisiteCompleted()) {
            return result(Status.INELIGIBLE,
                    "Prerequisite must be completed", learnerId);
        }

        if (offering.enrolled().size() < offering.getCapacity()) {
            offering.enrolled().put(learnerId, learner);
            return result(Status.ENROLLED, "Enrolled", learnerId);
        }

        offering.waitlist().addLast(learner);
        return result(Status.WAITLISTED, "Added to waitlist", learnerId);
    }

    public synchronized EnrollResult drop(String courseId, String learnerId) {
        if (isBlank(courseId) || isBlank(learnerId)) {
            return result(Status.INVALID_ID, "Course and learner IDs are required",
                    learnerId);
        }

        CourseOffering offering = offerings.get(courseId);
        if (offering == null) {
            return result(Status.COURSE_NOT_FOUND, "Course offering not found",
                    learnerId);
        }

        if (offering.enrolled().remove(learnerId) != null) {
            EnrollResult promoted = promoteOneEligible(offering);
            String message = promoted == null
                    ? "Enrollment dropped"
                    : "Enrollment dropped; promoted " + promoted.learnerId();
            return result(Status.DROPPED, message, learnerId);
        }

        if (removeFromWaitlist(offering, learnerId)) {
            return result(Status.WAITLIST_CANCELLED,
                    "Waitlist entry cancelled", learnerId);
        }

        return result(Status.NOT_FOUND, "Learner is not enrolled or waitlisted",
                learnerId);
    }

    public synchronized List<EnrollResult> promoteNextEligible() {
        List<EnrollResult> promoted = new ArrayList<>();

        for (CourseOffering offering : offerings.values()) {
            while (offering.enrolled().size() < offering.getCapacity()
                    && !offering.waitlist().isEmpty()) {
                EnrollResult result = promoteOneEligible(offering);
                if (result == null) {
                    break;
                }
                promoted.add(result);
            }
        }

        return List.copyOf(promoted);
    }

    public synchronized CourseState getCourseState(String courseId) {
        if (isBlank(courseId)) {
            throw new IllegalArgumentException("Course ID is required");
        }

        CourseOffering offering = offerings.get(courseId);
        if (offering == null) {
            throw new IllegalArgumentException(
                    "Course offering not found: " + courseId);
        }

        return new CourseState(
                offering.getCourseId(),
                offering.getCapacity(),
                List.copyOf(offering.enrolled().keySet()),
                offering.waitlist().stream().map(Learner::learnerId).toList()
        );
    }

    private EnrollResult promoteOneEligible(CourseOffering offering) {
        while (offering.enrolled().size() < offering.getCapacity()
                && !offering.waitlist().isEmpty()) {
            Learner next = offering.waitlist().pollFirst();
            String learnerId = next.learnerId();

            if (offering.enrolled().containsKey(learnerId)
                    || !next.prerequisiteCompleted()) {
                continue;
            }

            offering.enrolled().put(learnerId, next);
            return result(Status.PROMOTED, "Promoted from waitlist", learnerId);
        }

        return null;
    }

    private boolean isWaitlisted(CourseOffering offering, String learnerId) {
        return offering.waitlist().stream()
                .anyMatch(learner -> learnerId.equals(learner.learnerId()));
    }

    private boolean removeFromWaitlist(CourseOffering offering, String learnerId) {
        Iterator<Learner> iterator = offering.waitlist().iterator();
        while (iterator.hasNext()) {
            if (learnerId.equals(iterator.next().learnerId())) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private EnrollResult result(Status status, String message, String learnerId) {
        return new EnrollResult(status, message, learnerId);
    }
}
