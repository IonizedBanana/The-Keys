package com.controllers;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
/**
 * 
 * VolunteerProfileController
 * @author LoganH627
 */
public class VolunteerProfileController {
    @FXML private ToggleButton availableToggle;
    @FXML private ToggleButton expTravel, expResource, expAssistance, expMedical;
    @FXML private VBox credentialsListVBox;
    @FXML private ComboBox<String> credentialTypeCombo;
    @FXML private DatePicker expirationField;
    @FXML private TextField issuedByField;

    private ToggleGroup expertiseGroup;

    @FXML
    public void initialize() {
        expertiseGroup = new ToggleGroup();
        expTravel.setToggleGroup(expertiseGroup);
        expResource.setToggleGroup(expertiseGroup);
        expAssistance.setToggleGroup(expertiseGroup);
        expMedical.setToggleGroup(expertiseGroup);

        credentialTypeCombo.getItems().addAll("Medical license", "CPR / First Aid", "Driver's license", "EMT Certification");
        credentialTypeCombo.getSelectionModel().selectFirst();
    }
    @FXML
    private void handleSubmitCredential() {
        String type = credentialTypeCombo.getValue();
        String issuer = issuedByField.getPromptText().trim();
        String expiry = expirationField.getPromptText().trim();
        if (type == null || issuer.isEmpty() || expiry.isEmpty()) return;

        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        VBox info = new VBox(2);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label title = new Label(type);
        title.getStyleClass().add("h3");
        Label sub = new Label(issuer + " . Expires " + expiry);
        sub.getStyleClass().add("text-muted");
        info.getChildren().addAll(title, sub);
        Label statusBadge = new Label("PENDING REVIEW");
        statusBadge.getStyleClass().add("text-warning");
        row.getChildren().addAll(info, statusBadge);
        credentialsListVBox.getChildren().add(row);
        issuedByField.clear();
        expirationField.setValue(null);
    }
}
