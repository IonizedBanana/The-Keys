package com.controllers;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;

import com.hurricane.App;
import com.hurricane.Const;
import com.model.Credential;
import com.model.HurricaneApplication;
import com.model.ResponseType;
import com.model.users.User;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Controls the Volunteer Profile: availability, fields of expertise, and
 * credentials for an admin to verify. Every change is saved right away.
 */
public class VolunteerProfileController {

    private static final String[] CREDENTIAL_TYPES = {
        "Medical license", "CPR / First Aid", "Driver's license", "EMT certification", "Commercial driver's license", "Other"
    };

    /** Injected from the fx:include with fx:id="nav". */
    @FXML
    private NavController navController;

    @FXML
    private Label avatarLabel;

    @FXML
    private Label nameLabel;

    @FXML
    private Label metaLabel;

    @FXML
    private HBox identityBanner;

    @FXML
    private Label identityIcon;

    @FXML
    private Label identityText;

    @FXML
    private ToggleButton availableToggle;

    @FXML
    private ToggleButton travelChip;

    @FXML
    private ToggleButton resourceChip;

    @FXML
    private ToggleButton assistanceChip;

    @FXML
    private ToggleButton medicalChip;

    @FXML
    private Label messageLabel;

    @FXML
    private VBox credentialList;

    @FXML
    private ComboBox<String> typeBox;

    @FXML
    private TextField issuerField;

    @FXML
    private TextField expirationField;

    @FXML
    private Label errorLabel;

    @FXML
    private void initialize() {
        navController.setActive(NavController.Page.ACCOUNT);
        Ui.show(messageLabel, false);
        typeBox.getItems().setAll(CREDENTIAL_TYPES);
        typeBox.getSelectionModel().selectFirst();
        issuerField.textProperty().addListener((obs, old, text) -> issuerField.setStyle(Const.NORMAL_STYLE));
        expirationField.textProperty().addListener((obs, old, text) -> expirationField.setStyle(Const.NORMAL_STYLE));

        Volunteer me = me();
        if (me == null) {
            return;
        }
        avatarLabel.setText(NavController.initials(me));
        nameLabel.setText(me.getFirstName() + " " + me.getLastName());
        metaLabel.setText("@" + me.getUsername()
                + (me.getAddress() == null ? "" : "  ·  " + me.getAddress().getCity() + ", " + me.getAddress().getState()));

        boolean checked = me.getIdentityVerified();
        identityBanner.getStyleClass().add(checked ? "alert-info" : "alert-warning");
        identityIcon.setText(checked ? "✓" : "…");
        identityIcon.getStyleClass().add(checked ? "feature-check" : "text-warning");
        identityText.setText(checked ? "Identity verified and background checked"
                : "Identity check pending. An admin will confirm who you are soon.");

        showAvailability();
        ArrayList<ResponseType> fields = me.getFieldsOfExpertise();
        for (ToggleButton chip : chips()) {
            chip.setSelected(fields != null && fields.contains(ResponseType.valueOf((String) chip.getUserData())));
        }
        showCredentials();
    }

    private static Volunteer me() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        return user instanceof Volunteer ? (Volunteer) user : null;
    }

    private ToggleButton[] chips() {
        return new ToggleButton[] { travelChip, resourceChip, assistanceChip, medicalChip };
    }

    private void showAvailability() {
        boolean available = me().getIsAvailible();
        availableToggle.setSelected(available);
        availableToggle.setText(available ? "Available" : "Off shift");
    }

    @FXML
    private void toggleAvailable() {
        boolean ok = HurricaneApplication.getInstance().setAvailable(availableToggle.isSelected());
        showAvailability();
        showMessage(ok ? (availableToggle.isSelected() ? "✓  You're available. Dispatchers can send you requests."
                : "✓  You're off shift. You won't get new requests.") : "Couldn't save. Try again.", ok);
    }

    @FXML
    private void changeExpertise() {
        ArrayList<ResponseType> fields = new ArrayList<ResponseType>();
        for (ToggleButton chip : chips()) {
            if (chip.isSelected()) {
                fields.add(ResponseType.valueOf((String) chip.getUserData()));
            }
        }
        boolean ok = HurricaneApplication.getInstance().setExpertise(fields);
        if (!ok) {
            // put the chips back how they were saved
            for (ToggleButton chip : chips()) {
                chip.setSelected(me().getFieldsOfExpertise().contains(ResponseType.valueOf((String) chip.getUserData())));
            }
        }
        showMessage(ok ? "✓  Fields of expertise saved." : "Couldn't save. Try again.", ok);
    }

    // ------------------------------------------------------------- credentials

    private void showCredentials() {
        credentialList.getChildren().clear();
        ArrayList<Credential> credentials = me().getCredentials();
        if (credentials == null || credentials.isEmpty()) {
            Label none = new Label("No credentials yet. Add one below and an admin will verify it.");
            none.getStyleClass().add("text-secondary");
            none.setWrapText(true);
            credentialList.getChildren().add(none);
            return;
        }
        for (Credential credential : credentials) {
            Label type = new Label(credential.getType());
            String expires = credential.getExpirationDate() == null ? "No expiration"
                    : "Expires " + new SimpleDateFormat("MMM yyyy").format(credential.getExpirationDate());
            Label details = new Label(credential.getIssuer() + "  ·  " + expires);
            details.getStyleClass().add("caption");
            VBox text = new VBox(2, type, details);
            HBox.setHgrow(text, Priority.ALWAYS);

            boolean expired = credential.getExpirationDate() != null && credential.getExpirationDate().before(new Date());
            Label tag = expired ? Ui.tag("Expired", "tag-danger")
                    : credential.isVerified() ? Ui.tag("Verified", "tag-success") : Ui.tag("Pending review", "tag-warning");
            HBox row = new HBox(12, text, tag);
            row.getStyleClass().add("divided-row");
            row.setAlignment(Pos.CENTER_LEFT);
            credentialList.getChildren().add(row);
        }
    }

    @FXML
    private void submitCredential() {
        errorLabel.setText("");
        String type = typeBox.getValue();
        String issuer = issuerField.getText().trim();
        if (issuer.isEmpty()) {
            issuerField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter who issued it, like American Red Cross.");
            return;
        }
        YearMonth month = parseMonth(expirationField.getText());
        if (month == null) {
            expirationField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter the expiration date as MM / YYYY, like 03 / 2027.");
            return;
        }
        if (month.isBefore(YearMonth.now())) {
            expirationField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("That credential has already expired.");
            return;
        }
        // valid through the end of the month it expires
        Date expiration = Date.from(month.atEndOfMonth().atStartOfDay(ZoneId.systemDefault()).toInstant());
        if (!HurricaneApplication.getInstance().submitCredential(type, issuer, expiration)) {
            errorLabel.setText("Couldn't save the credential. Try again.");
            return;
        }
        issuerField.clear();
        expirationField.clear();
        typeBox.getSelectionModel().selectFirst();
        showCredentials();
        showMessage("✓  " + type + " submitted. An admin will verify it.", true);
    }

    /** Reads "03/2027", "3 / 2027" or "03-2027". */
    private static YearMonth parseMonth(String text) {
        String[] parts = text.trim().split("\\s*[/\\-]\\s*");
        if (parts.length != 2) {
            return null;
        }
        try {
            int month = Integer.parseInt(parts[0]);
            int year = Integer.parseInt(parts[1]);
            if (month < 1 || month > 12 || year < 2000 || year > 2100) {
                return null;
            }
            return YearMonth.of(year, month);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @FXML
    private void logout() throws IOException {
        HurricaneApplication.getInstance().logout();
        App.setRoot("landing");
    }

    private void showMessage(String text, boolean ok) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().removeAll("text-primary", "error-label");
        messageLabel.getStyleClass().add(ok ? "text-primary" : "error-label");
        Ui.show(messageLabel, true);
    }
}
