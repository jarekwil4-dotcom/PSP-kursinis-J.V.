package com.repairshop.repository;

import com.repairshop.model.User;
import com.repairshop.model.UserCredentials;

import java.util.List;
import java.util.Optional;

/** Access to the users (desktop login screen and REST API login). */
public interface UserRepository {

    List<User> findAll();

    Optional<User> findById(int userId);

    /** Username and password hash for logging in; empty if no user has this username. */
    Optional<UserCredentials> findCredentials(String username);
}
