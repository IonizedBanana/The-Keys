package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import com.hurricane.App;
import com.model.Alert;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneStatus;
import com.model.Request;
import com.model.RequestList;
import com.model.ResponseStatus;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the admin home screen: every hurricane, with a way to add or edit
 * one, and a few numbers on who the storms reach.
 */
public class AdminHomeController {

    private static final double CATEGORY_WIDTH = 90;
    private static final double STATUS_WIDTH = 130;
    private static final double LOCATION_WIDTH = 320;
    private static final double ACTION_WIDTH = 60;

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private HBox tableHead;

    @FXML
    private VBox stormList;

    @FXML
    private HBox statsRow;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.HURRICANES);
        HurricaneApplication app = HurricaneApplication.getInstance();

        tableHead.getChildren().setAll(
                grow(new Label("Name")),
                cell(new Label("Category"), CATEGORY_WIDTH),
                cell(new Label("Status"), STATUS_WIDTH),
                cell(new Label("Current location"), LOCATION_WIDTH),
                cell(new Label(""), ACTION_WIDTH));

        ArrayList<Hurricane> storms = app.getHurricanes();
        if (storms.isEmpty()) {
            Label none = new Label("No hurricanes yet. Add one when a storm forms.");
            none.getStyleClass().add("text-secondary");
            stormList.getChildren().add(none);
        }
        for (Hurricane storm : storms) {
            stormList.getChildren().add(stormRow(storm));
        }

        int open = 0;
        for (Request request : RequestList.getInstance().getRequestList().values()) {
            if (request.getStatus() != ResponseStatus.COMPLETE) {
                open++;
            }
        }
        ArrayList<Alert> sent = app.getSentAlerts();
        int today = 0;
        for (Alert alert : sent) {
            if (Ui.isToday(alert.getTimestamp())) {
                today++;
            }
        }
        statsRow.getChildren().setAll(
                stat("Users in affected areas", String.valueOf(app.countUsersAffected()),
                        "Living where an active storm is, has been, or is headed", "top-warning"),
                stat("Alerts sent today", String.valueOf(today),
                        sent.isEmpty() ? "None sent yet" : "Last one " + Ui.when(sent.get(0).getTimestamp()), "top-info"),
                stat("Open requests", String.valueOf(open), "Waiting on dispatchers and volunteers", "top-primary"));
    }

    private HBox stormRow(Hurricane storm) {
        Label icon = new Label("≋");
        icon.getStyleClass().add(storm.getStatus() == HurricaneStatus.OVER ? "text-muted" : "text-warning");
        Label name = new Label(Ui.stormName(storm));
        HBox nameBox = new HBox(10, icon, name);
        nameBox.setAlignment(Pos.CENTER_LEFT);

        Label category = new Label(String.valueOf(storm.getCategory()));
        category.getStyleClass().add("h3");

        int path = storm.getPredictedPath().size();
        int areas = storm.getImpactArea().size();
        String extra = storm.getStatus() == HurricaneStatus.OVER
                ? areas + (areas == 1 ? " area" : " areas") + " affected"
                : path + (path == 1 ? " path point" : " path points");
        Label location = new Label(Ui.place(storm.getCurrentAddress()) + "  ·  " + extra);

        Button edit = new Button(storm.getStatus() == HurricaneStatus.OVER ? "View" : "Edit");
        edit.getStyleClass().add("link");
        edit.setOnAction(event -> open(storm));

        HBox row = new HBox(12,
                grow(nameBox),
                cell(category, CATEGORY_WIDTH),
                cell(Ui.stormTag(storm.getStatus()), STATUS_WIDTH),
                cell(location, LOCATION_WIDTH),
                cell(edit, ACTION_WIDTH));
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setOnMouseClicked(event -> open(storm));
        return row;
    }

    private static VBox stat(String caption, String value, String note, String color) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        Label noteLabel = new Label(note);
        noteLabel.getStyleClass().add("caption");
        VBox stat = new VBox(6, captionLabel, valueLabel, noteLabel);
        stat.getStyleClass().addAll("stat-card", color);
        HBox.setHgrow(stat, Priority.ALWAYS);
        stat.setPrefWidth(0);
        return stat;
    }

    @FXML
    private void addHurricane() {
        open(null);
    }

    private void open(Hurricane storm) {
        try {
            AdminHurricaneController editor = App.setRootAndGetController("admin-hurricane");
            editor.setHurricane(storm);
        } catch (IOException e) {
            e.printStackTrace();
        }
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
