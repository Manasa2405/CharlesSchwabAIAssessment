package com.example.enrollment;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/courses")
public class CourseController {
    private final WaitlistService waitlistService;

    public CourseController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping("/{courseId}/enroll")
    public EnrollResult enroll(
            @PathVariable String courseId,
            @RequestBody Learner learner) {
        return waitlistService.enroll(courseId, learner);
    }

    @PostMapping("/{courseId}/drop/{learnerId}")
    public EnrollResult drop(
            @PathVariable String courseId,
            @PathVariable String learnerId) {
        return waitlistService.drop(courseId, learnerId);
    }

    @GetMapping("/{courseId}")
    public CourseState getCourse(@PathVariable String courseId) {
        return waitlistService.getCourseState(courseId);
    }
}
