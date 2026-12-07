package pl.nauka.review;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.nauka.app.StudentService;

import java.time.Instant;

/**
 * GET /api/review — pytania do dzisiejszej powtórki (R-58), uczeń z nagłówka X-Student.
 * GET /api/streak — seria dni nauki (R-59).
 */
@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService review;
    private final StudentService students;

    public ReviewController(ReviewService review, StudentService students) {
        this.review = review;
        this.students = students;
    }

    @GetMapping("/review")
    public ReviewService.Review review(@RequestHeader(value = StudentService.HEADER, required = false) Long student) {
        return review.due(students.require(student), Instant.now());
    }

    @GetMapping("/streak")
    public ReviewService.Streak streak(@RequestHeader(value = StudentService.HEADER, required = false) Long student) {
        return review.streak(students.require(student));
    }
}
