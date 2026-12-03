package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneList;
import com.model.location.Address;
import com.model.users.Admin;
import com.model.users.User;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

public class AdminAddHurricaneController {
    @FXML
    private TextField nameField;

        @FXML
    private TextField cityField;

        @FXML
    private TextField stateField;

        @FXML
    private Button saveButton;

            @FXML
    private Button backButton;

                @FXML
    private TextField categoryButton;

    @FXML 
    private void initialize() {
        HurricaneApplication app = HurricaneApplication.getInstance();
    }

    @FXML 
    private void save() throws IOException{
        String name = nameField.getText();
        String city = cityField.getText();
        String state = stateField.getText();
        int category = Integer.parseInt(categoryButton.getText());
        HurricaneApplication app = HurricaneApplication.getInstance();
        Hurricane h = new Hurricane(name, (byte)category, new Address(city, state));
        Admin admin = (Admin) app.getCurrentUser();
        admin.addHurricane(h);
        /*
        HurricaneList.getInstance().addHurricane(h);
        HurricaneList.getInstance().save();
        */
        app.saveData();
        back();
    }

    @FXML 
    private void back() throws IOException {
        App.setRoot("admin-hurricanes");
    }
}
