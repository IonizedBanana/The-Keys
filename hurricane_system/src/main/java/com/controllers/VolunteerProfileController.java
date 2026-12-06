package com.controllers;

import java.io.File;
import java.util.ArrayList;
import com.model.users.*;
import com.model.*;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
/**
 * 
 * VolunteerProfileController
 * @author LoganH627
 */
public class VolunteerProfileController {
    @FXML private Label avatarInitialsLabel, profileNameLabel, profileMetaLabel;
    @FXML private Button uploadProofButton;
    @FXML private ToggleButton availableToggle;
    @FXML private ToggleButton expTravel, expResource, expAssistance, expMedical;
    @FXML private VBox credentialsListVBox;
    @FXML private ComboBox<String> credentialTypeCombo;
    @FXML private DatePicker expirationField;
    @FXML private TextField issuedByField;
    @FXML private NavController navController;

    private File selectedProofFile;
    private static final ArrayList<String[]> savedCredentials = new ArrayList<>();

    @FXML
    public void initialize() {
        if(navController != null) {
            navController.setActive(NavController.Page.ACCOUNT);
        }
        User user = HurricaneApplication.getInstance().getCurrentUser();
        if (user != null) {
            String first = user.getFirstName() != null ? user.getFirstName() : "Volunteer";
            String last = user.getFirstName() != null ? user.getLastName() : "";
            String initials = (first.isEmpty() ? "" : first.substring(0, 1)) + (last.isEmpty() ? "" : last.substring(0, 1));
            if (avatarInitialsLabel != null) avatarInitialsLabel.setText(initials.toUpperCase());
            if (profileNameLabel != null) profileNameLabel.setText((first + " " + last).trim());
            if (profileMetaLabel != null) {
                String handle = user.getUsername() != null ? "@" + user.getUsername() + " . " : "";
                String loc = user.getAddress() != null ? user.getAddress().toString() : "Charleston, SC";
                profileMetaLabel.setText(handle + loc);
            }
        }
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null) {
            if (availableToggle != null) {
                availableToggle.setSelected(volunteer.getIsAvailible());
                availableToggle.setText(volunteer.getIsAvailible() ? "Available" : "Unavailable");    
            }
            ArrayList<ResponseType> expertise = volunteer.getFieldsOfExpertise();
            if (expertise != null) {
                expTravel.setSelected(expertise.contains(ResponseType.TRAVEL));
                expResource.setSelected(expertise.contains(ResponseType.RESOURCE));
                expAssistance.setSelected(expertise.contains(ResponseType.ASSISTANCE));
                expMedical.setSelected(expertise.contains(ResponseType.MEDICAL));
            }
        }
        credentialTypeCombo.getItems().addAll("Medical license", "CPR / First Aid", "Driver's license", "EMT Certification");
        credentialTypeCombo.getSelectionModel().selectFirst();

        for (String[] cred : savedCredentials) {
            addCredentialRow(cred[0], cred[1], cred[2], Boolean.parseBoolean(cred[3]));
        }
    }
    @FXML
    private void handleAvailabilityToggle() {
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null && availableToggle != null) {
            volunteer.setAvailible(availableToggle.isSelected());
            availableToggle.setText(availableToggle.isSelected() ? "Available" : "Unavailable");
        }
    }
    @FXML
    private void handleExpertiseChange() {
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer == null) return;
        ArrayList<ResponseType> updated = volunteer.getFieldsOfExpertise();
        if (updated == null) return;
        updated.clear();
        if (expTravel.isSelected()) updated.add(ResponseType.TRAVEL);
        if (expResource.isSelected()) updated.add(ResponseType.RESOURCE);
        if (expAssistance.isSelected()) updated.add(ResponseType.ASSISTANCE);
        if (expMedical.isSelected()) updated.add(ResponseType.MEDICAL);
    }
    @FXML
    private void handleSubmitCredential() {
        String type = credentialTypeCombo.getValue();
        if (type == null || type.isBlank()) {
            type = "Drivers License";
        }
        String issuer = (issuedByField.getText() != null && !issuedByField.getText().trim().isEmpty()) ? issuedByField.getText().trim() : 
            "Verified Issuer";
        String expiry = (expirationField.getValue() != null) ? expirationField.getValue().toString() : "";
        if (type == null || issuer.isEmpty() || expiry.isEmpty()) return;
        boolean hasProof = (selectedProofFile != null);

        savedCredentials.add(new String[]{ type, issuer, expiry, String.valueOf(hasProof) });
        addCredentialRow(type, issuer, expiry, hasProof);

        issuedByField.clear();  
        expirationField.setValue(null);
        selectedProofFile = null;
        if (uploadProofButton != null) {
            uploadProofButton.setText("+ Upload proof");
        }
    }
    @FXML 
    private void handleUploadProof(){
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Credential Proof");
        selectedProofFile = chooser.showOpenDialog(issuedByField.getScene().getWindow());
        if (selectedProofFile != null && uploadProofButton != null) {
            uploadProofButton.setText("checkMark " + selectedProofFile.getName());
        }
    }
    private void addCredentialRow(String type, String issuer, String expiry, boolean hasProof) {
        HBox row = new HBox(12);
        row.getStyleClass().add("list-row");
        row.setAlignment(Pos.CENTER_LEFT);
        VBox info = new VBox(2);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label title = new Label(type);
        title.getStyleClass().add("h3");
        String expText = (expiry != null && !expiry.isEmpty()) ? " . Expires " + expiry : "";
        String proofText = hasProof ? " . Proof attached" : "";
        Label sub = new Label(issuer + expText + proofText);
        sub.getStyleClass().add("text-muted");
        info.getChildren().addAll(title, sub);
        Label statusBadge = new Label("PENDING REVIEW");
        statusBadge.getStyleClass().add("tag, tag-warning");
        row.getChildren().addAll(info, statusBadge);
        credentialsListVBox.getChildren().add(row);
    }
    private Volunteer getCurrentVolunteer() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        return (user instanceof Volunteer) ? (Volunteer) user : null;
    }
}
