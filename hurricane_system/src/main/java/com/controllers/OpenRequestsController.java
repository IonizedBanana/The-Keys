package com.controllers;

import java.io.IOException;

import com.hurricane.*;
import com.model.*;
import com.model.users.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.*;
/**
 * 
 * OpenRequestsController
 * @author LoganH627
 */
public class OpenRequestsController {

    @FXML private VBox requestListVBox;
    @FXML private ToggleButton filterAll, filterTravel, filterMedical, filterResource, filterAssistance;
    @FXML private ToggleButton availableToggle;
    @FXML private VBox activeAssignmentCard;
    @FXML private Label activeStatusBadge, activeTitleLabel, activeMetLabel;

    private ToggleGroup filterGroup;
    private FilteredList<Request> filteredRequests;

    @FXML
    public void initialize() { 
        filterGroup = new ToggleGroup();
        filterAll.setToggleGroup(filterGroup);
        filterTravel.setToggleGroup(filterGroup);
        filterMedical.setToggleGroup(filterGroup);
        filterResource.setToggleGroup(filterGroup);
        filterAssistance.setToggleGroup(filterGroup);

        ObservableList<Request> allRequests = FXCollections.observableArrayList(RequestList.getInstance().getRequestList().values());
        filteredRequests = new FilteredList<>(allRequests, r -> true);
        renderRequestCards();
        updateActiveSidebar();
    }
    @FXML
    private void handleFilter() { 
        ToggleButton selected = (ToggleButton) filterGroup.getSelectedToggle();
        String category = (selected == null) ? "All types" : selected.getText();
        filteredRequests.setPredicate(request -> category.equals("All types") || request.getResponderType().toString().equalsIgnoreCase(category));
        renderRequestCards();
    }
    private void renderRequestCards() {
        requestListVBox.getChildren().clear();
        for (Request request : filteredRequests) {
            requestListVBox.getChildren().add(createRequestRow(request));
        }
    }
    private HBox createRequestRow(Request request) {
        HBox card = new HBox(14);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14, 16, 14, 16));
        VBox textColumn = new VBox(4);
        HBox.setHgrow(textColumn, Priority.ALWAYS);
        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label titleLabel = new Label(request.getDescription());
        titleLabel.getStyleClass().add("h3");
        Label badgeLabel = new Label();
        titleRow.getChildren().addAll(titleLabel, badgeLabel);
        String area = (request.getAddress() != null) ? request.getAddress().toString() : "Local Area";
        Label metaLabel = new Label(request.getResponderType().toString() + " . " + area);
        metaLabel.getStyleClass().add("text-muted");
        textColumn.getChildren().addAll(titleRow, metaLabel);
        Label urgencyLabel = new Label(request.getSeverity() + "/5  >");
        urgencyLabel.getStyleClass().add("text-secondary");
        boolean isTaken = (request.getStatus() != ResponseStatus.WAITING);
        if (isTaken) {
            card.setOpacity(0.45);
            badgeLabel.setText("TAKEN");
            badgeLabel.getStyleClass().add("text-muted");
        } else {
            badgeLabel.setVisible(false);
            badgeLabel.setManaged(false);
            card.setStyle("-fx-cursor: hand;");
            card.setOnMouseClicked(e -> { RequestPreviewController.selectedRequest = request; 
                try {
                    App.setRoot("request-preview");
                } catch (IOException e1) {
                    e1.printStackTrace();
                } });
        }
        card.getChildren().addAll(textColumn, urgencyLabel);
        return card;
    }
    private void updateActiveSidebar() {
        Request active = RequestList.getInstance().getRequestList().values().stream()
                .filter(r -> r.getStatus() != ResponseStatus.WAITING)
                .findFirst()
                .orElse(null);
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
            activeMetLabel.setText(shortId + " . " + name);
        }
    }
    @FXML
    private void handleOpenAssignment() {
        try {
            App.setRoot("active-assignment.fxml");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
        
}