package com.controllers;

import java.io.IOException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Resource;
import com.model.ResourceType;
import com.model.Shelter;
import com.model.Unit;
import com.model.users.User;
import com.model.users.Victim;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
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
  private Button receiveButton;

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

<<<<<<< HEAD
=======
  @FXML
  private void handleTransfer() throws IOException {
    App.setRoot("transfer");
  }

>>>>>>> ui
  /** Opens the dialog for receiving a new resource, then adds it to the shelter. */
  @FXML
  private void handleReceive() {
    if (shelter == null) {
      return;
    }
    Optional<Resource> received = new ReceiveResourceDialog().showAndWait();
    if (received.isEmpty()) {
      return;
    }
    // adds to the matching resource (same type and unit) if there is one, otherwise adds a new one
    shelter.recieveResource(received.get());
    HurricaneApplication.getInstance().saveData();
    rebuildResources();
  }

  /** Redraws every resource row and refreshes the banner and stock card. */
  private void rebuildResources() {
    resourceList.getChildren().clear();
    for (Resource resource : shelter.getResources()) {
      addResourceRow(resource);
    }
    updateResourceWarning();
    updateStockStatus();
  }

  /**
   * Dialog for entering a received resource: type, description, quantity and unit.
   * Returns the new Resource, or nothing if cancelled. The Receive button stays
   * disabled until the quantity is a number above 0.
   */
  private class ReceiveResourceDialog extends Dialog<Resource> {

    ReceiveResourceDialog() {
      ComboBox<ResourceType> typeBox = new ComboBox<ResourceType>();
      typeBox.getItems().addAll(ResourceType.values());
      typeBox.getSelectionModel().selectFirst();
      typeBox.setMaxWidth(Double.MAX_VALUE);

      TextField descriptionField = new TextField();
      descriptionField.setPromptText("e.g. Jugs of water");

      TextField quantityField = new TextField();
      quantityField.setPromptText("0");

      ComboBox<Unit> unitBox = new ComboBox<Unit>();
      unitBox.getItems().addAll(Unit.values());
      unitBox.getSelectionModel().selectFirst();
      unitBox.setMaxWidth(Double.MAX_VALUE);

      GridPane form = new GridPane();
      form.setHgap(12);
      form.setVgap(12);
      form.setPadding(new Insets(24));
      form.setPrefWidth(380);
      form.addRow(0, fieldLabel("Type"), typeBox);
      form.addRow(1, fieldLabel("Description"), descriptionField);
      form.addRow(2, fieldLabel("Quantity"), quantityField);
      form.addRow(3, fieldLabel("Unit"), unitBox);
      GridPane.setHgrow(typeBox, javafx.scene.layout.Priority.ALWAYS);
      GridPane.setHgrow(descriptionField, javafx.scene.layout.Priority.ALWAYS);
      GridPane.setHgrow(quantityField, javafx.scene.layout.Priority.ALWAYS);
      GridPane.setHgrow(unitBox, javafx.scene.layout.Priority.ALWAYS);

      ButtonType receive = new ButtonType("Receive", ButtonBar.ButtonData.OK_DONE);
      ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);

      setTitle("Receive Resource");
      if (receiveButton.getScene() != null) {
        initOwner(receiveButton.getScene().getWindow());
      }
      DialogPane pane = getDialogPane();
      // dialogs open in their own window, so they don't get the scene's stylesheet
      pane.getStylesheets().add(App.class.getResource("styles.css").toExternalForm());
      pane.setContent(form);
      pane.getButtonTypes().addAll(cancel, receive);
      pane.lookupButton(cancel).getStyleClass().add("secondary");

      Node receiveNode = pane.lookupButton(receive);
      receiveNode.setDisable(true);
      quantityField.textProperty().addListener((obs, was, now) -> {
        boolean valid = parseQuantity(now) > 0;
        receiveNode.setDisable(!valid);
        if (valid || now.isBlank()) {
          quantityField.getStyleClass().remove("invalid");
        } else if (!quantityField.getStyleClass().contains("invalid")) {
          quantityField.getStyleClass().add("invalid");
        }
      });

      setResultConverter(button -> {
        if (button != receive) {
          return null;
        }
        return new Resource(typeBox.getValue(), descriptionField.getText().trim(),
            parseQuantity(quantityField.getText()), unitBox.getValue());
      });
    }

    private Label fieldLabel(String text) {
      Label label = new Label(text);
      label.getStyleClass().add("field-label");
      return label;
    }

    /** The number in the text, or -1 if it isn't one. */
    private double parseQuantity(String text) {
      try {
        return Double.parseDouble(text.trim());
      } catch (NumberFormatException e) {
        return -1;
      }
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
    fillShelterInfo();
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
