package de.faridzaid.kreditantrag.common;

/**
 * A request that was understood but refused by a business rule. The message must be safe to
 * show to the client, because it ends up in the problem details.
 */
public class BusinessException extends RuntimeException {

    private final ErrorCode code;

    public BusinessException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
