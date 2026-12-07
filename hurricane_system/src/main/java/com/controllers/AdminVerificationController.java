package com.controllers;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import com.model.Credential;
import com.model.HurricaneApplication;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controls the Verifications screen, where an admin checks what volunteers
 * submit: their credentials (CPR, nursing license...) and their identity.
 */
public class AdminVerificationController {

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private ToggleGroup tabGroup;

    @FXML
    private ToggleButton credentialsTab;

    @FXML
    private ToggleButton identityTab;

    @FXML
    private Label messageLabel;

    @FXML
    private VBox pendingList;

    @FXML
    private VBox doneCard;

    @FXML
    private Label doneTitle;

    @FXML
    private VBox doneList;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.VERIFICATIONS);
        Ui.show(messageLabel, false);
        tabGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                old.setSelected(true);
                return;
            }
            Ui.show(messageLabel, false);
            refresh();
        });
        refresh();
    }

    private void refresh() {
        ArrayList<Volunteer> volunteers = HurricaneApplication.getInstance().getVolunteers();
        int pendingCredentials = 0;
        int pendingIdentities = 0;
        for (Volunteer volunteer : volunteers) {
            for (Credential credential : credentials(volunteer)) {
                if (!credential.isVerified()) {
                    pendingCredentials++;
                }
            }
            if (!volunteer.getIdentityVerified()) {
                pendingIdentities++;
            }
        }
        credentialsTab.setText("Volunteer credentials  " + pendingCredentials);
        identityTab.setText("Identity checks  " + pendingIdentities);

        pendingList.getChildren().clear();
        doneList.getChildren().clear();
        if (credentialsTab.isSelected()) {
            showCredentials(volunteers);
        } else {
            showIdentities(volunteers);
        }
    }

    private void showCredentials(ArrayList<Volunteer> volunteers) {
        doneTitle.setText("Verified credentials");
        for (Volunteer volunteer : volunteers) {
            for (Credential credential : credentials(volunteer)) {
                if (credential.isVerified()) {
                    doneList.getChildren().add(doneRow(credential.getType(),
                            name(volunteer) + "  ·  " + credential.getIssuer() + "  ·  " + expires(credential)));
                } else {
                    pendingList.getChildren().add(credentialRow(volunteer, credential));
                }
            }
        }
        finish("No credentials are waiting for review.", "None verified yet.");
    }

    private void showIdentities(ArrayList<Volunteer> volunteers) {
        doneTitle.setText("Identity checked");
        for (Volunteer volunteer : volunteers) {
            if (volunteer.getIdentityVerified()) {
                doneList.getChildren().add(doneRow(name(volunteer), "@" + volunteer.getUsername()));
            } else {
                pendingList.getChildren().add(identityRow(volunteer));
            }
        }
        finish("Every volunteer's identity has been checked.", "None checked yet.");
    }

    private void finish(String nothingPending, String nothingDone) {
        if (pendingList.getChildren().isEmpty()) {
            Label none = new Label("✓  " + nothingPending);
            none.getStyleClass().add("text-secondary");
            VBox empty = new VBox(none);
            empty.getStyleClass().add("card");
            pendingList.getChildren().add(empty);
        }
        if (doneList.getChildren().isEmpty()) {
            Label none = new Label(nothingDone);
            none.getStyleClass().add("text-secondary");
            doneList.getChildren().add(none);
        }
    }

    private HBox credentialRow(Volunteer volunteer, Credential credential) {
        HBox titleRow = new HBox(10, title(credential.getType()), Ui.tag("Pending", "tag-warning"));
        Date expiration = credential.getExpirationDate();
        if (expiration != null && expiration.before(new Date())) {
            titleRow.getChildren().add(Ui.tag("Expired", "tag-danger"));
        }
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label details = new Label(name(volunteer) + "  ·  " + credential.getIssuer() + "  ·  " + expires(credential));
        Label who = caption("@" + volunteer.getUsername() + "  ·  " + DispatcherHomeController.expertise(volunteer));

        Button reject = new Button("Reject");
        reject.getStyleClass().add("danger");
        reject.setOnAction(event -> reject(volunteer, credential));
        Button verify = new Button("Verify");
        verify.setOnAction(event -> {
            boolean ok = HurricaneApplication.getInstance().verifyCredential(credential);
            done(ok ? "✓  " + credential.getType() + " verified for " + name(volunteer) + "." : "Couldn't save. Try again.", ok);
        });
        return pendingRow(volunteer, new VBox(4, titleRow, details, who), reject, verify);
    }

    private HBox identityRow(Volunteer volunteer) {
        HBox titleRow = new HBox(10, title(name(volunteer)), Ui.tag("Pending", "tag-warning"));
        titleRow.setAlignment(Pos.CENTER_LEFT);
        int submitted = credentials(volunteer).size();
        Label details = new Label("@" + volunteer.getUsername() + "  ·  " + volunteer.getEmailAddress()
                + (volunteer.getAddress() == null ? "" : "  ·  " + Ui.place(volunteer.getAddress())));
        Label note = caption(submitted + (submitted == 1 ? " credential" : " credentials") + " submitted  ·  "
                + DispatcherHomeController.expertise(volunteer));

        Button verify = new Button("Confirm Identity");
        verify.setOnAction(event -> {
            boolean ok = HurricaneApplication.getInstance().verifyIdentity(volunteer);
            done(ok ? "✓  " + name(volunteer) + "'s identity is confirmed." : "Couldn't save. Try again.", ok);
        });
        return pendingRow(volunteer, new VBox(4, titleRow, details, note), verify);
    }

    private static HBox pendingRow(Volunteer volunteer, VBox text, Button... buttons) {
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(16, Ui.avatar(volunteer), text);
        for (Button button : buttons) {
            button.setMinWidth(Region.USE_PREF_SIZE);
            button.setPrefWidth(Math.max(130, button.getPrefWidth()));
            row.getChildren().add(button);
        }
        row.getStyleClass().add("card");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void reject(Volunteer volunteer, Credential credential) {
        boolean yes = Ui.confirm(pendingList, "Reject this credential?",
                credential.getType() + " from " + name(volunteer) + " is removed, so they can submit a corrected one.",
                "Reject", true);
        if (!yes) {
            return;
        }
        boolean ok = HurricaneApplication.getInstance().rejectCredential(volunteer, credential);
        done(ok ? "Rejected " + credential.getType() + " for " + name(volunteer) + "." : "Couldn't save. Try again.", ok);
    }

    private void done(String text, boolean ok) {
        refresh();
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }

    private static HBox doneRow(String title, String details) {
        Label check = new Label("✓");
        check.getStyleClass().add("feature-check");
        VBox text = new VBox(2, new Label(title), caption(details));
        HBox row = new HBox(12, check, text);
        row.getStyleClass().add("divided-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static ArrayList<Credential> credentials(Volunteer volunteer) {
        return volunteer.getCredentials() == null ? new ArrayList<Credential>() : volunteer.getCredentials();
    }

    private static String name(Volunteer volunteer) {
        return volunteer.getFirstName() + " " + volunteer.getLastName();
    }

    private static String expires(Credential credential) {
        return credential.getExpirationDate() == null ? "No expiration"
                : "Expires " + new SimpleDateFormat("MMM yyyy").format(credential.getExpirationDate());
    }

    private static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("h3");
        return label;
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("caption");
        return label;
    }
}
