package com.controllers;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

import com.hurricane.App;
import com.model.Accomodation;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.ResponseStatus;
import com.model.Shelter;
import com.model.users.User;
import com.model.users.Victim;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/**
 * Controls My Assignment: the request a volunteer is on, now with the
 * requester's details, plus the best shelter for their party and directions.
 */
public class ActiveAssignmentController {

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private VBox emptyState;

    @FXML
    private VBox content;

    @FXML
    private Label titleLabel;

    @FXML
    private HBox tagBox;

    @FXML
    private Label metaLabel;

    @FXML
    private Button callButton;

    @FXML
    private Label messageLabel;

    @FXML
    private GridPane pickupGrid;

    @FXML
    private VBox partyList;

    @FXML
    private ToggleGroup statusGroup;

    @FXML
    private HBox shelterTagBox;

    @FXML
    private VBox shelterBox;

    @FXML
    private Label directionsTitle;

    @FXML
    private VBox directionsList;

    private Request request;
    private User requester;
    private Shelter shelter;

    /** True while the screen sets the status buttons itself, so it isn't saved as a change. */
    private boolean settingStatus;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.ASSIGNMENT);
        Ui.show(messageLabel, false);
        request = HurricaneApplication.getInstance().getMyAssignment();
        Ui.show(emptyState, request == null);
        Ui.show(content, request != null);
        if (request == null) {
            return;
        }
        requester = request.getRequesteeUser();

        titleLabel.setText(Ui.firstLine(request.getDescription()));
        showStatus();
        String type = request.getResponderType() == null ? "Request" : request.getResponderType().ASCII;
        metaLabel.setText(Ui.shortId(request) + "  ·  " + type + "  ·  Urgency " + request.getSeverity() + "/5");

        String phone = phone();
        String first = requester == null ? "requester" : requester.getFirstName();
        callButton.setText("Call " + first);
        callButton.setDisable(phone == null);

        showPickup(phone);
        showParty();

        statusGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
                return;
            }
            if (!settingStatus && now != null) {
                changeStatus(ResponseStatus.valueOf((String) now.getUserData()));
            }
        });
        findShelter();
    }

    private void showStatus() {
        tagBox.getChildren().setAll(Ui.statusTag(request.getStatus()));
        settingStatus = true;
        for (Toggle toggle : statusGroup.getToggles()) {
            toggle.setSelected(request.getStatus().name().equals(toggle.getUserData()));
        }
        settingStatus = false;
    }

    private String phone() {
        if (requester instanceof Victim) {
            String phone = ((Victim) requester).getPhoneNumber();
            return phone == null || phone.isBlank() ? null : phone;
        }
        return null;
    }

    private void showPickup(String phone) {
        int row = 0;
        String who = requester == null ? "@" + request.getRequestee() + " (no account)"
                : requester.getFirstName() + " " + requester.getLastName();
        row = info(row, "Requested by", who + (phone == null ? "" : "  ·  " + phone));
        row = info(row, "Address", request.getAddress() == null ? "Not given" : request.getAddress().toString());
        StringBuilder situation = new StringBuilder();
        for (String line : String.valueOf(request.getDescription()).strip().split("\n")) {
            if (!line.startsWith("Party size:")) {
                situation.append(situation.length() == 0 ? "" : "\n").append(line);
            }
        }
        row = info(row, "Situation", situation.toString());
        String note = request.getMedicalNote();
        info(row, "Medical note", note == null || note.isBlank() ? "None" : note.trim());
    }

    private int info(int row, String caption, String value) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        captionLabel.setMinWidth(110);
        Label valueLabel = new Label(value);
        valueLabel.setWrapText(true);
        pickupGrid.add(captionLabel, 0, row);
        pickupGrid.add(valueLabel, 1, row);
        return row + 1;
    }

    private void showParty() {
        partyList.getChildren().clear();
        ArrayList<Victim.Person> party = HurricaneApplication.getInstance().getParty(request);
        int size = 1;
        for (String line : String.valueOf(request.getDescription()).split("\n")) {
            if (line.startsWith("Party size:")) {
                try {
                    size = Integer.parseInt(line.substring("Party size:".length()).trim());
                } catch (NumberFormatException e) {
                    // keep 1
                }
            }
        }
        long named = party.stream().filter(person -> !person.isPet()).count();
        if (!party.isEmpty() && size > named) {
            Label note = new Label("The request says " + size + " people are coming; only those below are named.");
            note.getStyleClass().add("caption");
            note.setWrapText(true);
            partyList.getChildren().add(note);
        }
        if (party.isEmpty()) {
            Label none = new Label("Party of " + size + ". Names weren't given, so ask when you arrive.");
            none.getStyleClass().add("text-secondary");
            partyList.getChildren().add(none);
            return;
        }
        for (Victim.Person person : party) {
            Label name = new Label(person.getName() + (person.isPet() ? "  (pet)" : ""));
            name.setMinWidth(180);
            ArrayList<String> about = new ArrayList<String>();
            if (person.getAge() >= 0) {
                about.add(String.valueOf(person.getAge()));
            }
            if (person.getDescription() != null && !person.getDescription().isBlank()
                    && !person.getDescription().equals("No description")) {
                about.add(person.getDescription());
            }
            Label details = new Label(String.join("  ·  ", about));
            details.getStyleClass().add("caption");
            details.setWrapText(true);
            HBox row = new HBox(16, name, details);
            HBox.setHgrow(details, Priority.ALWAYS);
            row.getStyleClass().add("divided-row");
            row.setAlignment(Pos.CENTER_LEFT);
            partyList.getChildren().add(row);
        }
    }

    private void changeStatus(ResponseStatus status) {
        boolean ok = HurricaneApplication.getInstance().updateMyAssignmentStatus(status);
        showStatus();
        showMessage(ok ? "✓  Status changed to " + status.ASCII + ". The dispatcher can see it."
                : "Couldn't change the status. Try again.", ok);
    }

    // ---------------------------------------------------------------- shelter

    /** What the background search found. */
    private static final class ShelterPick {
        Shelter best;
        boolean closestDrive;
        ArrayList<Shelter> fits = new ArrayList<Shelter>();
        String[] directions;
    }

    /** Finds the best shelter and directions off the UI thread, since both ask the map api. */
    private void findShelter() {
        Label loading = new Label("Finding the best shelter for this party...");
        loading.getStyleClass().add("text-secondary");
        shelterBox.getChildren().setAll(loading);
        Label loadingDirections = new Label("Directions appear once a shelter is picked.");
        loadingDirections.getStyleClass().add("text-secondary");
        directionsList.getChildren().setAll(loadingDirections);

        Request forRequest = request;
        Task<ShelterPick> task = new Task<ShelterPick>() {
            @Override
            protected ShelterPick call() {
                HurricaneApplication app = HurricaneApplication.getInstance();
                ShelterPick pick = new ShelterPick();
                pick.fits = app.findShelters(forRequest);
                Shelter closest = app.findClosestShelter(forRequest);
                pick.closestDrive = closest != null;
                pick.best = closest != null ? closest : pick.fits.isEmpty() ? null : pick.fits.get(0);
                if (pick.best != null && forRequest.getAddress() != null) {
                    pick.directions = app.getDirections(forRequest.getAddress(), pick.best.getAddress());
                }
                return pick;
            }
        };
        task.setOnSucceeded(event -> showShelter(task.getValue()));
        task.setOnFailed(event -> {
            Label failed = new Label("Couldn't find a shelter right now. Check the Shelters tab.");
            failed.getStyleClass().add("text-secondary");
            shelterBox.getChildren().setAll(failed);
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    private void showShelter(ShelterPick pick) {
        HurricaneApplication app = HurricaneApplication.getInstance();
        shelter = pick.best;
        ArrayList<Accomodation> needs = app.getShelterNeeds(request);
        if (shelter == null) {
            shelterTagBox.getChildren().clear();
            Label none = new Label("No shelter has room for this whole party"
                    + (needs.isEmpty() ? "" : " with what they need") + ". Ask your dispatcher where to go.");
            none.getStyleClass().add("text-warning");
            none.setWrapText(true);
            shelterBox.getChildren().setAll(none);
            directionsList.getChildren().clear();
            return;
        }
        shelterTagBox.getChildren().setAll(pick.closestDrive ? Ui.tag("Closest drive", "tag-info") : Ui.tag("Best fit", "tag-info"));

        Label name = new Label(shelter.getName());
        name.getStyleClass().add("h3");
        StringBuilder details = new StringBuilder();
        if (shelter.getAddress() != null) {
            details.append(shelter.getAddress().getCity()).append("  ·  ");
        }
        details.append(shelter.availableSpace()).append(" spaces open");
        if (shelter.getAccomodations() != null) {
            for (Accomodation accomodation : shelter.getAccomodations()) {
                details.append("  ·  ").append(accomodation.accomodation);
            }
        }
        Label detailLabel = new Label(details.toString());
        detailLabel.getStyleClass().add("caption");
        detailLabel.setWrapText(true);
        VBox pickBox = new VBox(4, name, detailLabel);
        pickBox.getStyleClass().add("shelter-pick");

        StringBuilder needText = new StringBuilder();
        for (Accomodation need : needs) {
            needText.append(needText.length() == 0 ? "" : " and ").append(need.accomodation.toLowerCase());
        }
        Label needLabel = new Label(needs.isEmpty() ? "Has room for the whole party." : "Needs: " + needText + ", and room for the whole party.");
        needLabel.getStyleClass().add("caption");
        needLabel.setWrapText(true);
        shelterBox.getChildren().setAll(pickBox, needLabel);

        StringBuilder others = new StringBuilder();
        for (Shelter other : pick.fits) {
            if (other != shelter && others.length() < 80) {
                others.append(others.length() == 0 ? "" : "  ·  ").append(other.getName());
            }
        }
        if (others.length() > 0) {
            Label otherLabel = new Label("Other fits: " + others);
            otherLabel.getStyleClass().add("caption");
            otherLabel.setWrapText(true);
            shelterBox.getChildren().add(otherLabel);
        }

        directionsList.getChildren().clear();
        if (pick.directions == null || pick.directions.length == 0) {
            directionsTitle.setText("Directions");
            Label drive = new Label("Drive to " + (shelter.getAddress() == null ? shelter.getName() : shelter.getAddress().toString())
                    + ". Turn-by-turn directions need the map service.");
            drive.getStyleClass().add("text-secondary");
            drive.setWrapText(true);
            directionsList.getChildren().add(drive);
            return;
        }
        directionsTitle.setText("Directions to " + shelter.getName());
        for (int i = 0; i < pick.directions.length; i++) {
            Label number = new Label(String.valueOf(i + 1));
            number.getStyleClass().add("text-muted");
            number.setMinWidth(22);
            Label step = new Label(pick.directions[i]);
            step.setWrapText(true);
            HBox row = new HBox(8, number, step);
            row.getStyleClass().add("divided-row");
            directionsList.getChildren().add(row);
        }
    }

    // ---------------------------------------------------------------- actions

    @FXML
    private void call() {
        String phone = phone();
        if (phone == null) {
            return;
        }
        Label heading = new Label("Call " + requester.getFirstName() + " " + requester.getLastName());
        heading.getStyleClass().add("h2");
        Label number = new Label(phone);
        number.getStyleClass().add("stat-value");
        Label note = new Label("Use your phone to call this number. Let them know who you are and when you'll arrive.");
        note.getStyleClass().add("text-secondary");
        note.setWrapText(true);
        VBox box = new VBox(10, heading, number, note);
        box.setPadding(new Insets(24));
        box.setPrefWidth(420);
        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle("Call");
        Ui.style(dialog, titleLabel, box);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Ui.secondaryButtons(dialog);
        dialog.showAndWait();
    }

    @FXML
    private void exportTripSheet() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save trip sheet");
        chooser.setInitialFileName("TripSheet_" + Ui.shortId(request).replace("#", "") + ".txt");
        File file = chooser.showSaveDialog(titleLabel.getScene().getWindow());
        if (file == null) {
            return;
        }
        boolean ok = HurricaneApplication.getInstance().exportTripInfo(request, shelter, file.getAbsolutePath());
        showMessage(ok ? "✓  Trip sheet saved to " + file.getName() + "." : "Couldn't save the trip sheet. Try another folder.", ok);
    }

    @FXML
    private void release() throws IOException {
        boolean yes = Ui.confirm(titleLabel, "Release this request?",
                "It goes back to the open list so another volunteer can take it, and you become available again.",
                "Release Request", true);
        if (!yes) {
            return;
        }
        if (HurricaneApplication.getInstance().releaseRequest()) {
            App.setRoot("openrequests");
        } else {
            showMessage("Couldn't release the request. Try again.", false);
        }
    }

    @FXML
    private void goRequests() throws IOException {
        App.setRoot("openrequests");
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }
}
