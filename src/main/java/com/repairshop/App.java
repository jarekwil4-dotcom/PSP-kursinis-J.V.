package com.repairshop;

import com.repairshop.infrastructure.AppContext;
import com.repairshop.infrastructure.Database;
import com.repairshop.model.User;
import com.repairshop.ui.CustomerView;
import com.repairshop.ui.EmployeeView;
import com.repairshop.ui.LoginView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** The JavaFX application: opens the database and switches between the login, employee and customer screens. */
public class App extends Application {

    private AppContext context;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.context = new AppContext(Database.fromEnvironment());
        stage.setTitle("Computer Repair Order Management System");
        showLogin();
        stage.show();
    }

    private void showLogin() {
        stage.setScene(new Scene(new LoginView(context, this::showScreenFor).root(), 560, 320));
    }

    private void showScreenFor(User user) {
        Parent screen = user.isEmployee()
                ? new EmployeeView(context.service(), user, this::showLogin).root()
                : new CustomerView(context.service(), user, this::showLogin).root();
        stage.setScene(new Scene(screen, 1050, 720));
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
    }
}
