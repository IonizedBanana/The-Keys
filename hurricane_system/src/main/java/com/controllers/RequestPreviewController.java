package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.*;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
/**
 * 
 * RequestPreviewController
 * @author LoganH627
 */
public class RequestPreviewController {
    public static Request selectedRequest;
    @FXML private Label titleLabel, subtitleLabel, urgencyLabel, helpTypeLabel, partyLabel, areaLabel, situationLabel;
    
    @FXML
    public void initialize() {
        if (selectedRequest == null) return;
        String area = (selectedRequest.getAddress() != null) ? selectedRequest.getAddress().toString() : "Charleston Area";

        titleLabel.setText(selectedRequest.getDescription());
        subtitleLabel.setText(selectedRequest.getResponderType().toString());
        urgencyLabel.setText(selectedRequest.getSeverity() + "/5");
        helpTypeLabel.setText(selectedRequest.getResponderType().toString());
        areaLabel.setText(area);
        situationLabel.setText(selectedRequest.getDescription().toString());
        partyLabel.setText(selectedRequest.getDescription());
    }
    @FXML
    private void handleBack() {
        try {
            App.setRoot("openrequests.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    @FXML 
    private void handleAcceptRequest() {
        if (selectedRequest == null) return;

        selectedRequest.setStatus(ResponseStatus.IN_PROGRESS);
        RequestList.getInstance().save();
        ActiveAssignmentController.activeRequest = selectedRequest;
        try {
            App.setRoot("activeassignment.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
