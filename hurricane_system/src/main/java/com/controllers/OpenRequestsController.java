package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Request;
import com.model.RequestList;
import com.model.ResponseStatus;
import com.model.ResponseType;
import com.model.users.User;
import com.model.users.Volunteer;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the volunteer home screen: requests to pick up, with the ones near
 * them that match their expertise first, plus their availability and the
 * request they're on.
 */
public class OpenRequestsController {

    /** How close a request has to be, in miles, to be recommended. */
    static final double NEARBY_MILES = 5;

    /**
     * Miles from the volunteer to each request, filled in the background since
     * each one asks the map api. Shared with the request preview.
     */
    static final Map<UUID, Double> MILES = new ConcurrentHashMap<UUID, Double>();

    /** Whose home MILES was measured from; another volunteer logging in starts over. */
    private static String milesFor;

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label subtitleLabel;

    @FXML
    private ToggleGroup filterGroup;

    @FXML
    private VBox requestList;

    @FXML
    private ToggleButton availableToggle;

    @FXML
    private Label availableHint;

    @FXML
    private VBox assignmentCard;

    @FXML
    private HBox assignmentTagBox;

    @FXML
    private Label assignmentTitle;

    @FXML
    private Label assignmentMeta;

    @FXML
    private FlowPane expertiseTags;

    @FXML
    private Label expertiseHint;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.REQUESTS);
        filterGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
                return;
            }
            showRequests();
        });
        Volunteer me = me();
        if (me == null) {
            return;
        }
        if (!me.getUsername().equals(milesFor)) {
            MILES.clear();
            milesFor = me.getUsername();
        }
        showAvailability();
        showAssignment();
        showExpertise();
        showRequests();
        loadDistances();
    }

    private static Volunteer me() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        return user instanceof Volunteer ? (Volunteer) user : null;
    }

    // ------------------------------------------------------------- side panel

    private void showAvailability() {
        boolean available = me().getIsAvailible();
        availableToggle.setSelected(available);
        availableToggle.setText(available ? "Available" : "Off shift");
        availableHint.setText(available ? "Dispatchers can send you requests." : "You won't get new requests.");
    }

    @FXML
    private void toggleAvailable() {
        if (!HurricaneApplication.getInstance().setAvailable(availableToggle.isSelected())) {
            availableHint.setText("Couldn't save. Try again.");
        } else {
            showAvailability();
        }
        showRequests();
    }

    private void showAssignment() {
        Request mine = HurricaneApplication.getInstance().getMyAssignment();
        Ui.show(assignmentCard, mine != null);
        if (mine == null) {
            return;
        }
        assignmentTagBox.getChildren().setAll(Ui.statusTag(mine.getStatus()));
        assignmentTitle.setText(Ui.firstLine(mine.getDescription()));
        User requester = mine.getRequesteeUser();
        assignmentMeta.setText(Ui.shortId(mine) + "  ·  "
                + (requester == null ? "@" + mine.getRequestee() : requester.getFirstName() + " " + requester.getLastName())
                + "  ·  Urgency " + mine.getSeverity() + "/5");
    }

    private void showExpertise() {
        expertiseTags.getChildren().clear();
        ArrayList<ResponseType> fields = me().getFieldsOfExpertise();
        if (fields == null || fields.isEmpty()) {
            expertiseTags.getChildren().add(Ui.tag("None yet", "tag-neutral"));
            expertiseHint.setText("Pick what you can help with so we can recommend requests.");
            subtitleLabel.setText("Pick your fields of expertise in your profile to get recommendations.");
            return;
        }
        StringBuilder names = new StringBuilder();
        for (ResponseType field : fields) {
            expertiseTags.getChildren().add(Ui.tag(field.ASCII, "tag-info"));
            names.append(names.length() == 0 ? "" : ", ").append(field.ASCII);
        }
        expertiseHint.setText(fields.contains(ResponseType.MEDICAL)
                ? "Keep your medical credentials current so dispatchers can trust you with medical requests."
                : "Add credentials like CPR or First Aid in your profile to get Medical requests.");
        subtitleLabel.setText("Recommended first: within " + (int) NEARBY_MILES + " miles and matching your expertise in "
                + names + ".");
    }

    @FXML
    private void openAssignment() throws IOException {
        App.setRoot("activeassignment");
    }

    @FXML
    private void openProfile() throws IOException {
        App.setRoot("volunteerprofile");
    }

    // --------------------------------------------------------------- requests

    private void showRequests() {
        HurricaneApplication app = HurricaneApplication.getInstance();
        String filter = (String) filterGroup.getSelectedToggle().getUserData();
        ArrayList<Request> shown = new ArrayList<Request>();
        for (Request request : RequestList.getInstance().getRequestList().values()) {
            boolean matches = "ALL".equals(filter)
                    || (request.getResponderType() != null && request.getResponderType().name().equals(filter));
            if (matches && request.getStatus() != ResponseStatus.COMPLETE) {
                shown.add(request);
            }
        }
        // open ones first (recommended, then most urgent, then nearest), then ones someone has
        shown.sort(Comparator.comparing((Request r) -> app.getAssignedVolunteer(r) != null)
                .thenComparing(r -> !isRecommended(r))
                .thenComparing(Comparator.comparingInt(Request::getSeverity).reversed())
                .thenComparingDouble(r -> MILES.getOrDefault(r.getId(), Double.MAX_VALUE)));

        requestList.getChildren().clear();
        if (shown.isEmpty()) {
            Label none = new Label("No open requests" + ("ALL".equals(filter) ? "" : " of this type") + " right now.");
            none.getStyleClass().add("text-secondary");
            VBox empty = new VBox(none);
            empty.getStyleClass().add("card");
            requestList.getChildren().add(empty);
            return;
        }
        for (Request request : shown) {
            requestList.getChildren().add(requestCard(request));
        }
    }

    /**
     * A request is recommended when nobody has it, it needs help this
     * volunteer gives, and it's near them (within 5 miles, or in their city
     * when the map api can't say how far it is).
     */
    static boolean isRecommended(Request request) {
        Volunteer me = me();
        HurricaneApplication app = HurricaneApplication.getInstance();
        if (me == null || request.getStatus() == ResponseStatus.COMPLETE || app.getAssignedVolunteer(request) != null
                || me.getFieldsOfExpertise() == null || !me.getFieldsOfExpertise().contains(request.getResponderType())) {
            return false;
        }
        Double miles = MILES.get(request.getId());
        if (miles != null && miles >= 0) {
            return miles < NEARBY_MILES;
        }
        return Ui.samePlace(me.getAddress(), request.getAddress());
    }

    /** "4.0 mi" from the volunteer, or null if it isn't known yet. */
    static String distance(Request request) {
        Double miles = MILES.get(request.getId());
        return miles == null || miles < 0 ? null : String.format("%.1f mi", miles);
    }

    private HBox requestCard(Request request) {
        HurricaneApplication app = HurricaneApplication.getInstance();
        Volunteer taker = app.getAssignedVolunteer(request);
        boolean mine = taker == me();
        boolean recommended = isRecommended(request);

        Label title = new Label(Ui.firstLine(request.getDescription()));
        title.getStyleClass().add("h3");
        HBox titleRow = new HBox(10, title);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        if (mine) {
            titleRow.getChildren().add(Ui.tag("Yours", "tag-success"));
        } else if (taker != null) {
            titleRow.getChildren().add(Ui.tag("Taken", "tag-neutral"));
        } else if (recommended) {
            titleRow.getChildren().add(Ui.tag("Recommended", "tag-success"));
        }
        if (request.getStatus() == ResponseStatus.MORE_INFO_NEEDED) {
            titleRow.getChildren().add(Ui.tag("Needs info", "tag-warning"));
        }

        StringBuilder details = new StringBuilder(request.getResponderType() == null ? "Request" : request.getResponderType().ASCII);
        if (request.getAddress() != null) {
            details.append("  ·  ").append(request.getAddress().getCity());
        }
        String miles = distance(request);
        if (miles != null) {
            details.append("  ·  ").append(miles);
        }
        if (taker != null && !mine) {
            details.append("  ·  Taken by ").append(taker.getFirstName()).append(" ")
                    .append(taker.getLastName().isEmpty() ? "" : taker.getLastName().charAt(0) + ".");
        } else if (recommended) {
            details.append("  ·  Near you, needs ").append(request.getResponderType().ASCII);
        }
        Label caption = new Label(details.toString());
        caption.getStyleClass().add("caption");
        caption.setWrapText(true);

        VBox text = new VBox(4, titleRow, caption);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label score = new Label(request.getSeverity() + "/5");
        score.getStyleClass().add("caption");
        Label chevron = new Label("›");
        chevron.getStyleClass().add("row-chevron");
        HBox urgency = new HBox(8, Ui.urgencyBars(request.getSeverity()), score, chevron);
        urgency.setAlignment(Pos.CENTER_RIGHT);
        urgency.setMinWidth(HBox.USE_PREF_SIZE);

        HBox card = new HBox(16, text, urgency);
        card.getStyleClass().add("list-row");
        if (recommended) {
            card.getStyleClass().add("recommended");
        }
        if (taker != null && !mine) {
            card.setOpacity(0.55);
        }
        card.setAlignment(Pos.CENTER_LEFT);
        card.setOnMouseClicked(event -> open(request));
        return card;
    }

    private void open(Request request) {
        try {
            if (request == HurricaneApplication.getInstance().getMyAssignment()) {
                App.setRoot("activeassignment");
                return;
            }
            RequestPreviewController preview = App.setRootAndGetController("requestpreview");
            preview.setRequest(request);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Works out how far each request is, off the UI thread, then re-sorts the list. */
    private void loadDistances() {
        ArrayList<Request> requests = new ArrayList<Request>(RequestList.getInstance().getRequestList().values());
        Task<Void> task = new Task<Void>() {
            @Override
            protected Void call() {
                HurricaneApplication app = HurricaneApplication.getInstance();
                for (Request request : requests) {
                    if (!MILES.containsKey(request.getId()) && request.getAddress() != null) {
                        MILES.put(request.getId(), app.getDistanceTo(request));
                    }
                }
                return null;
            }
        };
        task.setOnSucceeded(event -> showRequests());
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }
}
