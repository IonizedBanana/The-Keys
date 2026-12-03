package com.controllers;

import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.UUID;

import com.hurricane.App;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneList;
import com.model.HurricaneStatus;
import com.model.Shelter;
import com.model.location.Address;
import com.model.users.User;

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
            HurricaneApplication app = HurricaneApplication.getInstance();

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
            
            VBox text = new VBox(2, name, severity, whereLabel);
            HBox.setHgrow(text, Priority.ALWAYS);
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);
            
            HBox row = new HBox(12, text, spacer);
            row.getStyleClass().add("divided-row");
            row.setAlignment(Pos.CENTER_LEFT);
            return row;
            
        }

        @FXML 
        private void addHurricane() throws IOException {
            // TODO make screen to add a hurricane
            // temporary code
            /*
            HurricaneList.getInstance().addHurricane(new Hurricane("McDirk", (byte)1, new Address("Columbia", "SC")));
            HurricaneList.getInstance().save();
            */
           App.setRoot("admin-add-hurricane");
        }
}
