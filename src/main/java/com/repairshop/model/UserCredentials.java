package com.repairshop.model;

/**
 * Login data of a user. Kept separate from {@link User}, so the password hash is never
 * passed around the program (or sent to a client) together with the user's other data.
 */
public record UserCredentials(int userId, String username, String passwordHash) {
}
