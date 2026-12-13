package com.repairshop.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase III: the SaaS requirements, checked through real HTTP requests to the API
 * (MockMvc sends them to the running Spring application without opening a network port).
 * <p>
 * Demo users (password demo123): anna = employee of FixIT Repairs (org 1),
 * ben = employee of PC Doctor (org 2), john = customer of FixIT Repairs.
 */
@SpringBootTest(properties = {
        "repair.db-path=target/api-test.db",
        "repair.jwt-secret=test-secret-only-for-automated-tests-0123456789"
})
@AutoConfigureMockMvc
class ApiSecurityTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RepairSystemProvider system;

    @BeforeEach
    void freshSampleData() {
        system.resetToSampleData();
    }

    // ------------------------------------------------------------------ Login (401)

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void forgedTokenIsRejected() throws Exception {
        String token = login("anna");
        String forged = token.substring(0, token.length() - 3) + "abc";
        mvc.perform(get("/api/orders").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"anna\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Wrong username or password."));
    }

    @Test
    void organizationComesFromTheLogin() throws Exception {
        as("ben", get("/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationId").value(2))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));
    }

    // ------------------------------------------------------------------ Tenant isolation (404)

    @Test
    void employeeSeesOnlyOwnOrganizationsOrders() throws Exception {
        as("anna", get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(101)))
                .andExpect(jsonPath("$[*].id", not(hasItem(201))))
                .andExpect(jsonPath("$[*].id", not(hasItem(202))));
    }

    @Test
    void otherOrganizationsOrderIsNotFound() throws Exception {
        as("anna", get("/api/orders/201")).andExpect(status().isNotFound());
        as("anna", put("/api/orders/202/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isNotFound());
        // ...and the order really was not changed:
        as("ben", get("/api/orders/202")).andExpect(jsonPath("$.status").value("UNDER_REPAIR"));
    }

    // ------------------------------------------------------------------ Roles (allowed 200 / denied 403)

    @Test
    void employeeMayChangeStatusButCustomerMayNot() throws Exception {
        String body = "{\"status\":\"AWAITING_PARTS\"}";
        as("john", put("/api/orders/102/status").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        as("anna", put("/api/orders/102/status").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AWAITING_PARTS"));
    }

    @Test
    void customerSeesOnlyOwnPublishedOrders() throws Exception {
        as("john", get("/api/orders")).andExpect(status().isForbidden());
        as("john", get("/api/my-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].orderId", hasItem(101)))
                .andExpect(jsonPath("$[*].orderId", not(hasItem(105))));
    }

    // ------------------------------------------------------------------ Tenant setting

    @Test
    void settingOfOneOrganizationDoesNotAffectTheOther() throws Exception {
        // Orders 106 (FixIT) and 202 (PC Doctor) are in the same state; only the setting differs.
        String complete = "{\"status\":\"COMPLETED\"}";
        as("anna", put("/api/orders/106/status").contentType(MediaType.APPLICATION_JSON).content(complete))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("organization requires a final inspection")));
        as("ben", put("/api/orders/202/status").contentType(MediaType.APPLICATION_JSON).content(complete))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void settingIsChangedOnlyForOwnOrganizationEvenIfAnotherIdIsSent() throws Exception {
        as("ben", put("/api/settings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":1,\"finalInspectionRequired\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organizationId").value(2));
        as("ben", get("/api/settings")).andExpect(jsonPath("$.finalInspectionRequired").value(true));
        as("anna", get("/api/settings")).andExpect(jsonPath("$.finalInspectionRequired").value(true));

        as("anna", put("/api/settings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"finalInspectionRequired\":false}"))
                .andExpect(status().isOk());
        as("anna", get("/api/settings")).andExpect(jsonPath("$.finalInspectionRequired").value(false));
        as("ben", get("/api/settings")).andExpect(jsonPath("$.finalInspectionRequired").value(true));
    }

    @Test
    void customerCannotChangeSettings() throws Exception {
        as("john", put("/api/settings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"finalInspectionRequired\":false}"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ Bad input (400)

    @Test
    void malformedRequestsGet400() throws Exception {
        as("anna", put("/api/orders/102/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"FINISHED\"}"))
                .andExpect(status().isBadRequest());
        as("anna", put("/api/orders/102/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("status")));
        as("anna", get("/api/orders/abc")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ helpers

    private String login(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"demo123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    /** Logs in as this user and sends the request with their token. */
    private ResultActions as(String username, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + login(username)));
    }
}
