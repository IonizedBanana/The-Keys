package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

import com.hurricane.App;
import com.model.Credential;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the dispatcher's Volunteers tab: everyone who has signed up to
 * help, whether they're free, and the request they're on.
 */
public class DispatcherVolunteersController {

    private static final double EXPERTISE_WIDTH = 220;
    private static final double CREDENTIALS_WIDTH = 170;
    private static final double STATUS_WIDTH = 130;
    private static final double REQUEST_WIDTH = 260;

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private HBox statsRow;

    @FXML
    private HBox tableHead;

    @FXML
    private VBox volunteerList;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.VOLUNTEERS);
        ArrayList<Volunteer> volunteers = HurricaneApplication.getInstance().getVolunteers();
        volunteers.sort(Comparator.comparingInt(DispatcherHomeController::availabilityOrder));

        int[] counts = new int[3];
        for (Volunteer volunteer : volunteers) {
            counts[DispatcherHomeController.availabilityOrder(volunteer)]++;
        }
        statsRow.getChildren().setAll(
                stat("Available", counts[0], "top-success"),
                stat("On a request", counts[1], "top-warning"),
                stat("Off shift", counts[2], "top-info"));

        tableHead.getChildren().setAll(
                grow(new Label("Volunteer")),
                cell(new Label("Expertise"), EXPERTISE_WIDTH),
                cell(new Label("Credentials"), CREDENTIALS_WIDTH),
                cell(new Label("Status"), STATUS_WIDTH),
                cell(new Label("Working on"), REQUEST_WIDTH));

        if (volunteers.isEmpty()) {
            Label none = new Label("No volunteers have signed up yet.");
            none.getStyleClass().add("text-secondary");
            volunteerList.getChildren().add(none);
            return;
        }
        for (Volunteer volunteer : volunteers) {
            volunteerList.getChildren().add(row(volunteer));
        }
    }

    private HBox row(Volunteer volunteer) {
        Label name = new Label(volunteer.getFirstName() + " " + volunteer.getLastName());
        Label where = new Label("@" + volunteer.getUsername()
                + (volunteer.getAddress() == null ? "" : "  ·  " + volunteer.getAddress().getCity()));
        where.getStyleClass().add("caption");
        HBox who = new HBox(10, Ui.avatar(volunteer), new VBox(2, name, where));
        who.setAlignment(Pos.CENTER_LEFT);

        Label expertise = new Label(DispatcherHomeController.expertise(volunteer));
        expertise.setWrapText(true);

        int verified = 0;
        int pending = 0;
        if (volunteer.getCredentials() != null) {
            for (Credential credential : volunteer.getCredentials()) {
                if (credential.isVerified()) {
                    verified++;
                } else {
                    pending++;
                }
            }
        }
        Label credentials = new Label(verified + " verified" + (pending > 0 ? ", " + pending + " pending" : ""));
        Label identity = new Label(volunteer.getIdentityVerified() ? "Identity checked" : "Identity not checked");
        identity.getStyleClass().add("caption");
        VBox credentialBox = new VBox(2, credentials, identity);

        Request assigned = volunteer.getAssignedRequest();
        Node working;
        if (assigned == null) {
            working = new Label("—");
        } else {
            // the volunteer holds a saved copy; open the live one from the request list
            Request live = HurricaneApplication.getInstance().getRequest(assigned.getId());
            Request target = live == null ? assigned : live;
            Label link = new Label(Ui.shortId(target) + "  " + Ui.firstLine(target.getDescription()));
            link.getStyleClass().add("breadcrumb");
            link.setWrapText(true);
            link.setOnMouseClicked(event -> open(target));
            working = link;
        }

        HBox row = new HBox(12,
                grow(who),
                cell(expertise, EXPERTISE_WIDTH),
                cell(credentialBox, CREDENTIALS_WIDTH),
                cell(DispatcherHomeController.availabilityTag(volunteer), STATUS_WIDTH),
                cell(working, REQUEST_WIDTH));
        row.getStyleClass().add("divided-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void open(Request request) {
        try {
            DispatcherRequestController detail = App.setRootAndGetController("dispatcher-request");
            detail.setRequest(request);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static VBox stat(String caption, int value, String color) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        Label valueLabel = new Label(String.valueOf(value));
        valueLabel.getStyleClass().add("stat-value");
        VBox stat = new VBox(4, captionLabel, valueLabel);
        stat.getStyleClass().addAll("stat-card", color);
        HBox.setHgrow(stat, Priority.ALWAYS);
        stat.setPrefWidth(0);
        return stat;
    }

    private static Node cell(Node content, double width) {
        HBox cell = new HBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setMinWidth(width);
        cell.setPrefWidth(width);
        cell.setMaxWidth(width);
        return cell;
    }

    private static Node grow(Node content) {
        HBox cell = new HBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setMinWidth(160);
        cell.setPrefWidth(0);
        HBox.setHgrow(cell, Priority.ALWAYS);
        return cell;
    }
}
