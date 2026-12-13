package com.repairshop.api.web;

import com.repairshop.api.RepairSystemProvider;
import com.repairshop.api.dto.Requests;
import com.repairshop.api.security.AuthInterceptor;
import com.repairshop.model.OrganizationSettings;
import com.repairshop.model.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The settings of the logged-in employee's OWN organization. There is no organization id in the
 * URL or body: one organization cannot read or change another organization's settings.
 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final RepairSystemProvider system;

    public SettingsController(RepairSystemProvider system) {
        this.system = system;
    }

    @GetMapping
    public OrganizationSettings getSettings(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return system.call(service -> service.getSettings(user));
    }

    @PutMapping
    public OrganizationSettings updateSettings(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user,
                                               @RequestBody Requests.UpdateSettings body) {
        boolean required = BadRequestException.require(body.finalInspectionRequired(), "finalInspectionRequired");
        return system.call(service -> service.updateSettings(user, required));
    }
}
