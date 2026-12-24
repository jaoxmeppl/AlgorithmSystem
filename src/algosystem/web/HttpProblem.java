package algosystem.web;

import algosystem.core.Message;

/** Ends a request with an error status and a readable message. */
final class HttpProblem extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final transient Message details;

    HttpProblem(int status, String code, String textKey, Object... values) {
        super(code);
        this.status = status;
        this.code = code;
        this.details = Message.of(textKey, values);
    }

    int status() {
        return status;
    }

    String code() {
        return code;
    }

    Message details() {
        return details;
    }
}
