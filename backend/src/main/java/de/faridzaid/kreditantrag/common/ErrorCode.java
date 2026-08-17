package de.faridzaid.kreditantrag.common;

import org.springframework.http.HttpStatus;

/** Machine-readable error codes; the frontend maps them to German messages. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    COMMENT_REQUIRED(HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(HttpStatus.FORBIDDEN),
    NOT_CREATOR(HttpStatus.FORBIDDEN),
    FOUR_EYES_VIOLATION(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_TRANSITION(HttpStatus.CONFLICT),
    NOT_EDITABLE(HttpStatus.CONFLICT),
    STALE_VERSION(HttpStatus.CONFLICT);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
