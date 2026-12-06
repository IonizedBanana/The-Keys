package com.controllers;


import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.RequestList;
import com.model.ResponseStatus;
import com.model.users.Admin;
import com.model.users.Dispatcher;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;



public class DispatcherBoardController {
    /** Injected from the fx:include with fx:id="nav" in dipsatcher-home.fxml. */
    @FXML
    private NavController navController;

    @FXML
    private VBox requestBox;

    @FXML
    private Button addButton;


        @FXML
        private void initialize() {
            navController.setActive(NavController.Page.HOME);

            HashMap<UUID, Request> requests = RequestList.getInstance().getRequestList();
            ArrayList<Request> h = new ArrayList<Request>();
            for (UUID hKey : requests.keySet()) {
                h.add(RequestList.getInstance().getRequest(hKey));
            }
            fill(requestBox, h, "No requests. Yay!");
        }

        //
        private static void fill(VBox list, ArrayList<Request> requests, String emptyText) {
        if (requests.isEmpty()) {
            Label none = new Label(emptyText);
            none.getStyleClass().add("text-secondary");
            list.getChildren().add(none);
            return;
        }
        for (Request request : requests) {
            if (request.getStatus() == ResponseStatus.COMPLETE) continue;
            list.getChildren().add(requestRow(request));
        }
    }

    private static HBox requestRow(Request request) {
        Label type = new Label(request.getResponderType() == null
                ? "Request" : request.getResponderType().ASCII + " Request");
        type.getStyleClass().add("h3");

        Label summary = new Label(firstLine(request.getDescription()));
        summary.getStyleClass().add("text-secondary");
        summary.setWrapText(true);

        String where = request.getAddress() == null ? "" : request.getAddress().getCity() + "  ·  ";
        Label details = new Label(where + "Urgency " + request.getSeverity() + " / 5");
        details.getStyleClass().add("caption");

        VBox text = new VBox(2, type, summary, details);
        HBox.setHgrow(text, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.SOMETIMES);

        Button button1 = new Button("View");
        HBox.setHgrow(button1, Priority.ALWAYS);
        button1.setOnAction(event -> {
            ((Dispatcher) HurricaneApplication.getInstance().getCurrentUser()).setNowViewing(request);
            try {
                App.setRoot("dispatcher-view-request");
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        HBox row = new HBox(12, text, spacer, statusTag(request.getStatus()), button1);
        row.getStyleClass().add("divided-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Label statusTag(ResponseStatus status) {
        Label tag = new Label(status == null ? "UNKNOWN" : status.ASCII.toUpperCase());
        tag.getStyleClass().add("tag");
        tag.setMinWidth(Region.USE_PREF_SIZE);
        if (status == null) {
            tag.getStyleClass().add("tag-neutral");
            return tag;
        }
        switch (status) {
            case COMPLETE:
                tag.getStyleClass().add("tag-success");
                break;
            case IN_PROGRESS:
                tag.getStyleClass().add("tag-warning");
                break;
            case ASSIGNED:
                tag.getStyleClass().add("tag-info");
                break;
            case MORE_INFO_NEEDED:
                tag.getStyleClass().add("tag-danger");
                break;
            default:
                tag.getStyleClass().add("tag-neutral");
        }
        return tag;
    }


    /** The first line of a description, since the party size is added on its own line. */
    private static String firstLine(String text) {
        if (text == null || text.isBlank()) {
            return "No description";
        }
        return text.strip().split("\n", 2)[0];
    }
    //

}
