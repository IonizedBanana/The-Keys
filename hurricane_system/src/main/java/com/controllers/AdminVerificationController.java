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
import com.model.UserList;
import com.model.users.*;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;



public class AdminVerificationController {
    /** Injected from the fx:include with fx:id="nav" in dipsatcher-home.fxml. */
    @FXML
    private NavController navController;

    @FXML
    private VBox credentialBox;

    @FXML
    private Button addButton;


        @FXML
        private void initialize() {
            navController.setActive(NavController.Page.HOME);

            ArrayList<Volunteer> h = new ArrayList<Volunteer>();
            HashMap<String, User> users = UserList.getInstance().getUserList();
            for (String hKey : users.keySet()) {
                if (UserList.getInstance().getUser(hKey) != null && UserList.getInstance().getUser(hKey).getType() == UserType.VOLUNTEER) {
                    Volunteer v = (Volunteer) (UserList.getInstance().getUser(hKey));
                    h.add(v);
                    /*
                    for (Credential credential : v.getCredentials())
                    h.add(credential);
                    */
                }
            }

            fill(credentialBox, h, "Only unverified credentials appear here. There are no unverified credentials right now.");
        }

        //
        private static void fill(VBox list, ArrayList<Volunteer> volunteers, String emptyText) {
            if (volunteers.isEmpty()) {
                Label none = new Label(emptyText);
                none.getStyleClass().add("text-secondary");
                list.getChildren().add(none);
                return;
            }
            boolean empty = true;
            for (Volunteer hKey : volunteers) {
                for (Credential credential : hKey.getCredentials()) {
                    if (!credential.isVerified()) {
                        list.getChildren().add(credentialRow(credential, hKey.getUsername()));
                        empty = false;
                    }
                }
            }    
            if (empty) {
                Label none = new Label(emptyText);
                none.getStyleClass().add("text-secondary");
                list.getChildren().add(none);
                return;
            }    
        }

        private static HBox credentialRow(Credential credential, String volunteerName) {
            Label name = new Label(volunteerName);
            name.getStyleClass().add("h3");

            Label issuer = new Label(credential.getIssuer());
            issuer.getStyleClass().add("text-secondary");
            issuer.setWrapText(true);

            Label type = new Label(credential.getType());
            type.getStyleClass().add("text-secondary");
            type.setWrapText(true);

            Label date = new Label(credential.getExpirationDate().toString());
            date.getStyleClass().add("text-secondary");
            date.setWrapText(true);

            
            VBox text = new VBox(2, name, issuer, type, date);
            HBox.setHgrow(text, Priority.ALWAYS);
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);
            
            Button button1 = new Button("Mark Verified");
            HBox.setHgrow(button1, Priority.ALWAYS);
            button1.setOnAction(event -> {
                ((Admin) HurricaneApplication.getInstance().getCurrentUser()).verifyCredential(credential);
                try {
                    App.setRoot("admin-verification");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            HBox row = new HBox(12, text, spacer, button1);
            row.getStyleClass().add("divided-row");
            row.setAlignment(Pos.CENTER_LEFT);
            return row;
            
        }

        @FXML 
        private void addHurricane() throws IOException {
           App.setRoot("admin-add-hurricane");
        }

        @FXML
        private void markFinished() {

        }

}
