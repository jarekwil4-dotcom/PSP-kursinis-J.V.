package com.repairshop.api.web;

/** Wrong username or password. Answered with 401. */
public class LoginFailedException extends RuntimeException {

    public LoginFailedException() {
        super("Wrong username or password.");
    }
}
