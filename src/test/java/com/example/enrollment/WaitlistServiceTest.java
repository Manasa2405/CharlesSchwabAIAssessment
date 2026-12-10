package com.example.enrollment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.example.enrollment.EnrollResult.Status;
import static org.junit.jupiter.api.Assertions.*;

class WaitlistServiceTest {
    private static final String COURSE_ID = "CS501";
    private static final int CAPACITY = 5;

    private WaitlistService service;

    @BeforeEach
    void setUp() {
        service = new WaitlistService();
    }

    @Test
    void enrollsWhenCapacityIsAvailable() {
        EnrollResult result = service.enroll(COURSE_ID, learner("L1"));

        assertEquals(Status.ENROLLED, result.status());
        assertEquals(List.of("L1"), service.getCourseState(COURSE_ID).enrolled());
        assertTrue(service.getCourseState(COURSE_ID).waitlist().isEmpty());
    }

    @Test
    void addsLearnerToWaitlistWhenCapacityIsFull() {
        fillCapacity("E");

        EnrollResult result = service.enroll(COURSE_ID, learner("L6"));

        assertEquals(Status.WAITLISTED, result.status());
        assertEquals(CAPACITY, service.getCourseState(COURSE_ID).enrolled().size());
        assertEquals(List.of("L6"), service.getCourseState(COURSE_ID).waitlist());
    }

    @Test
    void duplicateEnrollmentDoesNotCreateDuplicateEntry() {
        service.enroll(COURSE_ID, learner("L1"));

        EnrollResult duplicate = service.enroll(COURSE_ID, learner("L1"));

        assertEquals(Status.DUPLICATE, duplicate.status());
        assertEquals(List.of("L1"), service.getCourseState(COURSE_ID).enrolled());
        assertTrue(service.getCourseState(COURSE_ID).waitlist().isEmpty());
    }

    @Test
    void promotesWaitlistedLearnersInFifoOrderWhenLearnersDrop() {
        fillCapacity("E");
        service.enroll(COURSE_ID, learner("L3"));
        service.enroll(COURSE_ID, learner("L4"));

        service.drop(COURSE_ID, "E1");

        CourseState afterFirstDrop = service.getCourseState(COURSE_ID);
        assertTrue(afterFirstDrop.enrolled().contains("L3"));
        assertEquals(List.of("L4"), afterFirstDrop.waitlist());

        service.drop(COURSE_ID, "E2");

        CourseState afterSecondDrop = service.getCourseState(COURSE_ID);
        assertTrue(afterSecondDrop.enrolled().contains("L4"));
        assertTrue(afterSecondDrop.waitlist().isEmpty());
    }

    @Test
    void prerequisiteFailureReturnsIneligibleAndDoesNotEnroll() {
        EnrollResult result = service.enroll(
                COURSE_ID, new Learner("L1", false));

        assertEquals(Status.INELIGIBLE, result.status());
        assertTrue(service.getCourseState(COURSE_ID).enrolled().isEmpty());
        assertTrue(service.getCourseState(COURSE_ID).waitlist().isEmpty());
    }

    @Test
    void unknownAndRepeatedDropsReturnNotFoundWithoutCorruptingState() {
        service.enroll(COURSE_ID, learner("L1"));
        CourseState before = service.getCourseState(COURSE_ID);

        EnrollResult unknownDrop = service.drop(COURSE_ID, "UNKNOWN");
        assertEquals(Status.NOT_FOUND, unknownDrop.status());
        assertEquals(before, service.getCourseState(COURSE_ID));

        assertEquals(Status.DROPPED, service.drop(COURSE_ID, "L1").status());

        EnrollResult repeatedDrop = service.drop(COURSE_ID, "L1");
        assertEquals(Status.NOT_FOUND, repeatedDrop.status());
        assertTrue(service.getCourseState(COURSE_ID).enrolled().isEmpty());
        assertTrue(service.getCourseState(COURSE_ID).waitlist().isEmpty());
    }

    @Test
    void concurrentEnrollmentsRespectCapacityAndWaitlist() throws Exception {
        int learnerCount = 11;
        ExecutorService executor = Executors.newFixedThreadPool(learnerCount);
        CountDownLatch ready = new CountDownLatch(learnerCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<EnrollResult>> futures = new ArrayList<>();

        try {
            for (int i = 1; i <= learnerCount; i++) {
                String learnerId = "L" + i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Start signal timed out");
                    }
                    return service.enroll(COURSE_ID, learner(learnerId));
                }));
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS),
                    "All enrollment tasks should be ready");
            start.countDown();

            List<EnrollResult> results = new ArrayList<>();
            for (Future<EnrollResult> future : futures) {
                results.add(future.get(5, TimeUnit.SECONDS));
            }

            assertEquals(5, results.stream()
                    .filter(result -> result.status() == Status.ENROLLED).count());
            assertEquals(6, results.stream()
                    .filter(result -> result.status() == Status.WAITLISTED).count());

            CourseState state = service.getCourseState(COURSE_ID);
            assertEquals(5, state.enrolled().size());
            assertEquals(6, state.waitlist().size());
            assertEquals(11, state.enrolled().size() + state.waitlist().size());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor should terminate");
        }
    }

    private void fillCapacity(String prefix) {
        for (int i = 1; i <= CAPACITY; i++) {
            EnrollResult result = service.enroll(COURSE_ID, learner(prefix + i));
            assertEquals(Status.ENROLLED, result.status());
        }
    }

    private Learner learner(String learnerId) {
        return new Learner(learnerId, true);
    }
}
