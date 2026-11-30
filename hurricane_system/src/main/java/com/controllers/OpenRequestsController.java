package com.controllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

/**
 * 
 * OpenRequestsController
 * @author LoganH627
 */

public class OpenRequestsController {
    @FXML private Button btnAll, btnTravel, btnMedical, btnResource, btnAssistance;
    @FXML private ToggleButton availableToggle;

    @FXML
    private void handleFilter(ActionEvent event) {
        Button clicked = (Button) event.getSource();
        List<Button> allFilters = List.of(btnAll, btnTravel, btnMedical, btnResource, btnAssistance);

        for (Button btn : allFilters) {
            btn.getStyleClass().remove("filter-pill-active");
        }
        clicked.getStyleClass().add("filter-pill-active");
   }

   @FXML
   private void toggleAvailability(ActionEvent event) {
        boolean isAvailable = availableToggle.isSelected();
        System.out.println("Volunteer available: " + isAvailable);
   }

   @FXML
   private void openRequestDetails(MouseEvent event) {
        navigateTo((Node) event.getSource(), "/com/hurricane_system/requestdetails.fxml");
   }

   @FXML
   private void openActiveAssignment(ActionEvent event) {
        navigateTo((Node) event.getSource(), "/com/hurricane_system/activeassignment.fxml");
   }

   private void navigateTo(Node source, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource(fxmlPath));
            Stage stage = (Stage) source.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
   }
}
