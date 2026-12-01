package io.github.raaviarora.documentqa.common.exception;

import io.github.raaviarora.documentqa.document.exception.DocumentDeletionException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotFoundException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotReadyException;
import io.github.raaviarora.documentqa.document.exception.InvalidDocumentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidDocumentException.class)
    public ProblemDetail handleInvalidDocument(InvalidDocumentException exception){
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid document",
                exception.getMessage()
        );
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ProblemDetail handleDocumentNotFound(DocumentNotFoundException exception){
        return buildProblem(
                HttpStatus.NOT_FOUND,
                "Document not found",
                exception.getMessage()
        );
    }

    @ExceptionHandler(DocumentNotReadyException.class)
    public ProblemDetail handleDocumentNotReady(DocumentNotReadyException exception){
        return buildProblem(
                HttpStatus.CONFLICT,
                "Document not ready",
                exception.getMessage()
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException exception){
        return buildProblem(
                HttpStatus.BAD_REQUEST,
                "Invalid request",
                exception.getMessage()
        );
    }

    @ExceptionHandler(DocumentDeletionException.class)
    public ProblemDetail handleDocumentDeletion(DocumentDeletionException exception){
        return buildProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Document deletion failed",
                exception.getMessage()
        );
    }

    private ProblemDetail buildProblem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);

        return problem;
    }
}
