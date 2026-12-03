package com.controllers;

import com.model.*;
import com.model.users.User;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import java.io.File;
/**
 * 
 * ActiveAssignmentController
 * @author LoganH627
 */
public class ActiveAssignmentController {
    public static Request activeRequest;

    @FXML private Label titleLabel, statusBadge, metaLabel;
    @FXML private Label requestByLabel, addressLabel,situationLabel, medicalNoteLabel;
    @FXML private Label bestShelterName, bestShelterMeta, bestShelterNeeds, otherFitsLabel;
    @FXML private Button callButton;
    @FXML private ToggleButton statusAssigned, statusInProgress, statusMoreInfo;

    private ToggleGroup statusGroup;
    private User requesteeUser;

    @FXML
    public void initialize() {
        if ( activeRequest == null) return;
        requesteeUser = activeRequest.getRequesteeUser();
        String fullName = (requesteeUser != null) ? requesteeUser.getFirstName() + " " +requesteeUser.getLastName() : 
        activeRequest.getRequestee();
        titleLabel.setText(activeRequest.getDescription());
        statusBadge.setText(activeRequest.getStatus().toString());
        String shortId = "#" + activeRequest.getId().toString().substring(0, 6).toUpperCase();
        metaLabel.setText(shortId + " . Urgency " + activeRequest.getSeverity() + "/5");
        requestByLabel.setText(fullName);
        addressLabel.setText(activeRequest.getAddress() != null ? activeRequest.getAddress().toString() : "");
        situationLabel.setText(activeRequest.getDescription());
        medicalNoteLabel.setText(activeRequest.getMedicalNote() != null ? activeRequest.getMedicalNote() : "None");

        String firstName = fullName.split(" ")[0];
        callButton.setText("Call " + firstName);
        statusGroup = new ToggleGroup();
        statusAssigned.setToggleGroup(statusGroup);
        statusInProgress.setToggleGroup(statusGroup);
        statusMoreInfo.setToggleGroup(statusGroup);
        if (activeRequest.getStatus() == ResponseStatus.ASSIGNED) {
            statusAssigned.setSelected(true);
        } else if (activeRequest.getStatus() == ResponseStatus.IN_PROGRESS) {
            statusInProgress.setSelected(true);
        } else {
            statusMoreInfo.setSelected(true);
        }
        statusGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String text = ((ToggleButton) newVal).getText();
                if (text.equalsIgnoreCase("Assigned")) {
                    activeRequest.setStatus(ResponseStatus.ASSIGNED);
                } else if (text.equalsIgnoreCase("In progress")) {
                    activeRequest.setStatus(ResponseStatus.IN_PROGRESS);
                } else {
                    activeRequest.setStatus(ResponseStatus.MORE_INFO_NEEDED);
                }
                statusBadge.setText(activeRequest.getStatus().toString());
                RequestList.getInstance().save();
            }
        });
        loadBestShelter();
    }
    private void loadBestShelter() {
        //TODO connect to ShelterList
    }
    @FXML
    private void handleExportTripSheet() {
        if (activeRequest == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("TripSheet_" + activeRequest.getId().toString().substring(0, 6) + ".txt");
        File file = chooser.showSaveDialog(titleLabel.getScene().getWindow());
        if (file != null) {
            //TODO call request.java export method 
        }
    }
    @FXML
    private void handleCallRequester() {
        if ( activeRequest == null) return;
        String name = (requesteeUser != null) ? requesteeUser.getFirstName() + " " + requesteeUser.getLastName() :
        activeRequest.getRequestee();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Calling requester");
        alert.setHeaderText("Calling " + name);
        alert.setContentText("Connecting call to " + name + "...");
        alert.showAndWait();
    }

    
}
