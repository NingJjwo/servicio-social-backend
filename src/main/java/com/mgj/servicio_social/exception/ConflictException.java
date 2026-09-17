package com.mgj.servicio_social.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ConflictException extends ErrorResponseException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, problem(HttpStatus.CONFLICT, "Conflicto de datos", message), null);
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail result = ProblemDetail.forStatusAndDetail(status, detail);
        result.setTitle(title);
        return result;
    }
}