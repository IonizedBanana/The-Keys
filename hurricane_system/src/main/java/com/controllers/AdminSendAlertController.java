package com.controllers;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;

import com.hurricane.App;
import com.model.Alert;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneList;
import com.model.location.Address;
import com.model.users.Admin;
import com.model.users.User;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

public class AdminSendAlertController {


        @FXML
    private TextField cityField;

        @FXML
    private TextField stateField;

        @FXML
    private Button saveButton;

            @FXML
    private Button backButton;

                @FXML
    private TextField messageField;

    @FXML 
    private void initialize() {
        HurricaneApplication app = HurricaneApplication.getInstance();
    }

    @FXML 
    private void send() throws IOException{
        String city = cityField.getText();
        String state = stateField.getText();
        String message = messageField.getText();
        HurricaneApplication app = HurricaneApplication.getInstance();
        Admin admin = (Admin) app.getCurrentUser();

        ArrayList<Address> l = new ArrayList<Address>();
        l.add(new Address(city, state));
        Alert alert = new Alert(l, admin.getUsername(), message, Date.from(Instant.now()));
        admin.sendAlert(alert);
        back();
    }

    @FXML 
    private void back() throws IOException {
        App.setRoot("admin-home");
    }
}
