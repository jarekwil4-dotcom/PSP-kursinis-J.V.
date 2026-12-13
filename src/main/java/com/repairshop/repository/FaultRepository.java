package com.repairshop.repository;

import com.repairshop.model.Fault;

import java.util.List;
import java.util.Optional;

/** Access to the predefined fault catalog (shared by all organizations). */
public interface FaultRepository {

    Optional<Fault> findById(int faultId);

    List<Fault> findAll();
}
