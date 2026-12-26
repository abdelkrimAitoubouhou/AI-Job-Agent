package com.jobagent.common.exception;

public class ExternalJobPageException extends RuntimeException {
    public ExternalJobPageException(String message) {
        super(message);
    }

    public ExternalJobPageException(String message, Throwable cause) {
        super(message, cause);
    }
}
