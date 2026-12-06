package com.controllers;

import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Map;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Resource;
import com.model.Shelter;
import com.model.users.User;
import com.model.users.Victim;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Controls the shelter worker home screen, including the scrollable list of
 * incoming parties (one party-row.fxml per party in the shelter's expected
 * arrivals).
 */
public class ShelterWorkerHomeController {

  /** Injected from the fx:include with fx:id="nav". */
  @FXML
  private NavController navController;

  @FXML
  private Label shelterName;

  @FXML
  private Label greetingLabel;

  @FXML
  private Label addressLabel;

  @FXML
  private VBox occupancyBox;

  @FXML
  private Label occupancyEmptySpaces;

  @FXML
  private Label occupancyValueDisplay;

  @FXML
  private ProgressBar occupancyBar;

  @FXML
  private VBox expectedArrivalsBox;

  @FXML
  private Label expectedArrivalsValue;

  @FXML
  private Label petsLabel;

  @FXML
  private Label partyCountLabel;

  @FXML
  private VBox partyList;

  @FXML
  private VBox stockBox;

  @FXML
  private Label stockLabel;

  @FXML
  private VBox resourceList;

  @FXML
  private HBox resourceWarning;

  @FXML
  private Label resourceWarningLabel;

  private Shelter shelter;

  @FXML
  private void initialize() {
    navController.setActive(NavController.Page.HOME);

    HurricaneApplication app = HurricaneApplication.getInstance();
    User user = app.getCurrentUser();
    greetingLabel.setText(greeting() + (user == null ? "" : ", " + user.getFirstName()));

    shelter = app.getMyShelter();
    if (shelter != null) {
      fillShelterInfo();
      for (Resource resource : shelter.getResources()) {
        addResourceRow(resource);
      }
      updateResourceWarning();
      updateStockStatus();
      // copy, because checking in removes from the shelter's map
      for (Victim.Party party : new ArrayList<Victim.Party>(shelter.getExpectedArrivals().values())) {
        addRow(party);
      }
    }
    updateCount();
  }

  /** Fills the header, occupancy card and pets card from the shelter. */
  private void fillShelterInfo() {
    int used = shelter.getUsedCapacity();
    int total = shelter.getTotalCapacity();

    shelterName.setText(shelter.getName());
    addressLabel.setText("· You manage this shelter · " + shelter.getAddress());
    occupancyValueDisplay.setText(used + " / " + total);
    occupancyEmptySpaces.setText(shelter.availableSpace() + " spaces open");
    double occupancyPercent = (double) used / total;
    occupancyBar.setProgress(occupancyPercent);
    int expectedArrivals = 0;
    for (Map.Entry<String, Victim.Party> set : shelter.getExpectedArrivals().entrySet()) {
      expectedArrivals += set.getValue().getSize();
    }
    expectedArrivalsValue.setText(expectedArrivals + "");
    petsLabel.setText(String.valueOf(shelter.getRegisteredPets().size()));
    if (occupancyPercent >= 0.6 && occupancyPercent <= 0.8) {
      occupancyBox.setStyle("-fx-border-width: 3 0 0 0; -fx-border-color: yellow;");
    } else if (occupancyPercent > 0.8) {
      occupancyBox.setStyle("-fx-border-width: 3 0 0 0; -fx-border-color: red;");
    } else {
      occupancyBox.setStyle("-fx-border-width: 3 0 0 0; -fx-border-color: green;");
    }
  }

  /** Loads one copy of resource-row.fxml for a resource and adds it to the list. */
  private void addResourceRow(Resource resource) {
    try {
      FXMLLoader loader = new FXMLLoader(App.class.getResource("resource-row.fxml"));
      Node row = loader.load();
      ResourceRowController controller = loader.getController();
      controller.setResource(resource, this::updateQuantity, this::resourceChanged);
      resourceList.getChildren().add(row);
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  /** Sets a resource to a new quantity (0 is allowed and marks it out). */
  private void updateQuantity(Resource resource, double newQuantity) {
    resource.setQuantity(newQuantity);
  }

  /** Runs after a quantity or the low flag changes: save, and refresh the out-of-stock banner. */
  private void resourceChanged() {
    HurricaneApplication.getInstance().saveData();
    updateResourceWarning();
    updateStockStatus();
  }

  /** Updates the stock status card: red if anything is out, yellow if anything is low, else green. */
  private void updateStockStatus() {
    int out = 0;
    int low = 0;
    for (Resource resource : shelter.getResources()) {
      if (resource.getIsOut()) {
        out++;
      } else if (resource.getIsLow()) {
        low++;
      }
    }

    String text;
    String color;
    if (out > 0) {
      text = out + (out == 1 ? " item" : " items") + " out of stock";
      if (low > 0) {
        text += ", " + low + (low == 1 ? " item" : " items") + " low";
      }
      color = "red";
    } else if (low > 0) {
      text = low + (low == 1 ? " item is low" : " items are low");
      color = "yellow";
    } else {
      text = "All stock is good!";
      color = "green";
    }
    stockLabel.setText(text);
    stockBox.setStyle("-fx-border-width: 3 0 0 0; -fx-border-color: " + color + ";");
  }

  /** Shows the red banner naming every resource that is out, or hides it when none are. */
  private void updateResourceWarning() {
    ArrayList<String> out = new ArrayList<String>();
    for (Resource resource : shelter.getResources()) {
      if (resource.getIsOut()) {
        out.add(resource.getType() == null ? "a resource" : resource.getType().ASCII.toLowerCase());
      }
    }
    boolean show = !out.isEmpty();
    resourceWarning.setVisible(show);
    resourceWarning.setManaged(show);
    if (show) {
      resourceWarningLabel.setText("Out of " + String.join(", ", out)
          + ". Victims and donors see this on the shelter page.");
    }
  }

  /** Loads one copy of the row template, fills it in and adds it to the list. */
  private void addRow(Victim.Party party) {
    try {
      FXMLLoader loader = new FXMLLoader(App.class.getResource("party-row.fxml"));
      Node row = loader.load();
      PartyRowController controller = loader.getController();
      controller.setParty(party, p -> checkIn(p, row));
      partyList.getChildren().add(row);
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  private void checkIn(Victim.Party party, Node row) {
    shelter.registerArrival(party);
    HurricaneApplication.getInstance().saveData();
    partyList.getChildren().remove(row);
    updateCount();
  }

  private void updateCount() {
    partyCountLabel.setText(partyList.getChildren().size() + " notified");
  }

  private static String greeting() {
    int hour = LocalTime.now().getHour();
    if (hour < 12) {
      return "Good morning";
    }
    return hour < 18 ? "Good afternoon" : "Good evening";
  }
}
