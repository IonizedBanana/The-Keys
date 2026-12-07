package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

import com.hurricane.App;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.RequestList;
import com.model.ResponseStatus;
import com.model.users.User;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controls the dispatch board: counts by status, every request by urgency,
 * and which volunteers are free. Clicking a request opens it.
 */
public class DispatcherHomeController {

    /** Column widths, shared by the heading row and every request row. */
    private static final double URGENCY_WIDTH = 52;
    private static final double AREA_WIDTH = 120;
    private static final double REQUESTER_WIDTH = 120;
    private static final double STATUS_WIDTH = 136;
    private static final double VOLUNTEER_WIDTH = 110;

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label subtitleLabel;

    @FXML
    private HBox statsRow;

    @FXML
    private Label listTitle;

    @FXML
    private CheckBox showCompleted;

    @FXML
    private HBox tableHead;

    @FXML
    private VBox requestList;

    @FXML
    private Label volunteerCount;

    @FXML
    private VBox volunteerList;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.DISPATCH);
        Hurricane storm = NavController.activeStorm();
        subtitleLabel.setText((storm == null ? "No active storm" : "Hurricane " + storm.getName())
                + "  ·  Most urgent first  ·  Click a request to open it");

        tableHead.getChildren().setAll(
                cell(new Label("Urgency"), URGENCY_WIDTH),
                grow(new Label("Request")),
                cell(new Label("Area"), AREA_WIDTH),
                cell(new Label("Requested by"), REQUESTER_WIDTH),
                cell(new Label("Status"), STATUS_WIDTH),
                cell(new Label("Volunteer"), VOLUNTEER_WIDTH),
                cell(new Label(""), 16));
        refresh();
    }

    @FXML
    private void refresh() {
        ArrayList<Request> all = new ArrayList<Request>(RequestList.getInstance().getRequestList().values());
        showStats(all);
        showRequests(all);
        showVolunteers();
    }

    private void showStats(ArrayList<Request> all) {
        statsRow.getChildren().setAll(
                stat("Waiting", count(all, ResponseStatus.WAITING), "top-info"),
                stat("Needs info", count(all, ResponseStatus.MORE_INFO_NEEDED), "top-warning"),
                stat("Assigned", count(all, ResponseStatus.ASSIGNED), "top-primary"),
                stat("In progress", count(all, ResponseStatus.IN_PROGRESS), "top-warning"),
                stat("Completed", count(all, ResponseStatus.COMPLETE), "top-success"));
    }

    private static int count(ArrayList<Request> requests, ResponseStatus status) {
        int count = 0;
        for (Request request : requests) {
            if (request.getStatus() == status) {
                count++;
            }
        }
        return count;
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

    private void showRequests(ArrayList<Request> all) {
        boolean completed = showCompleted.isSelected();
        ArrayList<Request> shown = new ArrayList<Request>();
        for (Request request : all) {
            if (completed || request.getStatus() != ResponseStatus.COMPLETE) {
                shown.add(request);
            }
        }
        // most urgent first, completed last
        shown.sort(Comparator.comparing((Request r) -> r.getStatus() == ResponseStatus.COMPLETE)
                .thenComparing(Comparator.comparingInt(Request::getSeverity).reversed()));
        listTitle.setText((completed ? "All requests" : "Open requests") + "  (" + shown.size() + ")");

        requestList.getChildren().clear();
        if (shown.isEmpty()) {
            Label none = new Label(completed ? "No requests yet." : "No open requests. Nice work.");
            none.getStyleClass().add("text-secondary");
            requestList.getChildren().add(none);
            return;
        }
        for (Request request : shown) {
            requestList.getChildren().add(requestRow(request));
        }
    }

    private HBox requestRow(Request request) {
        HurricaneApplication app = HurricaneApplication.getInstance();

        Label what = new Label(Ui.firstLine(request.getDescription()));
        what.setWrapText(true);
        Label type = new Label(request.getResponderType() == null ? "Request" : request.getResponderType().ASCII);
        type.getStyleClass().add("caption");
        VBox text = new VBox(2, what, type);

        User requester = request.getRequesteeUser();
        Volunteer volunteer = app.getAssignedVolunteer(request);
        Label area = new Label(request.getAddress() == null ? "Unknown" : request.getAddress().getCity());
        Label by = new Label(requester == null ? "@" + request.getRequestee()
                : requester.getFirstName() + " " + requester.getLastName());
        Label assigned = new Label(volunteer == null ? "—" : volunteer.getFirstName() + " " + volunteer.getLastName());
        Label chevron = new Label("›");
        chevron.getStyleClass().add("row-chevron");

        HBox row = new HBox(12,
                cell(Ui.urgencyBars(request.getSeverity()), URGENCY_WIDTH),
                grow(text),
                cell(area, AREA_WIDTH),
                cell(by, REQUESTER_WIDTH),
                cell(Ui.statusTag(request.getStatus()), STATUS_WIDTH),
                cell(assigned, VOLUNTEER_WIDTH),
                cell(chevron, 16));
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setOnMouseClicked(event -> open(request));
        return row;
    }

    private void showVolunteers() {
        ArrayList<Volunteer> volunteers = HurricaneApplication.getInstance().getVolunteers();
        // free volunteers first, then those on a request, then off shift
        volunteers.sort(Comparator.comparingInt(DispatcherHomeController::availabilityOrder));
        long free = volunteers.stream().filter(v -> availabilityOrder(v) == 0).count();
        volunteerCount.setText(free + " of " + volunteers.size() + " available");

        volunteerList.getChildren().clear();
        if (volunteers.isEmpty()) {
            Label none = new Label("No volunteers have signed up yet.");
            none.getStyleClass().add("text-secondary");
            volunteerList.getChildren().add(none);
            return;
        }
        for (Volunteer volunteer : volunteers) {
            volunteerList.getChildren().add(volunteerRow(volunteer));
        }
    }

    /** One volunteer in the side list: avatar, name, expertise and status. */
    static HBox volunteerRow(Volunteer volunteer) {
        Label name = new Label(volunteer.getFirstName() + " " + volunteer.getLastName());
        Label expertise = new Label(expertise(volunteer));
        expertise.getStyleClass().add("caption");
        expertise.setWrapText(true);
        VBox text = new VBox(2, name, expertise);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox row = new HBox(10, Ui.avatar(volunteer), text, availabilityTag(volunteer));
        row.getStyleClass().add("divided-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** "Medical · Travel", or "No expertise listed". */
    static String expertise(Volunteer volunteer) {
        if (volunteer.getFieldsOfExpertise() == null || volunteer.getFieldsOfExpertise().isEmpty()) {
            return "No expertise listed";
        }
        StringBuilder text = new StringBuilder();
        for (var field : volunteer.getFieldsOfExpertise()) {
            text.append(text.length() == 0 ? "" : "  ·  ").append(field.ASCII);
        }
        return text.toString();
    }

    /** 0 available, 1 on a request, 2 off shift. */
    static int availabilityOrder(Volunteer volunteer) {
        if (volunteer.getAssignedRequest() != null) {
            return 1;
        }
        return volunteer.getIsAvailible() ? 0 : 2;
    }

    static Label availabilityTag(Volunteer volunteer) {
        switch (availabilityOrder(volunteer)) {
            case 0:
                return Ui.tag("Available", "tag-success");
            case 1:
                return Ui.tag("On a request", "tag-warning");
            default:
                return Ui.tag("Off shift", "tag-info");
        }
    }

    private void open(Request request) {
        try {
            DispatcherRequestController detail = App.setRootAndGetController("dispatcher-request");
            detail.setRequest(request);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static Node cell(Node content, double width) {
        HBox cell = new HBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        // text columns may squeeze a little on narrow windows; tags and bars keep their size
        cell.setMinWidth(content instanceof Label label && !label.getStyleClass().contains("tag") ? width * 0.75 : width);
        cell.setPrefWidth(width);
        cell.setMaxWidth(width);
        if (content instanceof Label label) {
            label.setMaxWidth(width);
            label.setWrapText(true);
        }
        return cell;
    }

    private static Node grow(Node content) {
        HBox cell = new HBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setMinWidth(120);
        cell.setPrefWidth(0);
        HBox.setHgrow(cell, Priority.ALWAYS);
        if (content instanceof Region region) {
            HBox.setHgrow(region, Priority.ALWAYS);
        }
        return cell;
    }
}
