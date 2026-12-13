package com.repairshop.ui;

import com.repairshop.model.Fault;
import com.repairshop.model.OrderDetails;
import com.repairshop.model.OrderStatus;
import com.repairshop.model.Part;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.RepairWork;
import com.repairshop.model.User;
import com.repairshop.repository.DataAccessException;
import com.repairshop.service.RepairOrderService;
import com.repairshop.service.RepairSystemException;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The employee screen. It only collects input and shows results:
 * every decision is made by {@link RepairOrderService}.
 */
public class EmployeeView {

    private final RepairOrderService service;
    private final User employee;
    private final BorderPane root = new BorderPane();

    private final ListView<RepairOrder> orderList = new ListView<>();
    private final Label detailsLabel = new Label("Select an order on the left.");
    private final ComboBox<Fault> faultBox = new ComboBox<>();
    private final ComboBox<Part> partBox = new ComboBox<>();
    private final ListView<RepairWork> workList = new ListView<>();
    private final TextField newWorkField = new TextField();
    private final ComboBox<OrderStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(OrderStatus.values()));
    private final TextField publishField = new TextField();
    private final TextField orderIdField = new TextField();
    private final MessageLabel message = new MessageLabel();

    private Integer currentOrderId;
    private boolean updatingList;

    public EmployeeView(RepairOrderService service, User employee, Runnable onLogout) {
        this.service = service;
        this.employee = employee;

        root.setTop(buildTopBar(onLogout));
        root.setLeft(buildOrderList());
        root.setCenter(buildDetailsPanel());
        root.setBottom(message);
        BorderPane.setMargin(message, new Insets(10));

        faultBox.setItems(FXCollections.observableArrayList(service.faultCatalog()));
        refreshOrderList();
    }

    public Parent root() {
        return root;
    }

    // ------------------------------------------------------------------ Layout

    private HBox buildTopBar(Runnable onLogout) {
        Label userLabel = new Label("Logged in as: " + employee.name());
        userLabel.setStyle("-fx-font-weight: bold;");
        Button logoutButton = new Button("Log out");
        logoutButton.setOnAction(event -> onLogout.run());

        orderIdField.setPromptText("Order ID");
        orderIdField.setPrefWidth(90);
        Button openButton = new Button("Open order by ID");
        openButton.setOnAction(event -> openOrderById());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(10, userLabel, logoutButton, spacer, orderIdField, openButton);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10));
        return bar;
    }

    private VBox buildOrderList() {
        orderList.setPrefWidth(230);
        orderList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(RepairOrder order, boolean empty) {
                super.updateItem(order, empty);
                setText(empty || order == null ? null : "Order " + order.getId() + " - " + order.getStatus());
            }
        });
        orderList.getSelectionModel().selectedItemProperty().addListener((observable, oldOrder, newOrder) -> {
            if (!updatingList && newOrder != null) {
                openOrder(newOrder.getId());
            }
        });
        VBox box = new VBox(5, new Label("Orders of your company"), orderList);
        box.setPadding(new Insets(0, 10, 0, 10));
        VBox.setVgrow(orderList, Priority.ALWAYS);
        return box;
    }

    private VBox buildDetailsPanel() {
        detailsLabel.setStyle("-fx-font-family: monospace;");
        detailsLabel.setWrapText(true);

        faultBox.setPrefWidth(320);
        Button faultButton = new Button("Select fault");
        faultButton.setOnAction(event -> selectFault());

        partBox.setPrefWidth(420);
        Button partButton = new Button("Confirm part");
        partButton.setOnAction(event -> confirmPart());

        workList.setPrefHeight(120);
        newWorkField.setPromptText("Describe planned repair work");
        newWorkField.setPrefWidth(320);
        Button addWorkButton = new Button("Add work");
        addWorkButton.setOnAction(event -> addWork());
        Button doneButton = new Button("Mark selected work as done");
        doneButton.setOnAction(event -> markWorkDone());

        Button passedButton = new Button("Final inspection passed");
        passedButton.setOnAction(event -> recordInspection(true));
        Button failedButton = new Button("Final inspection failed");
        failedButton.setOnAction(event -> recordInspection(false));

        Button statusButton = new Button("Request status change");
        statusButton.setOnAction(event -> changeStatus());

        publishField.setPromptText("Information the customer will see");
        publishField.setPrefWidth(420);
        Button publishButton = new Button("Publish for customer");
        publishButton.setOnAction(event -> publish());

        VBox panel = new VBox(8,
                detailsLabel,
                new Separator(),
                new Label("1. Fault (from catalog)"), new HBox(8, faultBox, faultButton),
                new Label("2. Replacement part (checked for compatibility and stock)"), new HBox(8, partBox, partButton),
                new Label("3. Repair work"), workList, new HBox(8, newWorkField, addWorkButton, doneButton),
                new Label("4. Final inspection"), new HBox(8, passedButton, failedButton),
                new Label("5. Status"), new HBox(8, statusBox, statusButton),
                new Label("6. Publish for customer"), new HBox(8, publishField, publishButton));
        panel.setPadding(new Insets(0, 10, 0, 10));
        return panel;
    }

    // ------------------------------------------------------------------ Showing data

    private void refreshOrderList() {
        updatingList = true;
        try {
            orderList.setItems(FXCollections.observableArrayList(service.listOrders(employee)));
            if (currentOrderId != null) {
                orderList.getItems().stream()
                        .filter(order -> order.getId() == currentOrderId)
                        .findFirst()
                        .ifPresent(order -> orderList.getSelectionModel().select(order));
            }
        } finally {
            updatingList = false;
        }
    }

    private void openOrderById() {
        try {
            int orderId = Integer.parseInt(orderIdField.getText().trim());
            if (openOrder(orderId)) {
                message.success("Order " + orderId + " opened.");
                refreshOrderList();
            }
        } catch (NumberFormatException e) {
            message.error("Please enter a numeric order ID.");
        }
    }

    /** @return false if the order could not be opened (e.g. it belongs to another company) */
    private boolean openOrder(int orderId) {
        try {
            OrderDetails details = service.getOrderDetails(employee, orderId);
            currentOrderId = orderId;
            showDetails(details);
            return true;
        } catch (RepairSystemException e) {
            message.error(e.getMessage());
            return false;
        }
    }

    private void showDetails(OrderDetails details) {
        RepairOrder order = details.order();
        StringBuilder text = new StringBuilder();
        text.append("Order ").append(order.getId()).append("   Status: ").append(order.getStatus()).append('\n');
        if (details.customer() != null) {
            text.append("Customer: ").append(details.customer().name())
                    .append(" (").append(details.customer().phone()).append(")\n");
        }
        if (details.computer() != null) {
            text.append("Computer: ").append(details.computer().model())
                    .append("  [RAM: ").append(details.computer().ramType())
                    .append(", storage: ").append(details.computer().storageInterface()).append("]\n");
        }
        text.append("Fault:    ").append(describeFault(details.fault())).append('\n');
        text.append("Part:     ").append(details.part() == null ? "none confirmed" : details.part().name()).append('\n');
        text.append("Final inspection: ").append(describeInspection(order.getFinalInspectionPassed())).append('\n');
        text.append("Published for customer: ").append(order.isPublished() ? order.getPublishedNote() : "nothing yet");
        detailsLabel.setText(text.toString());

        faultBox.setValue(details.fault());
        partBox.setItems(FXCollections.observableArrayList(service.partCatalog(employee)));
        workList.setItems(FXCollections.observableArrayList(details.works()));
        statusBox.setValue(order.getStatus());
    }

    private String describeFault(Fault fault) {
        if (fault == null) {
            return "not selected";
        }
        String part = fault.requiresPart() ? "needs a " + fault.requiredPartCategory() + " part" : "no part needed";
        String inspection = fault.finalInspectionRequired() ? ", final inspection required" : "";
        return fault.name() + " (" + part + inspection + ")";
    }

    private String describeInspection(Boolean passed) {
        if (passed == null) {
            return "not recorded";
        }
        return passed ? "passed" : "FAILED";
    }

    // ------------------------------------------------------------------ Actions

    private void selectFault() {
        Fault fault = faultBox.getValue();
        if (fault == null) {
            message.error("Choose a fault first.");
            return;
        }
        runAction("Fault selected.", () -> service.selectFault(employee, currentOrderId, fault.id()));
    }

    private void confirmPart() {
        Part part = partBox.getValue();
        if (part == null) {
            message.error("Choose a part first.");
            return;
        }
        runAction("Part confirmed: compatible and in stock. One unit reserved. The status was not changed.",
                () -> service.confirmPart(employee, currentOrderId, part.id()));
    }

    private void addWork() {
        if (runAction("Repair work added.", () -> service.addRepairWork(employee, currentOrderId, newWorkField.getText()))) {
            newWorkField.clear();
        }
    }

    private void markWorkDone() {
        RepairWork work = workList.getSelectionModel().getSelectedItem();
        if (work == null) {
            message.error("Select a repair work item in the list first.");
            return;
        }
        runAction("Repair work marked as done.", () -> service.markWorkDone(employee, currentOrderId, work.id()));
    }

    private void recordInspection(boolean passed) {
        runAction("Final inspection recorded as " + (passed ? "passed." : "failed."),
                () -> service.recordFinalInspection(employee, currentOrderId, passed));
    }

    private void changeStatus() {
        OrderStatus status = statusBox.getValue();
        if (status == null) {
            message.error("Choose a status first.");
            return;
        }
        runAction("Status changed to \"" + status + "\".", () -> service.changeStatus(employee, currentOrderId, status));
    }

    private void publish() {
        if (runAction("Information published for the customer.",
                () -> service.publishForCustomer(employee, currentOrderId, publishField.getText()))) {
            publishField.clear();
        }
    }

    /**
     * Runs one action on the selected order and shows the result.
     * If the service rejects it, its explanation is shown in red and the screen is reloaded,
     * so it always shows what is really stored in the database.
     *
     * @return true if the action succeeded
     */
    private boolean runAction(String successText, Runnable action) {
        if (currentOrderId == null) {
            message.error("Select an order first.");
            return false;
        }
        boolean succeeded = false;
        try {
            action.run();
            message.success(successText);
            succeeded = true;
        } catch (RepairSystemException e) {
            message.error(e.getMessage());
        } catch (DataAccessException e) {
            message.error("Database error: " + e.getMessage());
        }
        refreshOrderList();
        try {
            showDetails(service.getOrderDetails(employee, currentOrderId));
        } catch (RepairSystemException e) {
            message.error(e.getMessage());
        }
        return succeeded;
    }
}
