package com.controllers;

import java.io.IOException;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;

import com.model.users.*;
import com.model.*;
import com.hurricane.App;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
/**
 * 
 * VolunteerProfileController the controller for the profile screen of the volunteer user type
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
    /**
     * sets up the screens when they are opening
     */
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
        
        java.time.format.DateTimeFormatter mmYyyyFmt = java.time.format.DateTimeFormatter.ofPattern("MM/yyyy");
        expirationField.setConverter(new javafx.util.StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date != null ? date.format(mmYyyyFmt) : "";
            }
            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) return null;
                return java.time.YearMonth.parse(text.trim(), mmYyyyFmt).atDay(1);
            }
        });

        Volunteer latestVolunteer = volunteer;
        if (volunteer != null) {
            User listUser = UserList.getInstance().getUser(volunteer.getUsername());
            if (listUser instanceof Volunteer) {
                latestVolunteer = (Volunteer) listUser;
            }
        }
        if (latestVolunteer != null && latestVolunteer.getCredentials() != null) {
            for (Credential cred : latestVolunteer.getCredentials()) {
                String exp = cred.getExpirationDate() != null ? new java.text.SimpleDateFormat("MM/yyyy").format(cred.getExpirationDate()) : "";
                addCredentialRow(cred.getType(), cred.getIssuer(), exp, false, cred.isVerified());
            }
        }
    }
    /**
     * updates the availability toggle to switch between a volunteer being available for requests or not
     */
    @FXML
    private void handleAvailabilityToggle() {
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null && availableToggle != null) {
            volunteer.setAvailible(availableToggle.isSelected());
            availableToggle.setText(availableToggle.isSelected() ? "Available" : "Unavailable");
        }
    }
    /**
     * logs the user out of the volunteer profile and sends user to the landing screen when clicked
     * @throws IOException the error if switching the screen fails
     */
    @FXML
    private void logout() throws IOException {
        HurricaneApplication.getInstance().logout();
        App.setRoot("landing");
    }
    /**
     * this updates the expertise of a volunteer when a button is clicked to change it
     */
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
    /**
     * this deals with when a volunteer sumbits their credentials and adds it to the list of their credentials
     */
    @FXML
    private void handleSubmitCredential() {
        String type = credentialTypeCombo.getValue();
        if (type == null || type.isBlank()) {
            type = "Drivers License";
        }
        String issuer = (issuedByField.getText() != null && !issuedByField.getText().trim().isEmpty()) ? issuedByField.getText().trim() : 
            "Verified Issuer";
        java.time.format.DateTimeFormatter mmYyyyFmt = java.time.format.DateTimeFormatter.ofPattern("MM/yyyy");
        String expiryText = (expirationField.getEditor() != null && !expirationField.getEditor().getText().trim().isEmpty()) ? 
        expirationField.getEditor().getText().trim() : (expirationField.getValue() != null ? expirationField.getValue().format(mmYyyyFmt) : "");
        if (type == null || issuer.isEmpty() || expiryText.isEmpty()) return;
        LocalDate localExp;
        try {
            localExp = java.time.YearMonth.parse(expiryText, mmYyyyFmt).atDay(1);
        } catch (Exception e) {
            expirationField.getEditor().setStyle("-fx-border-color: red;");
            return;
        }
        expirationField.getEditor().setStyle("");
        boolean hasProof = (selectedProofFile != null);
        Date expDate = Date.from(localExp.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null) {
            Credential newCred = new Credential(type, issuer, expDate, false);
            volunteer.getCredentials().add(newCred);
            User listUser = UserList.getInstance().getUser(volunteer.getUsername());
            if (listUser instanceof Volunteer && listUser != volunteer) {
                ((Volunteer) listUser).getCredentials().add(newCred);
            }
            UserList.getInstance().save();
        }
        addCredentialRow(type, issuer, localExp.format(mmYyyyFmt), hasProof, false);

        issuedByField.clear();  
        expirationField.setValue(null);
        if (expirationField.getEditor() != null) expirationField.getEditor().clear();
        selectedProofFile = null;
        if (uploadProofButton != null) {
            uploadProofButton.setText("+ Upload proof");
        }
    }
    /**
     * this deals with a volunteer uploading a file to help prove their credentials
     */
    @FXML 
    private void handleUploadProof(){
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Credential Proof");
        selectedProofFile = chooser.showOpenDialog(issuedByField.getScene().getWindow());
        if (selectedProofFile != null && uploadProofButton != null) {
            uploadProofButton.setText("checkMark " + selectedProofFile.getName());
        }
    }
    /**
     * this make a row for credentials based on the credential information given
     * @param type the type of credentials
     * @param issuer the person who gave the credentials
     * @param expiry the experation date of the credentials
     * @param hasProof wither or not a volunteer has uploaded proof
     * @param isVerified wither or not the credential has been verified by a different user
     */
    private void addCredentialRow(String type, String issuer, String expiry, boolean hasProof, boolean isVerified) {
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
        Label statusBadge = new Label(isVerified ? "VERIFIED" : "PENDING REVIEW");
        statusBadge.getStyleClass().add(isVerified ? "tag-success" : "tag-warning");
        row.getChildren().addAll(info, statusBadge);
        credentialsListVBox.getChildren().add(row);
    }
    /**
     * gets the current volunteer for other methods to use
     * @return the current volunteer being used
     */
    private Volunteer getCurrentVolunteer() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        return (user instanceof Volunteer) ? (Volunteer) user : null;
    }
}
