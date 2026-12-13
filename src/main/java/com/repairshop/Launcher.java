package com.repairshop;

import javafx.application.Application;

/**
 * Program entry point. It is a separate class (not App itself) so the program can also be
 * started with IntelliJ's green "Run" arrow without the "JavaFX runtime components are missing" error.
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
