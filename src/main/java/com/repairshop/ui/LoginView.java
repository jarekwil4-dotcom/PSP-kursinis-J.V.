package com.repairshop.ui;

import com.repairshop.infrastructure.AppContext;
import com.repairshop.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Login screen. The prototype uses predefined demo users without passwords
 * (the assignment only requires predefined clients at this stage).
 */
public class LoginView {

    private final VBox root;

    public LoginView(AppContext context, Consumer<User> onLogin) {
        Label title = new Label("Computer Repair Order Management System");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        ComboBox<User> userBox = new ComboBox<>(FXCollections.observableArrayList(context.users().findAll()));
        userBox.setPrefWidth(420);
        userBox.getSelectionModel().selectFirst();

        Button loginButton = new Button("Log in");
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(event -> {
            User selected = userBox.getValue();
            if (selected != null) {
                onLogin.accept(selected);
            }
        });

        MessageLabel message = new MessageLabel();
        Button resetButton = new Button("Reset demo data");
        resetButton.setOnAction(event -> {
            context.resetToSampleData();
            userBox.setItems(FXCollections.observableArrayList(context.users().findAll()));
            userBox.getSelectionModel().selectFirst();
            message.success("The original sample data has been restored.");
        });

        root = new VBox(10,
                title,
                new Label("Log in as:"),
                userBox,
                loginButton,
                new Separator(),
                resetButton,
                message);
        root.setPadding(new Insets(20));
    }

    public Parent root() {
        return root;
    }
}
