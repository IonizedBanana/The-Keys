package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.hurricane.*;
import com.model.*;
import com.model.location.*;
import com.model.users.User;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.*;
import javafx.application.Platform;
import javafx.concurrent.Task;
/**
 * 
 * OpenRequestsController the controller for the requests screen of the volunteer user type
 * @author LoganH627
 */
public class OpenRequestsController {

    @FXML private VBox requestListVBox;
    @FXML private ToggleButton filterAll, filterTravel, filterMedical, filterResource, filterAssistance;
    @FXML private ToggleButton availableToggle;
    @FXML private FlowPane expertiseTagsPane;
    @FXML private VBox activeAssignmentCard;
    @FXML private Label activeStatusBadge, activeTitleLabel, activeMetaLabel;
    @FXML private NavController navController;

    private ToggleGroup filterGroup;
    private List<Request> allRequests = new ArrayList<>();
    private final Map<Request, Double> distanceCache = new HashMap<>();
    /**
     * 
     * sets up the screens when they are opening
     */
    @FXML
    public void initialize() { 
        filterGroup = new ToggleGroup();
        filterAll.setToggleGroup(filterGroup);
        filterTravel.setToggleGroup(filterGroup);
        filterMedical.setToggleGroup(filterGroup);
        filterResource.setToggleGroup(filterGroup);
        filterAssistance.setToggleGroup(filterGroup);
        filterAll.setSelected(true);

        if(navController != null) {
            navController.setActive(NavController.Page.REQUESTS);
        }

        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null && availableToggle != null) {
            availableToggle.setSelected(volunteer.getIsAvailible());
            availableToggle.setText(volunteer.getIsAvailible() ? "Available" : "Unavailable");
        }
        if (expertiseTagsPane != null && volunteer != null && volunteer.getFieldsOfExpertise() != null) {
            expertiseTagsPane.getChildren().clear();
            if (volunteer.getFieldsOfExpertise().isEmpty()) {
                Label none = new Label("NONE SELECTED");
                none.getStyleClass().addAll("tag", "tag-neutral");
                expertiseTagsPane.getChildren().add(none);
            } else {
                for (ResponseType rt : volunteer.getFieldsOfExpertise()) {
                    Label tag = new Label(rt.toString());
                    tag.getStyleClass().addAll("tag", "tag-info");
                    expertiseTagsPane.getChildren().add(tag);
                }
            }
        }
        allRequests = new ArrayList<>(RequestList.getInstance().getRequestList().values());
        updateActiveSidebar();
        renderRequestCards();
        loadDistancesAsync();
    }
    /**
     * is the method for checking the toggle of a filter when clicking a request filter 
     */
    @FXML
    private void handleFilter() { 
        if (filterGroup.getSelectedToggle() == null) {
            filterAll.setSelected(true);
        }
        renderRequestCards();
    }
    /**
     * sets up the availability toggle to switch between a volunteer being available for requests or not
     */
    @FXML
    private void handleAvailabilityToggle() {
        Volunteer volunteer = getCurrentVolunteer();
        if (volunteer != null && availableToggle != null) {
            volunteer.setAvailible(availableToggle.isSelected());
            availableToggle.setText(availableToggle.isSelected() ? "Available" : "Unavailable");
        }
        renderRequestCards();
    }
    /**
     * gets the current volunteer for other methods to use
     * @return the current volunteer being used
     */
    private Volunteer getCurrentVolunteer() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        return (user instanceof Volunteer) ? (Volunteer) user : null;
    }
    /**
     * this method tells wither a request is recommended for the current volunteer
     * @param request an open request 
     * @param volunteer the volunteer looking for a request
     * @return returns wither a request is recommended for a volunteer based on distance and expertise
     */
    private boolean isRecommended(Request request, Volunteer volunteer) {
        if (request.getStatus() != ResponseStatus.WAITING || volunteer == null) return false;
        Double miles = distanceCache.get(request);
        if (miles == null || miles > 5.0) return false;
        ArrayList<ResponseType> expertise = volunteer.getFieldsOfExpertise();
        return expertise != null && expertise.contains(request.getResponderType());
    }
    /**
     * checks to see if a volunteer already has a request so then they couldn't get anymore 
     * @param volunteer the volunteer using the app 
     * @return wither or not a volunteer can accept a new request
     */
    private boolean canAcceptRequests(Volunteer volunteer) {
        if (volunteer == null) return true;
        boolean hasActive = volunteer.getAssignedRequest() != null && volunteer.getAssignedRequest().getStatus() != ResponseStatus.COMPLETE;
        return volunteer.getIsAvailible() && !hasActive;
    }
    /**
     * this makes the request card for the list to show up on the page
     */
    private void renderRequestCards() {
        requestListVBox.getChildren().clear();
        ToggleButton selected = (ToggleButton) filterGroup.getSelectedToggle();
        String category = (selected == null) ? "All Types" : selected.getText();
        Volunteer volunteer = getCurrentVolunteer();
        List<Request> visible = new ArrayList<>();
        for (Request request : allRequests) {
            boolean matchesFilter = category.equalsIgnoreCase("All Types") || (request.getResponderType() != null 
                && request.getResponderType().toString().equalsIgnoreCase(category));
            if(matchesFilter) {
                visible.add(request);
            }
        }
        visible.sort(Comparator.comparing((Request request) -> request.getStatus() != ResponseStatus.WAITING)
            .thenComparing((Request request) -> !isRecommended(request, volunteer))
            .thenComparingDouble(request -> distanceCache.getOrDefault(request, Double.MAX_VALUE)));
        for (Request request : visible) {
            requestListVBox.getChildren().add(createRequestRow(request, volunteer));
        }
    }
    /**
     * makes the row for the requests based on the requests given
     * @param request the request for the box
     * @param volunteer the volunteer using the app
     * @return the horisantal box that is for the request card
     */
    private HBox createRequestRow(Request request, Volunteer volunteer) {
        HBox card = new HBox(14);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("list-row");
        card.setPadding(new Insets(14, 16, 14, 16));
        VBox textColumn = new VBox(4);
        HBox.setHgrow(textColumn, Priority.ALWAYS);
        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label titleLabel = new Label(request.getDescription());
        titleLabel.getStyleClass().add("h3");
        Label badgeLabel = new Label();
        boolean isTaken = (request.getStatus() != ResponseStatus.WAITING);
        boolean recommended = isRecommended(request, volunteer);

        if (isTaken) {
            badgeLabel.setText("TAKEN");
            badgeLabel.getStyleClass().addAll("tag", "tag-neutral");
        } else if (recommended) {
            badgeLabel.setText("RECOMMENDED");
            badgeLabel.getStyleClass().addAll("tag", "tag-info");
        } else {
            badgeLabel.setVisible(false);
            badgeLabel.setManaged(false);
        }
        titleRow.getChildren().addAll(titleLabel, badgeLabel);
        String typeStr = (request.getResponderType() != null) ? request.getResponderType().toString() : "GENERAL";
        String area = (request.getAddress() != null) ? request.getAddress().toString() : "Local Area";
        String distText = distanceCache.containsKey(request) ? String.format(" . %.1f mi away", distanceCache.get(request)) : "";
        Label metaLabel = new Label(typeStr + " . " + area + distText);
        metaLabel.getStyleClass().add("caption");
        textColumn.getChildren().addAll(titleRow, metaLabel);
        Label urgencyLabel = new Label(request.getSeverity() + "/5  >");
        urgencyLabel.getStyleClass().add("caption");
        boolean locked = isTaken || !canAcceptRequests(volunteer);
        if (locked) {
            card.setOpacity(0.5);
        } else {
            card.setStyle("-fx-cursor: hand;");
            card.setOnMouseClicked(e -> { RequestPreviewController.selectedRequest = request; 
                RequestPreviewController.selectedDistanceMiles = distanceCache.get(request);
                RequestPreviewController.selectedRecommended = recommended;
                try {
                    App.setRoot("requestpreview");
                } catch (IOException e1) {
                    e1.printStackTrace();
                } });
        }
        card.getChildren().addAll(textColumn, urgencyLabel);
        return card;
    }
    /**
     * loads the distance between the requests address and the volunteers address in the background then adds them to be used
     * in the request cards
     */
    private void loadDistancesAsync() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        Address home = (user != null) ? user.getAddress() : null;
        Task<Map<Request, Double>> task = new Task<>() {
            @Override
            protected Map<Request, Double> call() throws Exception {
                Map<Request, Double> computed = new HashMap<>();
                Coordinates start = (home != null) ? MapTools.getInstance().getCoordinates(home) : 
                    new Coordinates(32.7765, -79.9311);
                for (Request request : allRequests) {
                    if (request.getAddress() != null) {
                        try {
                            Coordinates end = MapTools.getInstance().getCoordinates(request.getAddress());
                            computed.put(request, calculateMiles(start, end));
                        } catch (Exception ignored) {

                        }
                    }
                }
                return computed;
            }
        };
        task.setOnSucceeded(e -> { distanceCache.putAll(task.getValue());
            Platform.runLater(this::renderRequestCards);
        });
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
    /**
     * calculates the miles between a volunteers location and a requests location to find the distance
     * @param a the coordinates of a location
     * @param b the coordinates of another location
     * @return the amount of miles inbetween the two locations
     */
    private double calculateMiles(Coordinates a, Coordinates b) {
        double earthRadiusMiles = 3958.8;
        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * earthRadiusMiles * Math.asin(Math.sqrt(h));
    }
    /**
     * updates wither or not a volunteer has an open request and if so shows the open request box on the screen
     */
    private void updateActiveSidebar() {
        Volunteer volunteer = getCurrentVolunteer();
        Request active = (volunteer != null) ? volunteer.getAssignedRequest() : null;
        if (active == null) {
            active = RequestList.getInstance().getRequestList().values().stream()
                .filter(r -> r.getStatus() != ResponseStatus.WAITING && r.getStatus() != ResponseStatus.COMPLETE)
                .findFirst()
                .orElse(null);
        }
        boolean hasActive = (active != null);
        activeAssignmentCard.setVisible(hasActive);
        activeAssignmentCard.setManaged(hasActive);
        if (hasActive) {
            ActiveAssignmentController.activeRequest = active;
            activeTitleLabel.setText(active.getDescription());
            activeStatusBadge.setText(active.getStatus().toString());

            User u = active.getRequesteeUser();
            String name = (u != null) ? u.getFirstName() + " " + u.getLastName() : active.getRequestee();
            String shortId = "#" + active.getId().toString().substring(0, 6).toUpperCase();
            activeMetaLabel.setText(shortId + " . " + name);
        }
    }
    /**
     * sends user to the active assignment screen when clicked
     */
    @FXML
    private void handleOpenAssignment() {
        try {
            App.setRoot("activeassignment");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
        
}