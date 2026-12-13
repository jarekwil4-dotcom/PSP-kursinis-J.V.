package com.repairshop.ui;

import com.repairshop.model.CustomerOrderView;
import com.repairshop.model.User;
import com.repairshop.service.RepairOrderService;
import com.repairshop.service.RepairSystemException;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * The customer screen: read-only, and only the information an employee has published
 * for this customer's own orders.
 */
public class CustomerView {

    private final RepairOrderService service;
    private final User customer;
    private final BorderPane root = new BorderPane();
    private final Label detailsLabel = new Label("Select one of your orders.");
    private final TextField orderIdField = new TextField();
    private final MessageLabel message = new MessageLabel();

    public CustomerView(RepairOrderService service, User customer, Runnable onLogout) {
        this.service = service;
        this.customer = customer;

        Label userLabel = new Label("Logged in as: " + customer.name());
        userLabel.setStyle("-fx-font-weight: bold;");
        Button logoutButton = new Button("Log out");
        logoutButton.setOnAction(event -> onLogout.run());
        orderIdField.setPromptText("Order ID");
        orderIdField.setPrefWidth(90);
        Button openButton = new Button("Open order by ID");
        openButton.setOnAction(event -> openOrderById());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(10, userLabel, logoutButton, spacer, orderIdField, openButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10));

        ListView<CustomerOrderView> orderList = new ListView<>(
                FXCollections.observableArrayList(service.listPublishedOrders(customer)));
        orderList.setPrefWidth(230);
        orderList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(CustomerOrderView order, boolean empty) {
                super.updateItem(order, empty);
                setText(empty || order == null ? null : "Order " + order.orderId() + " - " + order.status());
            }
        });
        orderList.getSelectionModel().selectedItemProperty().addListener((observable, oldOrder, newOrder) -> {
            if (newOrder != null) {
                showOrder(newOrder);
            }
        });
        VBox left = new VBox(5, new Label("Your orders"), orderList);
        left.setPadding(new Insets(0, 10, 0, 10));
        VBox.setVgrow(orderList, Priority.ALWAYS);

        detailsLabel.setWrapText(true);
        VBox center = new VBox(10, detailsLabel);
        center.setPadding(new Insets(0, 10, 0, 10));

        root.setTop(topBar);
        root.setLeft(left);
        root.setCenter(center);
        root.setBottom(message);
        BorderPane.setMargin(message, new Insets(10));
    }

    public Parent root() {
        return root;
    }

    private void showOrder(CustomerOrderView order) {
        detailsLabel.setText("Order " + order.orderId()
                + "\nComputer: " + order.computerModel()
                + "\nStatus: " + order.status()
                + "\n\nInformation from the repair shop:\n" + order.publishedNote());
    }

    private void openOrderById() {
        try {
            int orderId = Integer.parseInt(orderIdField.getText().trim());
            showOrder(service.getPublishedOrder(customer, orderId));
            message.success("Order " + orderId + " opened.");
        } catch (NumberFormatException e) {
            message.error("Please enter a numeric order ID.");
        } catch (RepairSystemException e) {
            message.error(e.getMessage());
        }
    }
}
