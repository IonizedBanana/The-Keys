package com.controllers;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;

import com.hurricane.App;

import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneStatus;
import com.model.Shelter;
import com.model.users.User;
import com.model.users.Victim;

import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controls the home screen: greeting, storm alert, current storm and shelters.
 *
 * TODO show different home screens for volunteers, dispatchers and shelter workers
 */
public class HomeController {

    /** How many shelters to list on the home screen. */
    private static final int SHELTERS_SHOWN = 5;

    /** A shelter at least this full (used / total) is shown as filling up. */
    private static final double FILLING_UP = 0.8;

    /** Injected from the fx:include with fx:id="nav" in home.fxml. */
    @FXML
    private NavController navController;

    @FXML
    private Label greetingLabel;

    @FXML
    private Label locationLabel;

    @FXML
    private VBox alertBanner;

    @FXML
    private Label alertTitle;

    @FXML
    private Label alertBody;

    @FXML
    private Label stormStatusTag;

    @FXML
    private Label stormNameLabel;

    @FXML
    private HBox stormStats;

    @FXML
    private Label categoryLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label stormLocationLabel;

    @FXML
    private VBox shelterList;

    @FXML
    private VBox inboxBox;

    /** Alerts older than this many days drop off the home screen. */
    private static final int INBOX_DAYS = 7;

    /** At most this many alerts are shown at once. */
    private static final int INBOX_SHOWN = 3;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.HOME);

        HurricaneApplication app = HurricaneApplication.getInstance();
        User user = app.getCurrentUser();

        greetingLabel.setText(greeting() + (user == null ? "" : ", " + user.getFirstName()));
        if (user != null && user.getAddress() != null) {
            locationLabel.setText("Here's the latest for " + user.getAddress().getCity() + ", " + user.getAddress().getState() + ".");
        } else {
            locationLabel.setText("Here's the latest storm and shelter information.");
        }

        Hurricane storm = NavController.activeStorm();
        showInbox();
        showAlert(storm, app.isAffected());
        showStorm(storm);
        showShelters(app.getShelters());
    }

    /**
     * Shows the newest alerts from admins and messages from dispatchers (like a
     * question about a request) above the storm banner.
     */
    private void showInbox() {
        inboxBox.getChildren().clear();
        long cutoff = System.currentTimeMillis() - INBOX_DAYS * 24L * 60 * 60 * 1000;
        int shown = 0;
        for (com.model.Alert alert : HurricaneApplication.getInstance().getMyAlerts()) {
            if (shown == INBOX_SHOWN || alert.getTimestamp() == null || alert.getTimestamp().getTime() < cutoff) {
                break;
            }
            String level = Ui.alertLevel(alert.getDescription());
            Label title = new Label(("urgent".equals(level) ? "⚠  " : "") + Ui.alertTitle(alert.getDescription()));
            title.getStyleClass().add("alert-title");
            title.setWrapText(true);
            VBox banner = new VBox(4, title);
            String body = Ui.alertBody(alert.getDescription());
            if (!body.isEmpty()) {
                Label bodyLabel = new Label(body);
                bodyLabel.setWrapText(true);
                banner.getChildren().add(bodyLabel);
            }
            User sender = alert.getIssuedBy() == null ? null : com.model.UserList.getInstance().getUser(alert.getIssuedBy());
            String from = sender instanceof com.model.users.Dispatcher ? "SafeKey Dispatch" : "SafeKey Admin";
            Label footer = new Label(from + "  ·  " + Ui.when(alert.getTimestamp()));
            footer.getStyleClass().add("caption");
            banner.getChildren().add(footer);
            banner.getStyleClass().addAll("alert-banner",
                    "urgent".equals(level) ? "alert-danger" : "warning".equals(level) ? "alert-warning" : "alert-info");
            inboxBox.getChildren().add(banner);
            shown++;
        }
        Ui.show(inboxBox, shown > 0);
    }

    private void showAlert(Hurricane storm, boolean affected) {
        if (storm != null && affected) {
            alertBanner.getStyleClass().add("alert-warning");
            alertTitle.setText("Hurricane " + storm.getName() + " may reach your area");
            alertBody.setText("Category " + storm.getCategory() + " storm near " + storm.getCurrentAddress()
                    + ". Follow local evacuation orders and request help if you need it.");
        } else {
            alertBanner.getStyleClass().add("alert-info");
            alertTitle.setText("No storms near you");
            alertBody.setText("We'll warn you here if a storm is expected within 25 miles of your home.");
        }
    }

    private void showStorm(Hurricane storm) {
        if (storm == null) {
            stormNameLabel.setText("No active storms");
            stormStatusTag.setVisible(false);
            stormStats.setVisible(false);
            stormStats.setManaged(false);
            return;
        }
        stormNameLabel.setText("Hurricane " + storm.getName());
        categoryLabel.setText(String.valueOf(storm.getCategory()));
        statusLabel.setText(storm.getStatus() == HurricaneStatus.INCOMING ? "Incoming" : "Landfall");
        stormLocationLabel.setText(storm.getCurrentAddress() == null ? "Unknown" : storm.getCurrentAddress().getCity());
        stormStatusTag.setText(storm.getStatus() == HurricaneStatus.INCOMING ? "INCOMING" : "IN PROGRESS");
        stormStatusTag.getStyleClass().add("tag-warning");
    }

    private void showShelters(ArrayList<Shelter> shelters) {
        shelterList.getChildren().clear();
        shelters.sort(Comparator.comparingInt(Shelter::availableSpace).reversed());
        if (shelters.isEmpty()) {
            Label none = new Label("No shelters are open yet.");
            none.getStyleClass().add("text-secondary");
            shelterList.getChildren().add(none);
            return;
        }
        // only victims are heading to a shelter, so only they get the notify button
        User user = HurricaneApplication.getInstance().getCurrentUser();
        Victim victim = user instanceof Victim ? (Victim) user : null;
        for (Shelter shelter : shelters.subList(0, Math.min(SHELTERS_SHOWN, shelters.size()))) {
            shelterList.getChildren().add(shelterRow(shelter, victim));
        }
    }

    private HBox shelterRow(Shelter shelter, Victim victim) {
        Label name = new Label(shelter.getName());
        name.getStyleClass().add("h3");
        String city = shelter.getAddress() == null ? "" : shelter.getAddress().getCity() + "  ·  ";
        Label details = new Label(city + Math.max(0, shelter.availableSpace()) + " spaces open");
        details.getStyleClass().add("caption");
        VBox text = new VBox(2, name, details);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, text, spacer, capacityTag(shelter));
        if (victim != null) {
            row.getChildren().add(notifyButton(shelter, victim));
        }
        row.getStyleClass().add("divided-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * A button that tells the shelter the victim's party is on the way. Once
     * they've been told, it reopens the dialog to change or cancel the arrival.
     */
    private Button notifyButton(Shelter shelter, Victim victim) {
        Victim.Party party = victim.new Party(victim);
        Button button = new Button();
        button.getStyleClass().addAll("small", "secondary");
        button.setMinWidth(Region.USE_PREF_SIZE);

        if (shelter.getExpectedArrivals().containsKey(party.getName())) {
            button.setText("✓ Notified");
            button.setTooltip(new Tooltip("Change or cancel your arrival"));
            button.setOnAction(event -> openArrival(shelter, victim));
        } else if (shelter.availableSpace() <= 0) {
            button.setText("No room");
            button.setDisable(true);
        } else {
            button.setText("Notify Arrival");
            button.setOnAction(event -> openArrival(shelter, victim));
        }
        return button;
    }

    /**
     * Shows the arrival dialog and applies what the victim picks. For a shelter
     * they haven't notified yet it confirms the notification; for one they have,
     * it lets them change the party size or cancel the arrival.
     */
    private void openArrival(Shelter shelter, Victim victim) {
        // keep the same name so the shelter still knows it's this victim's party
        String key = victim.new Party(victim).getName();
        Victim.Party current = shelter.getExpectedArrivals().get(key);

        ButtonType send = new ButtonType(current == null ? "Notify Shelter" : "Update", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelArrival = new ButtonType("Cancel Arrival", ButtonBar.ButtonData.LEFT);
        ArrivalDialog dialog = new ArrivalDialog(shelter, victim, current, send, cancelArrival);
        Optional<ButtonType> choice = dialog.showAndWait();
        if (choice.isEmpty() || (choice.get() != send && choice.get() != cancelArrival)) {
            return;
        }
        Victim.Party chosen = choice.get() == send ? dialog.party() : null;
        saveArrival(shelter, key, current, chosen);
    }

    /**
     * The arrival dialog: − / + steppers for people and pets, plus the buttons
     * passed in. Started from the party the shelter already has, or the
     * victim's saved party if the shelter hasn't been told yet.
     */
    private class ArrivalDialog extends Dialog<ButtonType> {
        private final Victim victim;
        private final Victim.Party start;
        private final SimpleIntegerProperty people;
        private final SimpleIntegerProperty pets;

        ArrivalDialog(Shelter shelter, Victim victim, Victim.Party current, ButtonType send, ButtonType cancelArrival) {
            this.victim = victim;
            this.start = current != null ? current : victim.new Party(victim);
            boolean editing = current != null;

            // room left, counting the space this party is already holding
            int space = Math.max(1, shelter.availableSpace() + (editing ? current.getSize() : 0));
            people = new SimpleIntegerProperty(Math.min(Math.max(1, start.getSize()), space));
            pets = new SimpleIntegerProperty(Math.max(0, start.getPets()));

            Label title = new Label(editing
                    ? "Your arrival at " + shelter.getName()
                    : "Let " + shelter.getName() + " know you're coming");
            title.getStyleClass().add("h2");
            title.setWrapText(true);
            Label spaces = new Label(editing
                    ? "They're holding room for your party. Change the numbers, or cancel if you're not going."
                    : shelter.availableSpace() + " spaces open. They'll hold room for your party.");
            spaces.getStyleClass().add("text-secondary");
            spaces.setWrapText(true);

            Label limit = new Label();
            limit.getStyleClass().add("caption");
            limit.textProperty().bind(Bindings.when(people.greaterThanOrEqualTo(space))
                    .then("That's all the space this shelter has left.")
                    .otherwise(""));

            VBox content = new VBox(20,
                    new VBox(6, title, spaces),
                    stepper("People", "including you", people, 1, space),
                    stepper("Pets", "dogs, cats, etc...", pets, 0, Integer.MAX_VALUE),
                    limit);
            content.setPadding(new Insets(24));
            content.setPrefWidth(440);

            setTitle(editing ? "Your Arrival" : "Notify Arrival");
            initOwner(shelterList.getScene().getWindow());
            DialogPane pane = getDialogPane();
            // dialogs open in their own window, so they don't get the scene's stylesheet
            pane.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
            pane.setContent(content);
            if (editing) {
                ButtonType close = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
                pane.getButtonTypes().addAll(cancelArrival, close, send);
                pane.lookupButton(cancelArrival).getStyleClass().add("danger");
                pane.lookupButton(close).getStyleClass().add("secondary");
            } else {
                pane.getButtonTypes().addAll(ButtonType.CANCEL, send);
                pane.lookupButton(ButtonType.CANCEL).getStyleClass().add("secondary");
            }
        }

        /** The party with the counts picked in the dialog. */
        Victim.Party party() {
            return victim.new Party(start.getName(), people.get(), pets.get(), start.getList());
        }
    }

    /**
     * A − count + row for picking a number between min and max.
     */
    private static HBox stepper(String name, String hint, SimpleIntegerProperty value, int min, int max) {
        Label label = new Label(name);
        label.getStyleClass().add("field-label");
        label.setMinWidth(60);

        Button minus = new Button("−");
        minus.getStyleClass().add("icon");
        minus.disableProperty().bind(value.lessThanOrEqualTo(min));
        minus.setOnAction(event -> value.set(value.get() - 1));

        Label count = new Label();
        count.getStyleClass().add("h3");
        count.setMinWidth(24);
        count.setAlignment(Pos.CENTER);
        count.textProperty().bind(value.asString());

        Button plus = new Button("+");
        plus.getStyleClass().add("icon");
        plus.disableProperty().bind(value.greaterThanOrEqualTo(max));
        plus.setOnAction(event -> value.set(value.get() + 1));

        Label caption = new Label(hint);
        caption.getStyleClass().add("caption");

        HBox row = new HBox(12, label, minus, count, plus, caption);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Notifies the shelter, updates the party it's expecting, or cancels the
     * arrival, then saves. If saving fails the shelter is put back how it was.
     *
     * @param key     the name the shelter files this victim's party under
     * @param current the party the shelter was already expecting, or null
     * @param chosen  the party to send, or null to cancel the arrival
     */
    private void saveArrival(Shelter shelter, String key, Victim.Party current, Victim.Party chosen) {
        HurricaneApplication app = HurricaneApplication.getInstance();
        // not unregisterArrival: that also takes them out of the shelter's used capacity
        if (chosen == null) {
            shelter.getExpectedArrivals().remove(key);
        } else {
            shelter.notify(chosen);
        }

        boolean saved = app.saveData();
        if (!saved) {
            if (current == null) {
                shelter.getExpectedArrivals().remove(key);
            } else {
                shelter.notify(current);
            }
        }

        String message;
        if (!saved) {
            message = "We couldn't update " + shelter.getName() + ". Try again.";
        } else if (chosen == null) {
            message = "We let " + shelter.getName() + " know you're no longer coming.";
        } else if (current != null) {
            message = "We let " + shelter.getName() + " know your party is now " + describe(chosen) + ".";
        } else {
            message = "We let " + shelter.getName() + " know your party of " + describe(chosen) + " is on the way.";
        }
        showShelterMessage(message, saved);
    }

    /** "3 people and 1 pet", "1 person", etc. */
    private static String describe(Victim.Party party) {
        String text = party.getSize() + (party.getSize() == 1 ? " person" : " people");
        if (party.getPets() > 0) {
            text += " and " + party.getPets() + (party.getPets() == 1 ? " pet" : " pets");
        }
        return text;
    }

    /** Redraws the shelters (so spaces and buttons are current) with a message on top. */
    private void showShelterMessage(String text, boolean ok) {
        showShelters(HurricaneApplication.getInstance().getShelters());
        Label message = new Label(text);
        message.getStyleClass().add(ok ? "text-primary" : "error-label");
        message.setWrapText(true);
        shelterList.getChildren().add(0, message);
    }

    private Label capacityTag(Shelter shelter) {
        Label tag = new Label();
        tag.getStyleClass().add("tag");
        // the shelter name truncates before the tag does
        tag.setMinWidth(Region.USE_PREF_SIZE);
        if (shelter.availableSpace() <= 0) {
            tag.setText("FULL");
            tag.getStyleClass().add("tag-danger");
        } else if (shelter.getTotalCapacity() > 0
                && (double) shelter.getUsedCapacity() / shelter.getTotalCapacity() >= FILLING_UP) {
            tag.setText("FILLING UP");
            tag.getStyleClass().add("tag-warning");
        } else {
            tag.setText("OPEN");
            tag.getStyleClass().add("tag-success");
        }
        return tag;
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        return hour < 18 ? "Good afternoon" : "Good evening";
    }
}
