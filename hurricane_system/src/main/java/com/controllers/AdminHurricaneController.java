package com.controllers;

import java.io.IOException;
import java.util.ArrayList;

import com.hurricane.App;
import com.hurricane.Const;
import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneStatus;
import com.model.location.Address;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the add/edit hurricane screen. Changes stay in the form until Save,
 * then go to the storm all at once (and are undone if saving fails).
 *
 * Opened from the hurricanes list with {@link #setHurricane(Hurricane)}.
 */
public class AdminHurricaneController {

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
    private Button endButton;

    @FXML
    private Button saveButton;

    @FXML
    private Label messageLabel;

    @FXML
    private TextField nameField;

    @FXML
    private TextField locationField;

    @FXML
    private ToggleGroup categoryGroup;

    @FXML
    private ToggleGroup statusGroup;

    @FXML
    private VBox pathList;

    @FXML
    private TextField pathField;

    @FXML
    private FlowPane areaChips;

    @FXML
    private TextField areaField;

    @FXML
    private Label errorLabel;

    @FXML
    private Label reachLabel;

    /** The storm being edited, or null while adding a new one. */
    private Hurricane hurricane;

    /** The form's copy of the path and affected areas. */
    private final ArrayList<Address> path = new ArrayList<Address>();
    private final ArrayList<Address> areas = new ArrayList<Address>();

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.HURRICANES);
        keepOneSelected(categoryGroup);
        keepOneSelected(statusGroup);
        locationField.textProperty().addListener((obs, old, text) -> showReach());
        // typing again clears a field's red error outline
        for (TextField field : new TextField[] { nameField, locationField, pathField, areaField }) {
            field.textProperty().addListener((obs, old, text) -> field.setStyle(Const.NORMAL_STYLE));
        }
        Ui.show(messageLabel, false);
    }

    /** Toggle groups let the selected button be clicked off; a storm always needs one. */
    private static void keepOneSelected(ToggleGroup group) {
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
            }
        });
    }

    /**
     * Shows a storm to edit, or an empty form to add one.
     *
     * @param hurricane the storm, or null to add a new one
     */
    public void setHurricane(Hurricane hurricane) {
        this.hurricane = hurricane;
        path.clear();
        areas.clear();
        if (hurricane == null) {
            nameField.clear();
            locationField.clear();
            select(categoryGroup, "1");
            select(statusGroup, HurricaneStatus.INCOMING.name());
        } else {
            nameField.setText(hurricane.getName());
            locationField.setText(hurricane.getCurrentAddress() == null ? "" : Ui.place(hurricane.getCurrentAddress()));
            select(categoryGroup, String.valueOf(hurricane.getCategory()));
            select(statusGroup, hurricane.getStatus().name());
            path.addAll(hurricane.getPredictedPath());
            areas.addAll(hurricane.getImpactArea());
        }
        showHeader();
        showPath();
        showAreas();
        showReach();
        errorLabel.setText("");
    }

    private void showHeader() {
        boolean adding = hurricane == null;
        String name = adding ? "New hurricane" : Ui.stormName(hurricane);
        crumbLabel.setText(name);
        titleLabel.setText(adding ? "Add Hurricane" : "Edit " + name);
        tagBox.getChildren().setAll(adding ? new Label() : Ui.stormTag(hurricane.getStatus()));
        saveButton.setText(adding ? "Add Hurricane" : "Save Changes");
        Ui.show(endButton, !adding && hurricane.getStatus() != HurricaneStatus.OVER);
    }

    private static void select(ToggleGroup group, String value) {
        for (Toggle toggle : group.getToggles()) {
            if (value.equals(toggle.getUserData())) {
                toggle.setSelected(true);
            }
        }
    }

    // ------------------------------------------------------- path and areas

    private void showPath() {
        pathList.getChildren().clear();
        if (path.isEmpty()) {
            Label none = new Label("No path points yet.");
            none.getStyleClass().add("text-muted");
            pathList.getChildren().add(none);
        }
        for (int i = 0; i < path.size(); i++) {
            int index = i;
            Label number = new Label(String.valueOf(i + 1));
            number.getStyleClass().add("text-muted");
            number.setMinWidth(18);
            Label place = new Label(Ui.place(path.get(i)));
            HBox.setHgrow(place, Priority.ALWAYS);
            place.setMaxWidth(Double.MAX_VALUE);

            Button up = smallButton("↑", "Move earlier");
            up.setDisable(i == 0);
            up.setOnAction(event -> move(index, -1));
            Button down = smallButton("↓", "Move later");
            down.setDisable(i == path.size() - 1);
            down.setOnAction(event -> move(index, 1));
            Button remove = smallButton("✕", "Remove");
            remove.setOnAction(event -> {
                path.remove(index);
                showPath();
                showReach();
            });

            HBox row = new HBox(10, number, place, up, down, remove);
            row.getStyleClass().add("path-row");
            row.setAlignment(Pos.CENTER_LEFT);
            pathList.getChildren().add(row);
        }
    }

    private static Button smallButton(String text, String tip) {
        Button button = new Button(text);
        button.getStyleClass().add("link");
        button.setTooltip(new javafx.scene.control.Tooltip(tip));
        return button;
    }

    private void move(int index, int by) {
        Address place = path.remove(index);
        path.add(index + by, place);
        showPath();
    }

    @FXML
    private void addPathPoint() {
        Address place = readPlace(pathField);
        if (place == null) {
            return;
        }
        if (Ui.containsPlace(path, place)) {
            errorLabel.setText(Ui.place(place) + " is already on the path.");
            return;
        }
        path.add(place);
        pathField.clear();
        showPath();
        showReach();
    }

    private void showAreas() {
        areaChips.getChildren().clear();
        if (areas.isEmpty()) {
            Label none = new Label("None yet");
            none.getStyleClass().add("text-muted");
            areaChips.getChildren().add(none);
        }
        for (Address area : areas) {
            Button remove = new Button("✕");
            remove.setOnAction(event -> {
                areas.remove(area);
                showAreas();
                showReach();
            });
            HBox chip = new HBox(4, new Label(Ui.place(area)), remove);
            chip.getStyleClass().add("place-chip");
            chip.setAlignment(Pos.CENTER_LEFT);
            areaChips.getChildren().add(chip);
        }
    }

    @FXML
    private void addArea() {
        Address place = readPlace(areaField);
        if (place == null) {
            return;
        }
        if (!Ui.containsPlace(areas, place)) {
            areas.add(place);
        }
        areaField.clear();
        showAreas();
        showReach();
    }

    /** Reads "City, ST" from a field, showing an error if it isn't one. */
    private Address readPlace(TextField field) {
        errorLabel.setText("");
        field.setStyle(Const.NORMAL_STYLE);
        if (field.getText().isBlank()) {
            return null;
        }
        Address place = Ui.parsePlace(field.getText());
        if (place == null) {
            field.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Type the place as City, ST (for example, Summerville, SC).");
        }
        return place;
    }

    private void showReach() {
        ArrayList<Address> places = new ArrayList<Address>(path);
        places.addAll(areas);
        Address location = Ui.parsePlace(locationField.getText());
        if (location != null) {
            places.add(location);
        }
        int users = HurricaneApplication.getInstance().countUsersIn(places);
        String name = nameField.getText().isBlank() ? "this storm" : nameField.getText().trim();
        reachLabel.setText("About " + users + (users == 1 ? " user lives" : " users live")
                + " where " + name + " is, has been, or is headed. They'll see it on their home screen. "
                + "Send an alert separately if they need to act.");
    }

    // ----------------------------------------------------------------- saving

    @FXML
    private void save() {
        errorLabel.setText("");
        nameField.setStyle(Const.NORMAL_STYLE);
        locationField.setStyle(Const.NORMAL_STYLE);

        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            nameField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Give the storm a name.");
            return;
        }
        // "Hurricane Scarlett" is shown everywhere, so store just "Scarlett"
        if (name.toLowerCase().startsWith("hurricane ")) {
            name = name.substring("hurricane ".length()).trim();
        }
        Address location = Ui.parsePlace(locationField.getText());
        if (location == null) {
            locationField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Type the current location as City, ST (for example, Charleston, SC).");
            return;
        }
        byte category = Byte.parseByte((String) categoryGroup.getSelectedToggle().getUserData());
        HurricaneStatus status = HurricaneStatus.valueOf((String) statusGroup.getSelectedToggle().getUserData());
        HurricaneApplication app = HurricaneApplication.getInstance();

        if (hurricane == null) {
            Hurricane storm = new Hurricane(name, category, location);
            storm.updatePredictedPath(new ArrayList<Address>(path));
            for (Address area : areas) {
                storm.addImpactArea(area);
            }
            if (status == HurricaneStatus.OVER) {
                storm.endHurricane();
            } else {
                storm.setStatus(status);
            }
            if (!app.saveHurricane(storm, null)) {
                errorLabel.setText(app.getHurricane(name) != null
                        ? "There's already a storm named " + name + "."
                        : "Couldn't save the storm. Try again.");
                return;
            }
            setHurricane(storm);
            showMessage("✓  " + Ui.stormName(storm) + " added. It now shows on home screens in its path.", true);
            return;
        }

        // remember everything so a failed save can be undone
        String oldName = hurricane.getName();
        byte oldCategory = hurricane.getCategory();
        HurricaneStatus oldStatus = hurricane.getStatus();
        Address oldLocation = hurricane.getCurrentAddress();
        ArrayList<Address> oldPath = new ArrayList<Address>(hurricane.getPredictedPath());
        ArrayList<Address> oldAreas = new ArrayList<Address>(hurricane.getImpactArea());

        hurricane.setName(name);
        hurricane.setCategory(category);
        hurricane.updatePredictedPath(new ArrayList<Address>(path));
        hurricane.getImpactArea().clear();
        hurricane.getImpactArea().addAll(areas);
        if (!Ui.samePlace(location, oldLocation)) {
            // moving the storm marks the new spot as affected and takes it off the path
            // (done here: Hurricane.updateAddress compares by identity, so it wouldn't find typed places)
            hurricane.updateAddress(location);
            hurricane.getPredictedPath().removeIf(point -> Ui.samePlace(point, location));
            removeDuplicatePlaces(hurricane.getImpactArea());
        }
        if (status == HurricaneStatus.OVER) {
            hurricane.endHurricane();
        } else {
            hurricane.setStatus(status);
        }

        if (!app.saveHurricane(hurricane, oldName)) {
            boolean nameTaken = !name.equals(oldName) && app.getHurricane(name) != null;
            hurricane.setName(oldName);
            hurricane.setCategory(oldCategory);
            hurricane.setStatus(oldStatus);
            hurricane.updateAddress(oldLocation);
            hurricane.updatePredictedPath(oldPath);
            hurricane.getImpactArea().clear();
            hurricane.getImpactArea().addAll(oldAreas);
            errorLabel.setText(nameTaken ? "There's already a storm named " + name + "." : "Couldn't save your changes. Try again.");
            return;
        }
        setHurricane(hurricane);
        showMessage("✓  Changes to " + Ui.stormName(hurricane) + " saved.", true);
    }

    /** Keeps the first of any places with the same city and state. */
    private static void removeDuplicatePlaces(ArrayList<Address> places) {
        ArrayList<Address> unique = new ArrayList<Address>();
        for (Address place : places) {
            if (!Ui.containsPlace(unique, place)) {
                unique.add(place);
            }
        }
        places.clear();
        places.addAll(unique);
    }

    @FXML
    private void endHurricane() {
        if (hurricane == null) {
            return;
        }
        boolean yes = Ui.confirm(titleLabel, "End " + Ui.stormName(hurricane) + "?",
                "It's marked Over and its predicted path is cleared, so it stops showing as a threat "
                        + "on home screens. Areas it already hit stay on record.",
                "End Hurricane", true);
        if (!yes) {
            return;
        }
        HurricaneStatus oldStatus = hurricane.getStatus();
        ArrayList<Address> oldPath = new ArrayList<Address>(hurricane.getPredictedPath());
        hurricane.endHurricane();
        if (!HurricaneApplication.getInstance().saveHurricane(hurricane, hurricane.getName())) {
            hurricane.setStatus(oldStatus);
            hurricane.updatePredictedPath(oldPath);
            showMessage("Couldn't end the storm. Try again.", false);
            return;
        }
        setHurricane(hurricane);
        showMessage("✓  " + Ui.stormName(hurricane) + " has ended.", true);
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }

    @FXML
    private void goBack() throws IOException {
        App.setRoot("admin-home");
    }

    @FXML
    private void goAlerts() throws IOException {
        App.setRoot("admin-send-alert");
    }
}
