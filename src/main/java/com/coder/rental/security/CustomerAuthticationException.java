package com.coder.rental.security;

import org.springframework.security.core.AuthenticationException;

public class CustomerAuthticationException extends AuthenticationException {

    public CustomerAuthticationException(String msg) {
        super(msg);
    }
}
