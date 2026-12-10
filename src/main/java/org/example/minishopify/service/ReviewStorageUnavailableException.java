package org.example.minishopify.service;

public class ReviewStorageUnavailableException extends RuntimeException {
    public ReviewStorageUnavailableException(Throwable cause) {
        super("Review storage is temporarily unavailable.", cause);
    }
}
