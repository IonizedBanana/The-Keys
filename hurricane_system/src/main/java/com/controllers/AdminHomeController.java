package com.controllers;

import java.io.IOException;
import java.time.LocalTime;

import com.hurricane.App;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.RequestList;
import com.model.ResponseStatus;
import com.model.Shelter;
import com.model.users.User;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the placeholder home screens for volunteers, dispatchers, shelter
 * workers and admins (victims use {@link HomeController}).
 *
 * <p>Each role has its own fxml (volunteer-home, dispatcher-home,
 * shelterworker-home, admin-home) listing the features still to come. This
 * controller fills in the greeting and a few live numbers for the role.</p>
 *
 * TODO replace with the real role screens from the prototype
 */
public class AdminHomeController {

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label greetingLabel;

    @FXML
    private HBox statsRow;

    @FXML 
    private Button hurricaneButton;

        @FXML 
    private Button alertButton;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.HOME);

        HurricaneApplication app = HurricaneApplication.getInstance();
        User user = app.getCurrentUser();
        greetingLabel.setText(greeting() + (user == null ? "" : ", " + user.getFirstName()));
        if (user == null || user.getType() == null) {
            return;
        }

        Hurricane storm = NavController.activeStorm();
        String stormText = storm == null ? "None" : storm.getName() + " · Cat " + storm.getCategory();

        addStat("Active storm", stormText);
        addStat("Shelters", String.valueOf(app.getShelters().size()));
        addStat("Open requests", String.valueOf(countRequests(null)));
            

    }

    /**
     * Counts requests with a status, or every request that isn't complete when status is null.
     */
    private static int countRequests(ResponseStatus status) {
        int count = 0;
        for (Request request : RequestList.getInstance().getRequestList().values()) {
            boolean match = status == null
                    ? request.getStatus() != ResponseStatus.COMPLETE
                    : request.getStatus() == status;
            if (match) {
                count++;
            }
        }
        return count;
    }

    private void addStat(String caption, String value) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("h3");
        VBox stat = new VBox(4, captionLabel, valueLabel);
        stat.getStyleClass().add("stat");
        HBox.setHgrow(stat, Priority.ALWAYS);
        statsRow.getChildren().add(stat);
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        return hour < 18 ? "Good afternoon" : "Good evening";
    }

    @FXML
    private void SwitchToHurricanes() throws IOException {
        App.setRoot("admin-hurricanes");
    }

        @FXML
    private void switchToSendAlert() throws IOException {
        App.setRoot("admin-send-alert");
    }
}
