package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import com.hurricane.App;
import com.model.Credential;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneList;
import com.model.HurricaneStatus;
import com.model.ResponseType;
import com.model.UserList;
import com.model.users.Dispatcher;
import com.model.users.User;
import com.model.users.UserType;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;



public class DispatcherAssignController {
    @FXML
    private NavController navController;

    @FXML
    private VBox volunteerBox;



        @FXML
        private void initialize() {
            navController.setActive(NavController.Page.HOME);
            //
            ArrayList<Volunteer> h = new ArrayList<Volunteer>();
            HashMap<String, User> users = UserList.getInstance().getUserList();
            for (String hKey : users.keySet()) {
                if (UserList.getInstance().getUser(hKey) != null && 
                UserList.getInstance().getUser(hKey).getType() == UserType.VOLUNTEER) {
                    Volunteer v = (Volunteer) (UserList.getInstance().getUser(hKey));
                    if (v.getIsAvailible()) h.add(v);
                }
            }
            //
            fill(volunteerBox, h, "Only availible volunteers are shown. Looks like there are none. Sad.");
        }

        //
        private static void fill(VBox list, ArrayList<Volunteer> volunteers, String emptyText) {
            if (volunteers.isEmpty()) {
                Label none = new Label(emptyText);
                none.getStyleClass().add("text-secondary");
                list.getChildren().add(none);
                return;
            }
            for (Volunteer hKey : volunteers) {
                list.getChildren().add(volunteerRow(hKey));
            }        
        }

        private static HBox volunteerRow(Volunteer volunteer) {
            Label name = new Label(volunteer.getUsername());
            name.getStyleClass().add("h3");

            Label location = new Label(volunteer.getAddress().getCity() + ", " + volunteer.getAddress().getState());
            location.getStyleClass().add("text-secondary");
            location.setWrapText(true);


            
            VBox cred = new VBox(12);

            HBox row = new HBox(12, name, location);
            row.getStyleClass().add("divided-row");
            row.setAlignment(Pos.CENTER_LEFT);
            
            for (Credential c : volunteer.getCredentials()) {
                Label type = new Label(c.getType());
                type.getStyleClass().add("text-secondary");
                type.setWrapText(true);

                Label issuer = new Label(c.getIssuer());
                issuer.getStyleClass().add("text-secondary");
                issuer.setWrapText(true);

                Label verified = new Label(c.isVerified() ? "Verified" : "Not Verified");
                verified.getStyleClass().add("text-secondary");
                verified.setWrapText(true);
                cred.getChildren().add(type);
                cred.getChildren().add(issuer);
                cred.getChildren().add(verified);
            }

            row.getChildren().add(cred);

            VBox fields = new VBox(12);

            for (ResponseType r : volunteer.getFieldsOfExpertise()) {
                Label type = new Label(r.ASCII);
                type.getStyleClass().add("text-secondary");
                type.setWrapText(true);

                fields.getChildren().add(type);
            }

            row.getChildren().add(fields);
            
            Button button1 = new Button("Assign");
            HBox.setHgrow(button1, Priority.ALWAYS);
            button1.setOnAction(event -> {
                Dispatcher d = ((Dispatcher)(HurricaneApplication.getInstance().getCurrentUser()));
                d.respondToRequest(d.getNowViewing(), volunteer);
                try {
                    App.setRoot("dispatcher-board");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            row.getChildren().add(button1);

            return row;
            
        }

}
