package com.controllers;

import java.util.ArrayList;

import com.hurricane.Const;
import com.model.Alert;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.location.Address;
import com.model.users.User;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Controls the Send Alert screen: pick places, a level, a title and a
 * message, preview it, and send it to everyone who lives there.
 */
public class AdminSendAlertController {

    private static final String NO_STORM = "None";

    /** A saved draft, kept while the app is open. */
    private static ArrayList<Address> draftPlaces;
    private static String draftStorm;
    private static String draftLevel;
    private static String draftTitle;
    private static String draftMessage;

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label messageLabel;

    @FXML
    private FlowPane placeBox;

    @FXML
    private ComboBox<String> stormBox;

    @FXML
    private Button usePathButton;

    @FXML
    private ToggleGroup levelGroup;

    @FXML
    private TextField titleField;

    @FXML
    private TextArea messageArea;

    @FXML
    private Label errorLabel;

    @FXML
    private Label reachLabel;

    @FXML
    private Button sendButton;

    @FXML
    private VBox preview;

    @FXML
    private Label previewTitle;

    @FXML
    private Label previewBody;

    @FXML
    private Label previewFooter;

    @FXML
    private VBox recentList;

    private final ArrayList<Address> places = new ArrayList<Address>();
    private final TextField placeInput = new TextField();

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.ALERTS);
        Ui.show(messageLabel, false);

        placeInput.setPromptText("Add a city, like Charleston, SC");
        placeInput.setPrefWidth(240);
        placeInput.setOnAction(event -> addPlace());
        placeInput.setOnKeyPressed(event -> {
            // backspace in an empty box removes the last place, like most tag inputs
            if (event.getCode() == KeyCode.BACK_SPACE && placeInput.getText().isEmpty() && !places.isEmpty()) {
                places.remove(places.size() - 1);
                showPlaces();
            }
        });
        placeInput.textProperty().addListener((obs, old, text) -> {
            if (text.endsWith(";")) {
                placeInput.setText(text.substring(0, text.length() - 1));
                addPlace();
            }
        });

        stormBox.getItems().add(NO_STORM);
        for (Hurricane storm : HurricaneApplication.getInstance().getHurricanes()) {
            stormBox.getItems().add(storm.getName());
        }
        stormBox.valueProperty().addListener((obs, old, name) -> Ui.show(usePathButton, name != null && !NO_STORM.equals(name)));

        levelGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
                return;
            }
            showPreview();
        });
        titleField.textProperty().addListener((obs, old, text) -> showPreview());
        messageArea.textProperty().addListener((obs, old, text) -> showPreview());

        restoreDraft();
        showPlaces();
        showPreview();
        showRecent();
    }

    // ------------------------------------------------------------------ places

    private void addPlace() {
        String text = placeInput.getText().trim();
        errorLabel.setText("");
        placeInput.setStyle(Const.NORMAL_STYLE);
        if (text.isEmpty()) {
            return;
        }
        Address place = Ui.parsePlace(text);
        if (place == null) {
            placeInput.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Type the place as City, ST (for example, North Charleston, SC).");
            return;
        }
        if (!Ui.containsPlace(places, place)) {
            places.add(place);
        }
        placeInput.clear();
        showPlaces();
    }

    @FXML
    private void useStormPlaces() {
        Hurricane storm = HurricaneApplication.getInstance().getHurricane(stormBox.getValue());
        if (storm == null) {
            return;
        }
        for (Address place : HurricaneApplication.getInstance().stormPlaces(storm)) {
            if (!Ui.containsPlace(places, place)) {
                places.add(new Address(place.getCity(), place.getState()));
            }
        }
        showPlaces();
    }

    private void showPlaces() {
        placeBox.getChildren().clear();
        for (Address place : places) {
            Button remove = new Button("✕");
            remove.setOnAction(event -> {
                places.remove(place);
                showPlaces();
            });
            HBox chip = new HBox(4, new Label(Ui.place(place)), remove);
            chip.getStyleClass().add("place-chip");
            chip.setAlignment(Pos.CENTER_LEFT);
            placeBox.getChildren().add(chip);
        }
        placeBox.getChildren().add(placeInput);
        int users = HurricaneApplication.getInstance().countUsersIn(places);
        reachLabel.setText(places.isEmpty() ? "Add a place to see who this reaches"
                : "Reaches about " + users + (users == 1 ? " user" : " users"));
    }

    // ----------------------------------------------------------------- preview

    private String level() {
        Toggle selected = levelGroup.getSelectedToggle();
        return selected == null ? "info" : (String) selected.getUserData();
    }

    /** The alert as it's stored: the level and title on the first line, then the message. */
    private String alertText() {
        String prefix = "urgent".equals(level()) ? Ui.URGENT_PREFIX : "warning".equals(level()) ? Ui.WARNING_PREFIX : "";
        return prefix + titleField.getText().trim() + "\n" + messageArea.getText().trim();
    }

    private void showPreview() {
        String title = titleField.getText().isBlank() ? "Your alert title" : titleField.getText().trim();
        String body = messageArea.getText().isBlank() ? "Your message shows here." : messageArea.getText().trim();
        String level = level();
        previewTitle.setText(("urgent".equals(level) ? "⚠  " : "") + title);
        previewBody.setText(body);
        User me = HurricaneApplication.getInstance().getCurrentUser();
        previewFooter.setText("SafeKey Admin" + (me == null ? "" : " (" + me.getFirstName() + ")") + "  ·  Just now");
        preview.getStyleClass().removeAll("level-info", "level-warning", "level-urgent");
        preview.getStyleClass().add("level-" + level);
        sendButton.getStyleClass().remove("danger-filled");
        if ("urgent".equals(level)) {
            sendButton.getStyleClass().add("danger-filled");
        }
    }

    private void showRecent() {
        recentList.getChildren().clear();
        ArrayList<Alert> sent = HurricaneApplication.getInstance().getSentAlerts();
        if (sent.isEmpty()) {
            Label none = new Label("Nothing sent yet.");
            none.getStyleClass().add("text-secondary");
            recentList.getChildren().add(none);
            return;
        }
        for (Alert alert : sent.subList(0, Math.min(5, sent.size()))) {
            Label title = new Label(Ui.alertTitle(alert.getDescription()));
            title.setWrapText(true);
            StringBuilder where = new StringBuilder();
            if (alert.getAffectedAddresses() != null) {
                for (Address place : alert.getAffectedAddresses()) {
                    where.append(where.length() == 0 ? "" : ", ").append(place.getCity());
                }
            }
            Label details = new Label((where.length() == 0 ? "" : where + "  ·  ") + Ui.when(alert.getTimestamp()));
            details.getStyleClass().add("caption");
            details.setWrapText(true);
            VBox row = new VBox(2, title, details);
            row.getStyleClass().add("divided-row");
            recentList.getChildren().add(row);
        }
    }

    // ----------------------------------------------------------------- actions

    @FXML
    private void send() {
        errorLabel.setText("");
        titleField.setStyle(Const.NORMAL_STYLE);
        messageArea.setStyle(Const.NORMAL_STYLE);
        if (!placeInput.getText().isBlank()) {
            addPlace();
            if (!errorLabel.getText().isEmpty()) {
                return;
            }
        }
        if (places.isEmpty()) {
            errorLabel.setText("Add at least one place this alert is for.");
            return;
        }
        if (titleField.getText().isBlank()) {
            titleField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Give the alert a title.");
            return;
        }
        if (messageArea.getText().isBlank()) {
            messageArea.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Write a message telling people what to do.");
            return;
        }

        HurricaneApplication app = HurricaneApplication.getInstance();
        int users = app.countUsersIn(places);
        String body = users == 0
                ? "Nobody with an account lives in those places yet, so no one will get it. It will still show under Recently sent."
                : "About " + users + (users == 1 ? " user" : " users") + " will see it at the top of their home screen.";
        if (!Ui.confirm(titleField, "Send this alert?", body, "Send Alert", "urgent".equals(level()))) {
            return;
        }
        int reached = app.sendAlert(places, alertText());
        if (reached < 0) {
            showMessage("Couldn't send the alert. Try again.", false);
            return;
        }
        clearDraft();
        places.clear();
        titleField.clear();
        messageArea.clear();
        showPlaces();
        showRecent();
        showMessage("✓  Alert sent to " + reached + (reached == 1 ? " user." : " users."), true);
    }

    @FXML
    private void saveDraft() {
        draftPlaces = new ArrayList<Address>(places);
        draftStorm = stormBox.getValue();
        draftLevel = level();
        draftTitle = titleField.getText();
        draftMessage = messageArea.getText();
        showMessage("✓  Draft saved. It'll be here when you come back, until you close the app.", true);
    }

    private void restoreDraft() {
        if (draftPlaces == null) {
            stormBox.setValue(NO_STORM);
            select("info");
            return;
        }
        places.addAll(draftPlaces);
        stormBox.setValue(draftStorm == null ? NO_STORM : draftStorm);
        select(draftLevel);
        titleField.setText(draftTitle);
        messageArea.setText(draftMessage);
    }

    private static void clearDraft() {
        draftPlaces = null;
        draftStorm = null;
        draftLevel = null;
        draftTitle = null;
        draftMessage = null;
    }

    private void select(String level) {
        for (Toggle toggle : levelGroup.getToggles()) {
            if (toggle.getUserData().equals(level)) {
                toggle.setSelected(true);
            }
        }
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }
}
