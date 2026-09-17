package com.mgj.servicio_social.exception;

public class InvalidUserIdentifierException extends BadRequestException {

    public InvalidUserIdentifierException(String message) {
        super(message);
    }
}
