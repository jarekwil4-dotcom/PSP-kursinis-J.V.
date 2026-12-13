package com.repairshop.repository;

import com.repairshop.model.OrganizationSettings;

/** Access to each organization's own settings. */
public interface OrganizationSettingsRepository {

    OrganizationSettings find(int organizationId);

    void save(OrganizationSettings settings);
}
