package com.controllers;

import java.util.function.Consumer;

import com.model.users.Victim;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Controls one row loaded from party-row.fxml. Call {@link #setParty} to fill it in.
 */
public class PartyRowController {

    @FXML
    private Label nameLabel;

    @FXML
    private Label detailsLabel;

    private Victim.Party party;
    private Consumer<Victim.Party> onCheckIn;

    /**
     * Fills the row from a party.
     *
     * @param party     the party to show
     * @param onCheckIn called with the party when its Check In button is pressed
     */
    public void setParty(Victim.Party party, Consumer<Victim.Party> onCheckIn) {
        this.party = party;
        this.onCheckIn = onCheckIn;

        nameLabel.setText(party.getName());
        detailsLabel.setText(describe(party));
    }

    /** e.g. "3 people + 1 pet". */
    private static String describe(Victim.Party party) {
        String text = party.getSize() + (party.getSize() == 1 ? " person" : " people");
        if (party.getPets() > 0) {
            text += " + " + party.getPets() + (party.getPets() == 1 ? " pet" : " pets");
        }
        return text;
    }

    @FXML
    private void handleCheckIn() {
        if (onCheckIn != null && party != null) {
            onCheckIn.accept(party);
        }
    }
}
