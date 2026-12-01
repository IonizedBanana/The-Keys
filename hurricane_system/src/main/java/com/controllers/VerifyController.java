package com.controllers;

import java.io.IOException;
import java.util.function.BooleanSupplier;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.users.UserType;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.util.Duration;

/**
 * Controls the "pending verification" screen shown after a volunteer, dispatcher,
 * shelter worker or admin signs up.
 *
 * <p>There is no real background check: the screen waits {@value #CHECK_SECONDS}
 * seconds, ticking off each step, then creates the account, signs the user in and
 * sends them to their home screen. Nothing is saved until the check "passes", so
 * cancelling (or closing the app) leaves no account behind.</p>
 */
public class VerifyController {

    /** How long the pretend background check takes. */
    private static final double CHECK_SECONDS = 5;

    /** How long "You're verified" stays up before moving on. */
    private static final double DONE_SECONDS = 1.2;

    @FXML
    private ProgressIndicator spinner;

    @FXML
    private Label doneMark;

    @FXML
    private Label titleLabel;

    @FXML
    private Label subtitleLabel;

    @FXML
    private Label step1Mark;

    @FXML
    private Label step2Mark;

    @FXML
    private Label step3Mark;

    @FXML
    private Label step3Text;

    @FXML
    private Label errorLabel;

    @FXML
    private Button cancelButton;

    @FXML
    private Button backButton;

    /** The check that's running, so cancelling can stop it before the account is made. */
    private Timeline check;

    /**
     * Starts the pretend background check. Called by the sign-up screen right after loading this one.
     *
     * @param type          the account type being checked
     * @param createAccount creates, saves and signs in the account; returns false if that failed
     */
    public void start(UserType type, BooleanSupplier createAccount) {
        subtitleLabel.setText("We're checking your " + type.ASCII.toLowerCase()
                + " application. This only takes a few seconds, so keep this window open.");
        step3Text.setText("Approving your " + type.ASCII.toLowerCase() + " account");

        check = new Timeline(
                new KeyFrame(Duration.seconds(CHECK_SECONDS * 0.3), e -> tick(step1Mark)),
                new KeyFrame(Duration.seconds(CHECK_SECONDS * 0.7), e -> tick(step2Mark)),
                new KeyFrame(Duration.seconds(CHECK_SECONDS), e -> finish(createAccount)));
        check.play();
    }

    private void finish(BooleanSupplier createAccount) {
        // past this point the account may exist, so cancelling no longer makes sense
        show(cancelButton, false);
        show(spinner, false);

        if (!createAccount.getAsBoolean()) {
            titleLabel.setText("We couldn't finish your sign-up");
            subtitleLabel.setText("Your details passed, but the account couldn't be saved.");
            errorLabel.setText("The username may have just been taken. Go back and try again.");
            show(backButton, true);
            return;
        }

        tick(step3Mark);
        show(doneMark, true);
        titleLabel.setText("You're verified");
        subtitleLabel.setText("Signing you in...");

        PauseTransition pause = new PauseTransition(Duration.seconds(DONE_SECONDS));
        pause.setOnFinished(e -> goTo(NavController.homePage(HurricaneApplication.getInstance().getCurrentUser())));
        pause.play();
    }

    @FXML
    private void cancel() {
        if (check != null) {
            check.stop();
        }
        goTo("signup");
    }

    private static void tick(Label mark) {
        mark.setText("✓");
        mark.getStyleClass().add("done");
    }

    private static void goTo(String fxml) {
        try {
            App.setRoot(fxml);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
