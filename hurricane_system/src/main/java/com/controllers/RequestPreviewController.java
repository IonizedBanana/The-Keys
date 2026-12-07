package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.*;
import com.model.users.User;
import com.model.users.Volunteer;
import com.model.users.Victim;
import java.util.ArrayList;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
/**
 * 
 * RequestPreviewController the controller for the preview of a request when clicked screen of the volunteer user type
 * @author LoganH627
 */
public class RequestPreviewController {
    public static Request selectedRequest;
    public static Double selectedDistanceMiles;
    public static boolean selectedRecommended;

    @FXML private Label breadcrumbLabel, titleLabel, subtitleLabel, urgencyLabel, helpTypeLabel, partyLabel, areaLabel, situationLabel;
    @FXML private Label recommendedBadge, recommendedBannerText;
    @FXML private HBox recommendedBanner;
    @FXML private NavController navController;
    /**
     * sets up the screens when they are opening
     */
    @FXML
    public void initialize() {
        if(navController != null) {
            navController.setActive(NavController.Page.REQUESTS);
        }
        if (selectedRequest == null) return;
        String title = selectedRequest.getDescription();
        String area = (selectedRequest.getAddress() != null) ? selectedRequest.getAddress().toString() : "Charleston Area";
        String typeText = (selectedRequest.getResponderType() != null) ? selectedRequest.getResponderType().toString() : "General";
        String distText = (selectedDistanceMiles != null) ? String.format(" . %.1f mi from you", selectedDistanceMiles) : "";

        if (breadcrumbLabel != null) breadcrumbLabel.setText("Open Requests > " + title);
        titleLabel.setText(title);
        subtitleLabel.setText(typeText + " . " + area + distText);
        urgencyLabel.setText(selectedRequest.getSeverity() + "/5");
        helpTypeLabel.setText(typeText);
        areaLabel.setText(area);
        situationLabel.setText(title);
        partyLabel.setText(buildPartySummary(selectedRequest));

        if (recommendedBadge != null) {
            recommendedBadge.setVisible(selectedRecommended);
            recommendedBadge.setManaged(selectedRecommended);
        }
        if (recommendedBanner != null) {
            recommendedBanner.setVisible(selectedRecommended);
            recommendedBanner.setManaged(selectedRecommended);
            if (selectedRecommended && recommendedBannerText != null) {
                recommendedBannerText.setText("star Recommended for you: It is within 5 miles and needs " +typeText+ 
                " help, which matches your expertise.");
            }
        }
    }
    /**
     * sends user to the open requests screen when clicked
     */
    @FXML
    private void handleBack() {
        try {
            App.setRoot("openrequests");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    /**
     * adds the request to the volunteers active requests and then sends the user to the active requests screen 
     */
    @FXML 
    private void handleAcceptRequest() {
        if (selectedRequest == null) return;

        User user = HurricaneApplication.getInstance().getCurrentUser();
        if (user instanceof Volunteer) {
            Volunteer volunteer = (Volunteer) user;
            if (!volunteer.getIsAvailible() || volunteer.getAssignedRequest() != null) {
                return;
            }
            volunteer.setAssignedRequest(selectedRequest);
        }

        selectedRequest.setStatus(ResponseStatus.IN_PROGRESS);
        RequestList.getInstance().save();
        ActiveAssignmentController.activeRequest = selectedRequest;
        try {
            App.setRoot("activeassignment");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    /**
     * finds the party members of a request and returns a list of all of them
     * @param request the request that the party will come from
     * @return a string of the party members
     */
    private String buildPartySummary(Request request) {
        User user = request.getRequesteeUser();
        if (user instanceof Victim) {
            ArrayList<Victim.Person> fullParty = ((Victim) user).getFullParty();
            if (fullParty != null && !fullParty.isEmpty()) {
                int people = 0;
                int pets = 0;
                for (Victim.Person person : fullParty) {
                    if (person.isPet()) pets++;
                    else people++;
                }
                String peopleStr = people + (people == 1 ? " person" : " people");
                String petsStr = pets == 0 ? "no pets" : pets + (pets == 1 ? " pet" : " pets");
                return peopleStr + ", " + petsStr;
            }
        }
        return "1 person, no pets";
    }
}
