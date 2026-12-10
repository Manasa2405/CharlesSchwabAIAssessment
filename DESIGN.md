# Course Waitlist Design

## Service boundary

`WaitlistService` owns enrolment, dropping, FIFO waitlist promotion, and in-memory
course state. The REST controller delegates to the service and does not mutate
offering collections. The bounded feature starts with one offering: CS501, with
a capacity of 5.

## Data model

- `CourseOffering`: course ID, capacity, insertion-ordered enrolled learners,
  and a FIFO waitlist.
- `Learner`: learner ID and prerequisite-completion state.
- `EnrollResult`: status, message, and learner ID.

## Invariants

- The enrolled count never exceeds the offering capacity.
- A learner appears at most once across enrolled and waitlisted collections.
- Waitlist order reflects arrival order.
- A learner must have completed the prerequisite to enrol or join the waitlist.
- All state changes go through `WaitlistService`; callers do not mutate the
  offering collections directly.

## Promotion rule

Dropping an enrolled learner frees a seat. The service polls the waitlist in FIFO
order, removes ineligible learners, and promotes the first eligible learner.
Dropping a waitlisted learner cancels that entry. An unknown or repeated drop
returns `NOT_FOUND` without changing state.

## Concurrency

The Spring singleton service synchronizes enrolment, drop, promotion, and state
snapshot operations. This protects compound updates to the offering's
non-thread-safe collections. `ConcurrentHashMap` protects the offering map; it
does not make the collections inside each offering thread-safe.

## Assumptions and tradeoffs

- State is process-local and lost on restart; multiple application instances do
  not share or coordinate state.
- Eligibility is checked at enrolment and again at promotion. If a learner
  becomes ineligible while waitlisted, they are removed, favoring seat
  utilization over preserving their queue position.
- Synchronizing the service is simple for one offering but serializes operations
  across offerings. This is acceptable for the bounded feature.
