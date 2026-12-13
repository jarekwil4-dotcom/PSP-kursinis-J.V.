package com.repairshop.api.dto;

import com.repairshop.model.OrderDetails;
import com.repairshop.model.OrderStatus;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.RepairWork;
import com.repairshop.model.User;

import java.util.List;

/**
 * JSON bodies the server sends back. They are separate from the model classes, so the API
 * decides exactly which fields leave the server (for example, a password hash never can).
 */
public final class Responses {

    private Responses() {
    }

    public record LoginResult(String token, String tokenType, long expiresInSeconds, UserInfo user) {
    }

    public record UserInfo(int id, String name, String role, int organizationId, Integer customerId) {

        public static UserInfo from(User user) {
            return new UserInfo(user.id(), user.name(), user.role().name(), user.organizationId(), user.customerId());
        }
    }

    /** One line of the employee's order list. */
    public record OrderSummary(int id, OrderStatus status, int customerId, Integer faultId, Integer partId,
                               boolean published) {

        public static OrderSummary from(RepairOrder order) {
            return new OrderSummary(order.getId(), order.getStatus(), order.getCustomerId(), order.getFaultId(),
                    order.getPartId(), order.isPublished());
        }
    }

    /** Everything an employee sees about one order. */
    public record OrderView(int id, int organizationId, OrderStatus status, String customer, String computer,
                            Integer faultId, String fault, Integer partId, String part,
                            Boolean finalInspectionPassed, String publishedNote, List<WorkItem> works) {

        public static OrderView from(OrderDetails details) {
            RepairOrder order = details.order();
            return new OrderView(order.getId(), order.getOrganizationId(), order.getStatus(),
                    details.customer() == null ? null : details.customer().name(),
                    details.computer() == null ? null : details.computer().model(),
                    order.getFaultId(), details.fault() == null ? null : details.fault().name(),
                    order.getPartId(), details.part() == null ? null : details.part().name(),
                    order.getFinalInspectionPassed(), order.getPublishedNote(),
                    details.works().stream().map(WorkItem::from).toList());
        }
    }

    public record WorkItem(int id, String description, boolean done) {

        public static WorkItem from(RepairWork work) {
            return new WorkItem(work.id(), work.description(), work.done());
        }
    }
}
