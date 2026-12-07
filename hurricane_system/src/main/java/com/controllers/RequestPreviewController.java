package com.controllers;

import java.io.IOException;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.users.User;
import com.model.users.Victim;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Controls the request preview a volunteer sees before accepting. It only
 * shows what's safe to share; the requester's name, exact address, phone and
 * medical notes unlock once they accept.
 *
 * Opened from Open Requests with {@link #setRequest(Request)}.
 */
public class RequestPreviewController {

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label crumbLabel;

    @FXML
    private Label titleLabel;

    @FXML
    private HBox tagBox;

    @FXML
    private Label subtitleLabel;

    @FXML
    private Button acceptButton;

    @FXML
    private HBox recommendBanner;

    @FXML
    private Label recommendText;

    @FXML
    private Label messageLabel;

    @FXML
    private GridPane infoGrid;

    @FXML
    private GridPane lockedGrid;

    private Request request;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.REQUESTS);
        Ui.show(messageLabel, false);
        int row = 0;
        for (String locked : new String[] { "Name", "Exact address", "Phone number", "Medical notes" }) {
            Label caption = new Label(locked);
            caption.getStyleClass().add("caption");
            caption.setMinWidth(110);
            Region bar = new Region();
            bar.getStyleClass().add("redacted");
            bar.setPrefWidth(200);
            GridPane.setHgrow(bar, Priority.ALWAYS);
            lockedGrid.add(caption, 0, row);
            lockedGrid.add(bar, 1, row++);
        }
    }

    /**
     * Shows a request. Called by Open Requests right after loading this screen.
     *
     * @param request the request
     */
    public void setRequest(Request request) {
        this.request = request;
        HurricaneApplication app = HurricaneApplication.getInstance();
        String title = Ui.firstLine(request.getDescription());
        crumbLabel.setText(title);
        titleLabel.setText(title);

        boolean recommended = OpenRequestsController.isRecommended(request);
        tagBox.getChildren().setAll(Ui.statusTag(request.getStatus()));
        if (recommended) {
            tagBox.getChildren().add(Ui.tag("Recommended", "tag-success"));
        }
        String type = request.getResponderType() == null ? "Request" : request.getResponderType().ASCII;
        String miles = OpenRequestsController.distance(request);
        subtitleLabel.setText(type + "  ·  " + area() + (miles == null ? "" : "  ·  " + miles + " from you"));

        Ui.show(recommendBanner, recommended);
        recommendText.setText("Recommended for you: it's " + (miles == null ? "in your city" : "within "
                + (int) OpenRequestsController.NEARBY_MILES + " miles") + " and needs " + type
                + " help, which matches your expertise.");

        infoGrid.getChildren().clear();
        int row = 0;
        HBox urgency = new HBox(8, Ui.urgencyBars(request.getSeverity()), new Label(request.getSeverity() + "/5"));
        urgency.setAlignment(Pos.CENTER_LEFT);
        row = info(row, "Urgency", urgency);
        row = info(row, "Type of help", new Label(type));
        row = info(row, "Party", new Label(party()));
        row = info(row, "General area", new Label(area()));
        Label situation = new Label(situation());
        situation.setWrapText(true);
        info(row, "Situation", situation);

        String reason = app.whyCantAccept(request);
        acceptButton.setDisable(reason != null);
        acceptButton.setTooltip(reason == null ? null : new Tooltip(reason));
        if (reason != null) {
            showMessage(reason, false);
        }
    }

    private int info(int row, String caption, javafx.scene.Node value) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        captionLabel.setMinWidth(110);
        infoGrid.add(captionLabel, 0, row);
        infoGrid.add(value, 1, row);
        return row + 1;
    }

    /** The city and street, without the house number: "Summerville, near Boone Hill Road". */
    private String area() {
        if (request.getAddress() == null) {
            return "Unknown area";
        }
        String street = request.getAddress().getStreet();
        String city = request.getAddress().getCity();
        if (street == null || street.isBlank()) {
            return city;
        }
        String[] parts = street.trim().split(" ", 2);
        boolean numbered = parts.length == 2 && Character.isDigit(parts[0].charAt(0));
        return city + ", near " + (numbered ? parts[1] : street.trim());
    }

    /** The description without the "Party size" line the new request screen adds. */
    private String situation() {
        StringBuilder out = new StringBuilder();
        for (String line : String.valueOf(request.getDescription()).strip().split("\n")) {
            if (!line.startsWith("Party size:")) {
                out.append(out.length() == 0 ? "" : "\n").append(line);
            }
        }
        return out.length() == 0 ? "No description" : out.toString();
    }

    /** "2 people, 1 pet" without naming anyone. */
    private String party() {
        int people = 0;
        int pets = 0;
        User requester = request.getRequesteeUser();
        if (requester instanceof Victim) {
            for (Victim.Person person : HurricaneApplication.getInstance().getParty(request)) {
                if (person.isPet()) {
                    pets++;
                } else {
                    people++;
                }
            }
        }
        for (String line : String.valueOf(request.getDescription()).split("\n")) {
            if (line.startsWith("Party size:")) {
                try {
                    people = Integer.parseInt(line.substring("Party size:".length()).trim());
                } catch (NumberFormatException e) {
                    // keep the count from the victim's party
                }
            }
        }
        if (people == 0) {
            return "Not given";
        }
        return people + (people == 1 ? " person" : " people") + ", "
                + (pets == 0 ? "no pets" : pets + (pets == 1 ? " pet" : " pets"));
    }

    @FXML
    private void accept() throws IOException {
        if (!HurricaneApplication.getInstance().acceptRequest(request)) {
            String reason = HurricaneApplication.getInstance().whyCantAccept(request);
            showMessage(reason != null ? reason : "Couldn't accept the request. Try again.", false);
            setRequest(request);
            return;
        }
        App.setRoot("activeassignment");
    }

    @FXML
    private void goBack() throws IOException {
        App.setRoot("openrequests");
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label", "text-warning");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "text-warning");
        Ui.show(messageLabel, true);
    }
}
