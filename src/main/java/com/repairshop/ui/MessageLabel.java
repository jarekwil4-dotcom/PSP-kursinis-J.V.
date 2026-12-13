package com.repairshop.ui;

import javafx.scene.control.Label;

/** A label that shows the result of the last action: green for success, red for a rejection. */
class MessageLabel extends Label {

    MessageLabel() {
        setWrapText(true);
    }

    void success(String text) {
        setStyle("-fx-text-fill: #1b7a1b; -fx-font-weight: bold;");
        setText(text);
    }

    void error(String text) {
        setStyle("-fx-text-fill: #b00020; -fx-font-weight: bold;");
        setText(text);
    }
}
