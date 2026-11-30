package com.controllers;

import com.hurricane.Const;
import java.io.IOException;
import java.util.ArrayList;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Shelter;
import com.model.location.Address;
import com.model.users.UserType;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

/**
 * Controls the sign-up screen.
 *
 * <p>People asking for help get their account straight away. Every other type
 * goes through the verification screen first, which stands in for a background
 * check; their account is only created once it passes.</p>
 */
public class SignUpController {

    @FXML
    private ComboBox<UserType> typeBox;

    @FXML
    private Label typeHint;

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private Node phoneBox;

    @FXML
    private TextField phoneField;

    @FXML
    private Node shelterBox;

    @FXML
    private ComboBox<String> shelterChoice;

    @FXML
    private TextField streetField;

    @FXML
    private TextField cityField;

    @FXML
    private TextField stateField;

    @FXML
    private TextField zipField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label errorLabel;

    @FXML
    private void initialize() {
        ArrayList<String> shelters = new ArrayList<String>();
        for (Shelter shelter : HurricaneApplication.getInstance().getShelters()) {
            shelters.add(shelter.getName());
        }
        shelters.sort(String.CASE_INSENSITIVE_ORDER);
        shelterChoice.getItems().setAll(shelters);

        typeBox.getItems().setAll(UserType.values());
        typeBox.setConverter(new StringConverter<UserType>() {
            @Override
            public String toString(UserType type) {
                if (type == null) {
                    return "";
                }
                return type == UserType.VICTIM ? "Someone who needs help" : type.ASCII;
            }

            @Override
            public UserType fromString(String text) {
                return null;
            }
        });
        typeBox.setValue(UserType.VICTIM);
        typeBox.valueProperty().addListener((obs, old, now) -> showTypeFields());
        showTypeFields();
    }

    /** The account type picked in the dropdown at the top. */
    private UserType selectedType() {
        return typeBox.getValue() == null ? UserType.VICTIM : typeBox.getValue();
    }

    /** Shows only the extra fields the chosen account type needs. */
    private void showTypeFields() {
        UserType type = selectedType();
        show(phoneBox, needsPhone(type));
        show(shelterBox, type == UserType.SHELTER_WORKER);
        typeHint.setText(type == UserType.VICTIM
                ? "Request help, find shelters and follow your requests."
                : type.ASCII + " accounts need a quick background check before you can sign in.");
        errorLabel.setText("");
    }

    private static boolean needsPhone(UserType type) {
        return type == UserType.ADMIN || type == UserType.DISPATCHER;
    }

    @FXML
    private void signUp() throws IOException {
        clearErrors();
        UserType type = selectedType();
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String shelterName = shelterChoice.getValue();
        String street = streetField.getText().trim();
        String city = cityField.getText().trim();
        String state = stateField.getText().trim().toUpperCase();
        String zip = zipField.getText().trim();
        String password = passwordField.getText();

        if (Const.anyBlank(firstName, lastName, username, email, password, street, city, state, zip)) {
            errorLabel.setText("Fill in every field.");
            return;
        }

        if (Const.hasUppercase(username)) {
            usernameField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Username cannot contain capital letters.");
            return;
        }

        if (username.contains(" ")) {
            usernameField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Username cannot contain spaces.");
            return;
        }

        // checked now so nobody waits through verification just to find the name is gone
        if (!HurricaneApplication.getInstance().isUsernameAvailable(username)) {
            usernameField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("That username is already taken.");
            return;
        }

        if (!Const.isValidEmail(email)) {
            emailField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter a valid email.");
            return;
        }

        if (needsPhone(type) && !Const.isValidPhone(phone)) {
            phoneField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText(type.ASCII + " accounts need a 10-digit phone number, like 843-555-0142.");
            return;
        }

        if (type == UserType.SHELTER_WORKER && shelterName == null) {
            shelterChoice.setStyle(Const.ERROR_STYLE);
            errorLabel.setText(shelterChoice.getItems().isEmpty()
                    ? "There are no shelters to join yet. An admin has to add yours first."
                    : "Choose the shelter you work at.");
            return;
        }

        if (!Const.isValidStreet(street)) {
            streetField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter a valid street (e.g. 123 House St).");
            return;
        }

        if (!Const.isValidCity(city)) {
            cityField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter a valid city");
            return;
        }

        if (!Const.isValidState(state)) {
            stateField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter a valid state abbreviation.");
            return;
        }

        if (!Const.isValidZip(zip)) {
            zipField.setStyle(Const.ERROR_STYLE);
            errorLabel.setText("Enter a valid ZIP code.");
            return;
        }

        if (!Const.isPasswordLongEnough(password)) {
            errorLabel.setText("Passwords must be greater than " + Const.MIN_PASSWORD_LENGTH + " characters.");
            passwordField.setStyle(Const.ERROR_STYLE);
            confirmPasswordField.setStyle(Const.ERROR_STYLE);
            return;
        }

        if (!Const.passwordsMatch(password, confirmPasswordField.getText())) {
            errorLabel.setText("Passwords do not match.");
            confirmPasswordField.setStyle(Const.ERROR_STYLE);
            confirmPasswordField.clear();
            return;
        }

        Address address = new Address(street, city, state, zip);
        // only the fields this type uses are passed on
        String accountPhone = needsPhone(type) ? phone : null;
        String accountShelter = type == UserType.SHELTER_WORKER ? shelterName : null;

        if (type == UserType.VICTIM) {
            // people asking for help shouldn't have to wait
            if (HurricaneApplication.getInstance().createAccount(type, firstName, lastName, username, email,
                    password, address, accountPhone, accountShelter)) {
                App.setRoot(NavController.homePage(HurricaneApplication.getInstance().getCurrentUser()));
            } else {
                errorLabel.setText("Could not create account. Try again.");
            }
            return;
        }

        // everyone else is "background checked" first; the account is made when that passes
        FXMLLoader loader = new FXMLLoader(App.class.getResource("verify.fxml"));
        Parent root = loader.load();
        VerifyController verify = loader.getController();
        errorLabel.getScene().setRoot(root);
        verify.start(type, () -> HurricaneApplication.getInstance().createAccount(type, firstName, lastName,
                username, email, password, address, accountPhone, accountShelter));
    }

    @FXML
    private void switchToLogin() throws IOException {
        App.setRoot("login");
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void clearErrors() {
        errorLabel.setText("");
        usernameField.setStyle(Const.NORMAL_STYLE);
        emailField.setStyle(Const.NORMAL_STYLE);
        phoneField.setStyle(Const.NORMAL_STYLE);
        shelterChoice.setStyle(Const.NORMAL_STYLE);
        streetField.setStyle(Const.NORMAL_STYLE);
        cityField.setStyle(Const.NORMAL_STYLE);
        stateField.setStyle(Const.NORMAL_STYLE);
        zipField.setStyle(Const.NORMAL_STYLE);
        passwordField.setStyle(Const.NORMAL_STYLE);
        confirmPasswordField.setStyle(Const.NORMAL_STYLE);
    }
}
