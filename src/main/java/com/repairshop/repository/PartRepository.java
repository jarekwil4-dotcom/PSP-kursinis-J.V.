package com.repairshop.repository;

import com.repairshop.model.Part;

import java.util.List;
import java.util.Optional;

/** Access to each organization's spare parts catalog and stock. */
public interface PartRepository {

    Optional<Part> findById(int organizationId, int partId);

    List<Part> findByOrganization(int organizationId);

    /**
     * Takes one unit of the part out of stock.
     *
     * @return false if the part does not exist in this organization or its stock is 0
     */
    boolean reserveOne(int organizationId, int partId);
}
