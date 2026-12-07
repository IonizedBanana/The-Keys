package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.ResponseStatus;
import com.model.users.User;
import com.model.users.Victim;
import com.model.users.Volunteer;

import javafx.beans.property.SimpleObjectProperty;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Controls a dispatcher's view of one request: its details, its status, the
 * volunteer on it, and the actions from the prototype (assign a volunteer,
 * ask for more information, mark complete).
 *
 * Opened from the dispatch board with {@link #setRequest(Request)}.
 */
public class DispatcherRequestController {

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label idLabel;

    @FXML
    private Label titleLabel;

    @FXML
    private HBox tagBox;

    @FXML
    private Label subtitleLabel;

    @FXML
    private Button completeButton;

    @FXML
    private Button moreInfoButton;

    @FXML
    private Button assignButton;

    @FXML
    private Label messageLabel;

    @FXML
    private GridPane infoGrid;

    @FXML
    private ComboBox<ResponseStatus> statusBox;

    @FXML
    private Button updateButton;

    @FXML
    private VBox assignedCard;

    @FXML
    private VBox assignedBox;

    @FXML
    private VBox suggestedCard;

    @FXML
    private VBox suggestedList;

    private Request request;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.DISPATCH);
        statusBox.getItems().setAll(ResponseStatus.values());
        statusBox.setConverter(new StringConverter<ResponseStatus>() {
            @Override
            public String toString(ResponseStatus status) {
                return status == null ? "" : status.ASCII;
            }

            @Override
            public ResponseStatus fromString(String text) {
                return null;
            }
        });
        Ui.show(messageLabel, false);
    }

    /**
     * Shows a request. Called by the dispatch board right after loading this screen.
     *
     * @param request the request to show
     */
    public void setRequest(Request request) {
        this.request = request;
        refresh();
    }

    private void refresh() {
        HurricaneApplication app = HurricaneApplication.getInstance();
        User requester = request.getRequesteeUser();
        Volunteer volunteer = app.getAssignedVolunteer(request);
        boolean complete = request.getStatus() == ResponseStatus.COMPLETE;

        idLabel.setText(Ui.shortId(request));
        titleLabel.setText(Ui.firstLine(request.getDescription()));
        tagBox.getChildren().setAll(Ui.statusTag(request.getStatus()),
                Ui.tag("Urgency " + request.getSeverity() + "/5", request.getSeverity() >= 4 ? "tag-danger" : "tag-neutral"));
        String type = request.getResponderType() == null ? "Request" : request.getResponderType().ASCII;
        subtitleLabel.setText(type + "  ·  Requested by " + (requester == null
                ? "@" + request.getRequestee() + " (no account)"
                : requester.getFirstName() + " " + requester.getLastName() + " (@" + requester.getUsername() + ")"));

        showInfo(requester);
        statusBox.setValue(request.getStatus());

        completeButton.setDisable(complete);
        updateButton.setDisable(false);
        moreInfoButton.setDisable(complete || requester == null);
        moreInfoButton.setTooltip(requester == null ? new Tooltip("Whoever made this request has no account to message") : null);
        assignButton.setDisable(complete || volunteer != null);
        assignButton.setText(volunteer != null ? "Volunteer Assigned" : "Assign Volunteer");

        Ui.show(assignedCard, volunteer != null);
        if (volunteer != null) {
            assignedBox.getChildren().setAll(DispatcherHomeController.volunteerRow(volunteer));
        }
        Ui.show(suggestedCard, volunteer == null && !complete);
        showSuggestions();
    }

    private void showInfo(User requester) {
        infoGrid.getChildren().clear();
        int row = 0;
        row = infoRow(row, "Address", request.getAddress() == null ? "Not given" : request.getAddress().toString());
        String phone = requester instanceof Victim ? ((Victim) requester).getPhoneNumber() : null;
        row = infoRow(row, "Phone", phone == null || phone.isBlank() ? "Not given" : phone);
        row = infoRow(row, "Situation", situation());
        String note = request.getMedicalNote();
        row = infoRow(row, "Medical note", note == null || note.isBlank() ? "None" : note.trim());
        infoRow(row, "Party", party(requester));
    }

    private int infoRow(int row, String caption, String value) {
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass().add("caption");
        captionLabel.setMinWidth(110);
        Label valueLabel = new Label(value);
        valueLabel.setWrapText(true);
        infoGrid.add(captionLabel, 0, row);
        infoGrid.add(valueLabel, 1, row);
        return row + 1;
    }

    /** The description without the "Party size" line the new request screen adds. */
    private String situation() {
        String text = request.getDescription() == null ? "" : request.getDescription().strip();
        StringBuilder out = new StringBuilder();
        for (String line : text.split("\n")) {
            if (!line.startsWith("Party size:")) {
                out.append(out.length() == 0 ? "" : "\n").append(line);
            }
        }
        return out.length() == 0 ? "No description" : out.toString();
    }

    /** "3 people, 1 pet", from the victim's party or the party size on the request. */
    private String party(User requester) {
        int people = 0;
        int pets = 0;
        if (requester instanceof Victim) {
            for (Victim.Person person : HurricaneApplication.getInstance().getParty(request)) {
                if (person.isPet()) {
                    pets++;
                } else {
                    people++;
                }
            }
        }
        // the party size typed on the request wins, since it was given for this request
        String text = request.getDescription() == null ? "" : request.getDescription();
        for (String line : text.split("\n")) {
            if (line.startsWith("Party size:")) {
                try {
                    people = Integer.parseInt(line.substring("Party size:".length()).trim());
                } catch (NumberFormatException e) {
                    // keep the count from the victim's party
                }
            }
        }
        if (people == 0) {
            return "Unknown";
        }
        return people + (people == 1 ? " person" : " people") + ", "
                + (pets == 0 ? "no pets" : pets + (pets == 1 ? " pet" : " pets"));
    }

    // ------------------------------------------------------------- volunteers

    /** Volunteers, best for this request first: free before busy, right expertise first. */
    private ArrayList<Volunteer> rankedVolunteers() {
        ArrayList<Volunteer> volunteers = HurricaneApplication.getInstance().getVolunteers();
        volunteers.sort(Comparator.comparingInt(DispatcherHomeController::availabilityOrder)
                .thenComparing(v -> !matches(v)));
        return volunteers;
    }

    private boolean matches(Volunteer volunteer) {
        return volunteer.getFieldsOfExpertise() != null
                && volunteer.getFieldsOfExpertise().contains(request.getResponderType());
    }

    private boolean isBestMatch(Volunteer volunteer, ArrayList<Volunteer> ranked) {
        return !ranked.isEmpty() && ranked.get(0) == volunteer
                && DispatcherHomeController.availabilityOrder(volunteer) == 0 && matches(volunteer);
    }

    private void showSuggestions() {
        suggestedList.getChildren().clear();
        ArrayList<Volunteer> ranked = rankedVolunteers();
        if (ranked.isEmpty()) {
            Label none = new Label("No volunteers have signed up yet.");
            none.getStyleClass().add("text-secondary");
            suggestedList.getChildren().add(none);
            return;
        }
        for (Volunteer volunteer : ranked.subList(0, Math.min(4, ranked.size()))) {
            HBox row = volunteerSummary(volunteer, isBestMatch(volunteer, ranked));
            row.getStyleClass().add("divided-row");
            suggestedList.getChildren().add(row);
        }
    }

    /** Avatar, name, "Medical · CPR verified · Available", and a best-match tag. */
    private HBox volunteerSummary(Volunteer volunteer, boolean bestMatch) {
        Label name = new Label(volunteer.getFirstName() + " " + volunteer.getLastName());
        Label details = new Label(details(volunteer));
        details.getStyleClass().add("caption");
        details.setWrapText(true);
        VBox text = new VBox(2, name, details);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(10, Ui.avatar(volunteer), text);
        if (bestMatch) {
            row.getChildren().add(Ui.tag("Best match", "tag-success"));
        }
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static String details(Volunteer volunteer) {
        String text = DispatcherHomeController.expertise(volunteer);
        int verified = 0;
        if (volunteer.getCredentials() != null) {
            for (var credential : volunteer.getCredentials()) {
                if (credential.isVerified()) {
                    verified++;
                }
            }
        }
        if (verified > 0) {
            text += "  ·  " + verified + " verified credential" + (verified == 1 ? "" : "s");
        }
        switch (DispatcherHomeController.availabilityOrder(volunteer)) {
            case 0:
                return text + "  ·  Available";
            case 1:
                return text + "  ·  On request " + Ui.shortId(volunteer.getAssignedRequest());
            default:
                return text + "  ·  Off shift";
        }
    }

    // ---------------------------------------------------------------- actions

    @FXML
    private void assignVolunteer() {
        ArrayList<Volunteer> ranked = rankedVolunteers();
        SimpleObjectProperty<Volunteer> chosen = new SimpleObjectProperty<Volunteer>();
        ToggleGroup group = new ToggleGroup();

        VBox options = new VBox(8);
        ArrayList<HBox> rows = new ArrayList<HBox>();
        for (Volunteer volunteer : ranked) {
            RadioButton radio = new RadioButton();
            radio.setToggleGroup(group);
            radio.setUserData(volunteer);
            HBox row = volunteerSummary(volunteer, isBestMatch(volunteer, ranked));
            row.getChildren().add(0, radio);
            row.getStyleClass().add("choice-row");
            row.setUserData(volunteer);
            // only free volunteers can be assigned
            row.setDisable(DispatcherHomeController.availabilityOrder(volunteer) != 0);
            row.setOnMouseClicked(event -> radio.setSelected(true));
            rows.add(row);
        }
        options.getChildren().setAll(rows);
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            chosen.set(now == null ? null : (Volunteer) now.getUserData());
            for (HBox row : rows) {
                row.getStyleClass().remove("selected");
                if (row.getUserData() == chosen.get()) {
                    row.getStyleClass().add("selected");
                }
            }
        });

        TextField search = new TextField();
        search.setPromptText("Search volunteers by name or expertise");
        search.textProperty().addListener((obs, old, text) -> {
            String query = text.trim().toLowerCase();
            for (HBox row : rows) {
                Volunteer volunteer = (Volunteer) row.getUserData();
                String haystack = (volunteer.getFirstName() + " " + volunteer.getLastName() + " "
                        + DispatcherHomeController.expertise(volunteer)).toLowerCase();
                Ui.show(row, haystack.contains(query));
            }
        });

        ScrollPane scroll = new ScrollPane(options);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.min(340, Math.max(80, rows.size() * 74)));

        User requester = request.getRequesteeUser();
        String who = requester == null ? "the requester" : requester.getFirstName();
        Label privacy = new Label("The volunteer will get " + who + "'s name, address and phone number once assigned.");
        privacy.getStyleClass().add("caption");
        privacy.setWrapText(true);

        Label none = new Label("No volunteers have signed up yet.");
        none.getStyleClass().add("text-secondary");

        VBox content = new VBox(14,
                heading("Assign a volunteer", Ui.shortId(request) + "  ·  "
                        + (request.getResponderType() == null ? "Request" : request.getResponderType().ASCII)
                        + "  ·  Urgency " + request.getSeverity() + "/5"
                        + (request.getAddress() == null ? "" : "  ·  " + request.getAddress().getCity())),
                search, ranked.isEmpty() ? none : scroll, privacy);
        content.setPadding(new Insets(24));
        content.setPrefWidth(520);

        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle("Assign a volunteer");
        Ui.style(dialog, titleLabel, content);
        ButtonType assign = new ButtonType("Assign", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, assign);
        Ui.secondaryButtons(dialog);
        Button assignButtonInDialog = (Button) dialog.getDialogPane().lookupButton(assign);
        assignButtonInDialog.disableProperty().bind(chosen.isNull());
        chosen.addListener((obs, old, volunteer) -> assignButtonInDialog.setText(volunteer == null
                ? "Assign" : "Assign " + volunteer.getFirstName() + " " + volunteer.getLastName()));

        // pre-select the best match, like the prototype
        for (HBox row : rows) {
            if (!row.isDisabled()) {
                ((RadioButton) row.getChildren().get(0)).setSelected(true);
                break;
            }
        }

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != assign || chosen.get() == null) {
            return;
        }
        Volunteer volunteer = chosen.get();
        boolean ok = HurricaneApplication.getInstance().dispatchVolunteer(request, volunteer);
        refresh();
        showMessage(ok ? "✓  " + volunteer.getFirstName() + " " + volunteer.getLastName()
                + " is assigned. They and the requester have been notified."
                : "Couldn't assign " + volunteer.getFirstName() + ". They may have just taken another request. Try again.", ok);
    }

    @FXML
    private void requestMoreInfo() {
        User requester = request.getRequesteeUser();
        if (requester == null) {
            return;
        }
        String first = requester.getFirstName();

        TextArea message = new TextArea();
        message.setWrapText(true);
        message.setPrefRowCount(4);
        message.setPromptText("What do you need to know?");

        FlowPane quick = new FlowPane(8, 8);
        for (String[] question : quickQuestions()) {
            Button button = new Button(question[0]);
            button.getStyleClass().addAll("secondary", "small");
            button.setOnAction(event -> {
                String text = message.getText().trim();
                message.setText(text.isEmpty() ? question[1] : text + " " + question[1]);
                message.positionCaret(message.getText().length());
            });
            quick.getChildren().add(button);
        }

        Label quickLabel = new Label("Quick questions");
        quickLabel.getStyleClass().add("field-label");
        Label messageLabelText = new Label("Message to " + first);
        messageLabelText.getStyleClass().add("field-label");

        VBox content = new VBox(12,
                heading("Ask for more information",
                        "The request moves to \"More info needed\" until " + first + " replies. They'll see your question on their home screen."),
                quickLabel, quick, messageLabelText, message);
        content.setPadding(new Insets(24));
        content.setPrefWidth(520);

        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle("Ask for more information");
        Ui.style(dialog, titleLabel, content);
        ButtonType send = new ButtonType("Send Question", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, send);
        Ui.secondaryButtons(dialog);
        dialog.getDialogPane().lookupButton(send).disableProperty().bind(message.textProperty().isEmpty());

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != send) {
            return;
        }
        boolean ok = HurricaneApplication.getInstance().requestMoreInfo(request, message.getText());
        refresh();
        showMessage(ok ? "✓  Question sent to " + first + ". The request is marked More Info Needed."
                : "Couldn't send the question. Try again.", ok);
    }

    /** Button text and the question it adds, with one tailored to the kind of help. */
    private String[][] quickQuestions() {
        String[] first;
        if (request.getResponderType() == null) {
            first = new String[] { "Describe the situation", "Can you tell us more about what's happening?" };
        } else {
            switch (request.getResponderType()) {
                case MEDICAL:
                    first = new String[] { "Describe the injury", "Can you describe the injury and how serious it is?" };
                    break;
                case TRAVEL:
                    first = new String[] { "Where to?", "Where do you need to go?" };
                    break;
                case RESOURCE:
                    first = new String[] { "What supplies?", "What supplies do you need, and how much?" };
                    break;
                default:
                    first = new String[] { "Describe the situation", "Can you tell us more about what's happening?" };
            }
        }
        return new String[][] {
            first,
            { "Confirm address", "Can you confirm the address where you need help?" },
            { "How many people?", "How many people are with you?" },
            { "Any pets?", "Are there any pets with you?" },
        };
    }

    @FXML
    private void markComplete() {
        Volunteer volunteer = HurricaneApplication.getInstance().getAssignedVolunteer(request);
        boolean yes = Ui.confirm(titleLabel, "Mark this request complete?",
                "It moves off the open list" + (volunteer == null ? "."
                        : " and " + volunteer.getFirstName() + " becomes available for the next request."),
                "Mark Complete", false);
        if (!yes) {
            return;
        }
        boolean ok = HurricaneApplication.getInstance().updateRequestStatus(request, ResponseStatus.COMPLETE);
        refresh();
        showMessage(ok ? "✓  Request marked complete." : "Couldn't mark the request complete. Try again.", ok);
    }

    @FXML
    private void updateStatus() {
        ResponseStatus status = statusBox.getValue();
        if (status == null || status == request.getStatus()) {
            showMessage("The request is already " + request.getStatus().ASCII + ".", true);
            return;
        }
        if (status == ResponseStatus.COMPLETE) {
            markComplete();
            return;
        }
        boolean ok = HurricaneApplication.getInstance().updateRequestStatus(request, status);
        refresh();
        showMessage(ok ? "✓  Status changed to " + status.ASCII + "." : "Couldn't change the status. Try again.", ok);
    }

    @FXML
    private void goBack() throws IOException {
        App.setRoot("dispatcher-home");
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }

    private static Node heading(String title, String subtitle) {
        Label titleText = new Label(title);
        titleText.getStyleClass().add("h2");
        Label subtitleText = new Label(subtitle);
        subtitleText.getStyleClass().add("text-secondary");
        subtitleText.setWrapText(true);
        subtitleText.setMinHeight(Region.USE_PREF_SIZE);
        return new VBox(4, titleText, subtitleText);
    }
}
