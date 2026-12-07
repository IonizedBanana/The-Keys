package com.controllers;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import com.hurricane.App;
import com.hurricane.Const;
import com.model.HurricaneStatus;
import com.model.Request;
import com.model.ResponseStatus;
import com.model.location.Address;
import com.model.users.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Small building blocks shared by the admin and dispatcher screens: tags,
 * avatars, urgency bars, dialogs, and formatting for places and times.
 */
final class Ui {

    private Ui() {}

    /** Shows or hides a node, and frees its space when hidden. */
    static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /** A small uppercase status tag, e.g. tag("OPEN", "tag-success"). */
    static Label tag(String text, String variant) {
        Label tag = new Label(text.toUpperCase());
        tag.getStyleClass().addAll("tag", variant);
        tag.setMinWidth(Region.USE_PREF_SIZE);
        return tag;
    }

    /** A tag for a request's status, colored like the My Requests screen. */
    static Label statusTag(ResponseStatus status) {
        if (status == null) {
            return tag("Unknown", "tag-neutral");
        }
        switch (status) {
            case COMPLETE:
                return tag(status.ASCII, "tag-success");
            case IN_PROGRESS:
                return tag(status.ASCII, "tag-warning");
            case ASSIGNED:
                return tag(status.ASCII, "tag-success");
            case MORE_INFO_NEEDED:
                return tag(status.ASCII, "tag-warning");
            default:
                return tag(status.ASCII, "tag-info");
        }
    }

    /** A tag for a hurricane's status. */
    static Label stormTag(HurricaneStatus status) {
        if (status == HurricaneStatus.OVER) {
            return tag("Over", "tag-info");
        }
        return status == HurricaneStatus.IN_PROGRESS ? tag("In progress", "tag-danger") : tag("Incoming", "tag-warning");
    }

    /** "Hurricane Scarlett", or the name as given if it already says what it is ("Tropical Storm Owen"). */
    static String stormName(com.model.Hurricane storm) {
        String name = storm.getName();
        String lower = name.toLowerCase();
        return lower.startsWith("hurricane ") || lower.startsWith("tropical ") ? name : "Hurricane " + name;
    }

    /** A round avatar with someone's initials. */
    static Label avatar(User user) {
        Label avatar = new Label(NavController.initials(user));
        avatar.getStyleClass().add("avatar");
        avatar.setMinWidth(Region.USE_PREF_SIZE);
        return avatar;
    }

    /** Five bars showing how urgent a request is (1 to 5). */
    static HBox urgencyBars(int severity) {
        String level = severity >= 4 ? "urgency-high" : severity == 3 ? "urgency-medium" : "urgency-low";
        HBox bars = new HBox(2);
        bars.setAlignment(Pos.CENTER_LEFT);
        for (int i = 1; i <= 5; i++) {
            Region bar = new Region();
            bar.getStyleClass().addAll("urgency-bar", i <= severity ? level : "urgency-off");
            bars.getChildren().add(bar);
        }
        bars.setMinWidth(Region.USE_PREF_SIZE);
        return bars;
    }

    /** A short id for a request, like "#SK-1F3A". */
    static String shortId(Request request) {
        return request.getId() == null ? "#SK" : "#SK-" + request.getId().toString().substring(0, 4).toUpperCase();
    }

    /** The first line of a description, since the party size is added on its own line. */
    static String firstLine(String text) {
        if (text == null || text.isBlank()) {
            return "No description";
        }
        return text.strip().split("\n", 2)[0];
    }

    // Alerts only store a description, so the admin's title and level go on its
    // first line ("URGENT: Mandatory evacuation for Zone A") and the message after.
    static final String URGENT_PREFIX = "URGENT: ";
    static final String WARNING_PREFIX = "Warning: ";

    /** An alert's title: its first line, without the level. */
    static String alertTitle(String description) {
        String first = firstLine(description);
        if (first.startsWith(URGENT_PREFIX)) {
            return first.substring(URGENT_PREFIX.length());
        }
        return first.startsWith(WARNING_PREFIX) ? first.substring(WARNING_PREFIX.length()) : first;
    }

    /** An alert's message: everything after the first line. */
    static String alertBody(String description) {
        if (description == null) {
            return "";
        }
        String[] parts = description.strip().split("\n", 2);
        return parts.length < 2 ? "" : parts[1].strip();
    }

    /** "urgent", "warning" or "info", from how an alert's first line starts. */
    static String alertLevel(String description) {
        String first = firstLine(description);
        if (first.startsWith(URGENT_PREFIX)) {
            return "urgent";
        }
        return first.startsWith(WARNING_PREFIX) ? "warning" : "info";
    }

    /** "Charleston, SC" for an address. */
    static String place(Address address) {
        if (address == null) {
            return "Unknown";
        }
        return address.getCity() + ", " + address.getState();
    }

    /**
     * Reports whether two addresses are the same city and state. (Address's own
     * equals(Address) doesn't override equals(Object), so lists can't use it, and
     * it throws when only one side has a street.)
     */
    static boolean samePlace(Address a, Address b) {
        return a != null && b != null
                && String.valueOf(a.getCity()).trim().equalsIgnoreCase(String.valueOf(b.getCity()).trim())
                && String.valueOf(a.getState()).trim().equalsIgnoreCase(String.valueOf(b.getState()).trim());
    }

    /** Reports whether a list has a place with the same city and state. */
    static boolean containsPlace(java.util.List<Address> places, Address place) {
        for (Address other : places) {
            if (samePlace(other, place)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reads a place typed as "City, ST" (like "North Charleston, SC").
     *
     * @return the place, or null if it isn't a valid city and state
     */
    static Address parsePlace(String text) {
        if (text == null) {
            return null;
        }
        int comma = text.lastIndexOf(',');
        if (comma <= 0) {
            return null;
        }
        String city = text.substring(0, comma).trim();
        String state = text.substring(comma + 1).trim().toUpperCase();
        if (!Const.isValidCity(city) || !Const.isValidState(state)) {
            return null;
        }
        return new Address(capitalize(city), state);
    }

    private static String capitalize(String city) {
        StringBuilder out = new StringBuilder();
        boolean start = true;
        for (char c : city.toCharArray()) {
            out.append(start ? Character.toUpperCase(c) : c);
            start = c == ' ' || c == '-';
        }
        return out.toString();
    }

    /** "Today, 1:45 PM", "Yesterday, 9:05 AM" or "Oct 2, 2026". */
    static String when(Date date) {
        if (date == null) {
            return "";
        }
        Calendar then = Calendar.getInstance();
        then.setTime(date);
        Calendar now = Calendar.getInstance();
        String time = new SimpleDateFormat("h:mm a").format(date);
        if (sameDay(then, now)) {
            return "Today, " + time;
        }
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(then, now)) {
            return "Yesterday, " + time;
        }
        return new SimpleDateFormat("MMM d, yyyy").format(date);
    }

    static boolean isToday(Date date) {
        if (date == null) {
            return false;
        }
        Calendar then = Calendar.getInstance();
        then.setTime(date);
        return sameDay(then, Calendar.getInstance());
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    /** A label with a caption above a value, used in info cards. */
    static VBox field(String caption, String value) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        Label valueLabel = new Label(value);
        valueLabel.setWrapText(true);
        return new VBox(2, captionLabel, valueLabel);
    }

    /**
     * Gives a dialog the app's look. Dialogs open in their own window, so they
     * don't get the scene's stylesheet on their own.
     *
     * @param dialog  the dialog
     * @param owner   any node on the screen that opened it
     * @param content what goes inside
     */
    static void style(Dialog<?> dialog, Node owner, Node content) {
        dialog.initOwner(owner.getScene().getWindow());
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
        pane.setContent(content);
    }

    /** Styles the cancel-type buttons of a dialog as secondary. */
    static void secondaryButtons(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        for (ButtonType type : pane.getButtonTypes()) {
            if (type.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE) {
                pane.lookupButton(type).getStyleClass().add("secondary");
            }
        }
    }

    /**
     * Asks a yes/no question in the app's style.
     *
     * @param owner   any node on the screen asking
     * @param title   the question
     * @param body    more detail
     * @param confirm the text of the confirm button
     * @param danger  true to style the confirm button as destructive
     * @return true if they confirmed
     */
    static boolean confirm(Node owner, String title, String body, String confirm, boolean danger) {
        Label heading = new Label(title);
        heading.getStyleClass().add("h2");
        heading.setWrapText(true);
        Label text = new Label(body);
        text.getStyleClass().add("text-secondary");
        text.setWrapText(true);
        VBox content = new VBox(10, heading, text);
        content.setPadding(new Insets(24));
        content.setPrefWidth(440);

        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle(title);
        style(dialog, owner, content);
        ButtonType yes = new ButtonType(confirm, ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, yes);
        secondaryButtons(dialog);
        if (danger) {
            dialog.getDialogPane().lookupButton(yes).getStyleClass().add("danger-filled");
        }
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == yes;
    }
}
