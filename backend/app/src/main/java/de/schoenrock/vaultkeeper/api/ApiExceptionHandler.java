package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.area.AreaNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NoteNotFoundException.class)
    public ProblemDetail noteNotFound(NoteNotFoundException e) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problemDetail.setTitle("Notiz nicht gefunden");
        problemDetail.setProperty("path", e.path());
        return problemDetail;
    }

    @ExceptionHandler(AreaNotFoundException.class)
    public ProblemDetail areaNotFound(AreaNotFoundException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problem.setTitle("Bereich nicht gefunden");
        problem.setProperty("key", e.key());
        return problem;
    }
}
