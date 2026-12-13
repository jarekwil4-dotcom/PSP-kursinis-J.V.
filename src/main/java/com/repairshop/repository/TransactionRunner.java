package com.repairshop.repository;

import java.util.function.Supplier;

/**
 * Runs several data changes as one unit: either all of them are saved or none.
 * Lets the service ask for a transaction without knowing anything about JDBC.
 */
public interface TransactionRunner {

    <T> T inTransaction(Supplier<T> work);
}
