package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import com.hurricane.App;
import com.model.Hurricane;
import com.model.HurricaneList;
import com.model.HurricaneStatus;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;



public class AdminHurricaneController {
    /** Injected from the fx:include with fx:id="nav" in dipsatcher-home.fxml. */
    @FXML
    private NavController navController;

    @FXML
    private VBox hurricaneBox;

    @FXML
    private Button addButton;


        @FXML
        private void initialize() {
            navController.setActive(NavController.Page.HOME);

            HashMap<String, Hurricane> hurricanes = HurricaneList.getInstance().getHurricaneList();
            ArrayList<Hurricane> h = new ArrayList<Hurricane>();
            for (String hKey : hurricanes.keySet()) {
                h.add(HurricaneList.getInstance().getHurricane(hKey));
            }
            fill(hurricaneBox, h, "No hurricanes. Yay!");
        }

        //
        private static void fill(VBox list, ArrayList<Hurricane> hurricanes, String emptyText) {
            if (hurricanes.isEmpty()) {
                Label none = new Label(emptyText);
                none.getStyleClass().add("text-secondary");
                list.getChildren().add(none);
                return;
            }
            for (Hurricane hKey : hurricanes) {
                list.getChildren().add(hurricaneRow(hKey));
            }        
        }

        private static HBox hurricaneRow(Hurricane hurricane) {
            Label name = new Label(hurricane.getName() == null
                ? "Hurricane" : "Hurricane " + hurricane.getName());
            name.getStyleClass().add("h3");

            Label severity = new Label(("Category: "+hurricane.getCategory()));
            severity.getStyleClass().add("text-secondary");
            severity.setWrapText(true);

            String where = hurricane.getCurrentAddress() == null ? "" : "Currently in: " +hurricane.getCurrentAddress().getCity() + ", " + hurricane.getCurrentAddress().getState();
            Label whereLabel = new Label(where);

            String done = (hurricane.getStatus() == HurricaneStatus.OVER) ? "Over" : ((hurricane.getStatus() == HurricaneStatus.IN_PROGRESS) ? "In Progress" : "Incoming");
            Label doneLabel = new Label(done);
            
            VBox text = new VBox(2, name, severity, whereLabel, doneLabel);
            HBox.setHgrow(text, Priority.ALWAYS);
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);
            
            Button button1 = new Button((hurricane.getStatus() == HurricaneStatus.OVER) ? "Finished" : "Mark Finished");
            HBox.setHgrow(button1, Priority.ALWAYS);
            button1.setOnAction(event -> {
                hurricane.endHurricane();
                try {
                    App.setRoot("admin-hurricanes");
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
