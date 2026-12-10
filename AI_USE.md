# AI Use Record

| Prompt | AI Suggestion Summary | Decision (Accepted/Edited/Rejected) | Verification Evidence |
|---|---|---|---|
| Prompts 1–7 (archived below) | Captured the original project prompts verbatim for reference. | Accepted | See the complete prompt archive below. |

Record each material AI suggestion in a separate row. Include concrete evidence
for the decision, such as a test name or review outcome.

## Project prompt archive

### Prompt 1

> Act as a java spring boot developer to do an assessment : Implement enrolment , drop and FIFO waitlist promotion for ONE course offering (CS501,5 capacity) in-memory only, no frontend, no DB.
>
> Break this into small tasks. List the classes/files needed, the invariants to maintain, and what tests I need. Do not write code yet.

### Prompt 2

> Help me decide the design for this waitlist feature:
>
> - Prerequisite rule: learner has completed pre-requisite must be true to enroll
> - Question: If a learner at front of waitlist becomes ineligible at promotion time, should I SKIP them (remove and promote next) or RETAIN them (keep waiting and block seat)?
> - Give tradeoffs of both and recommend one with reasoning. Also suggest concurrency approach for Spring Boot in-memory store.

### Prompt 3

> In Java Spring Boot 3.2, Java 17, implement WaitlistService with in-memory ConcurrentHashMap<String, CourseOffering>.
>
> CourseOffering has: courseId, capacity, enrolled (LinkedHashMap), waitlist (LinkedList FIFO).
>
> Implement:
> 1. enroll(courseId, Learner) - check invalid id, duplicate enrolled/waitlisted, prerequisite, capacity -> ENROLLED or WAITLISTED
> 2. drop(courseId, learnerId) - if enrolled, remove and promote earliest eligible. If only waitlisted, cancel waitlist. If not found, return NOT_FOUND. Duplicate drop must not corrupt state.
> 3. promoteNextEligible() - FIFO poll, if eligible enroll, if ineligible SKIP and try next.
>
> Use synchronized for enroll/drop to prevent race. Return EnrollResult(status, message, learnerId).

### Prompt 4

> Create a Spring Boot REST controller for the above service:
> POST /courses/{courseId}/enroll with Learner JSON body
> POST /courses/{courseId}/drop/{learnerId}
> GET /courses/{courseId} for state
>
> Add a GlobalExceptionHandler for IllegalArgumentException -> 400 with {"error": message}. Keep it minimal, no auth, no DB.

### Prompt 5

> Write JUnit 5 tests for WaitlistService covering:
> 1. Enroll when capacity available
> 2. Full capacity -> waitlist
> 3. Duplicate enroll does not create duplicate
> 4. FIFO promotion on drop (L3 promoted before L4)
> 5. Prerequisite failure -> INELIGIBLE, not enrolled
> 6. Invalid and repeated drop -> NOT_FOUND, no corruption
> 7. Concurrency test: 11 parallel enrolls with capacity 5 -> exactly 5 enrolled, 6 waitlisted
>
> Use @BeforeEach, assertions, ExecutorService + CountDownLatch for concurrency test.

### Prompt 6

> Review this WaitlistService code for bugs [paste code here]:
> Check: 1) Can a learner be in both enrolled and waitlist? 2) Can enrolled exceed capacity under concurrency? 3) Does drop promote more than one? 4) Is ineligible learner ever promoted? 5) Does duplicate drop corrupt state?
>
> List issues with severity, suggest fix, do not rewrite whole file.

### Prompt 7

> Based on  implementation, draft a concise DESIGN.md: service boundary, data model, invariants, promotion rule, concurrency approach, assumptions, tradeoffs.
> And draft an AI_USE.md template with columns: Prompt, AI Suggestion Summary, Decision (Accepted/Edited/Rejected), Verification Evidence.
> Keep it proportionate to a bounded feature, no extra infrastructure.
