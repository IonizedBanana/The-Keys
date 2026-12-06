package com.controllers;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;

import com.hurricane.App;
import com.model.HurricaneApplication;
import com.model.Resource;
import com.model.Shelter;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Controls the Transfer Resources screen. A shelter worker picks one of the
 * resources their shelter has, an amount up to what is on hand, and another
 * shelter to send it to.
 */
public class TransferController {

  /** How the other shelter stands on the resource being sent. Lower sorts first. */
  private static final int NONE = 0;
  private static final int OUT = 1;
  private static final int LOW = 2;
  private static final int FINE = 3;

  /** Injected from the fx:include with fx:id="nav". */
  @FXML
  private NavController navController;

  @FXML
  private ComboBox<Resource> resourceBox;

  @FXML
  private TextField amountField;

  @FXML
  private Label unitLabel;

  @FXML
  private ComboBox<Shelter> targetBox;

  @FXML
  private Label fromNameLabel;

  @FXML
  private Label fromChangeLabel;

  @FXML
  private Label toNameLabel;

  @FXML
  private Label toChangeLabel;

  @FXML
  private Label errorLabel;

  @FXML
  private Button sendButton;

  @FXML
  private VBox lowList;

  private Shelter myShelter;
  private final ArrayList<Shelter> otherShelters = new ArrayList<Shelter>();

  @FXML
  private void initialize() {
    navController.setActive(NavController.Page.HOME);

    HurricaneApplication app = HurricaneApplication.getInstance();
    myShelter = app.getMyShelter();
    sendButton.setDisable(true);
    if (myShelter == null) {
      errorLabel.setText("You are not assigned to a shelter.");
      return;
    }

    for (Shelter shelter : app.getShelters()) {
      if (!shelter.getName().equals(myShelter.getName())) {
        otherShelters.add(shelter);
      }
    }
    fromNameLabel.setText(myShelter.getName());

    setUpResourceBox();
    setUpTargetBox();
    fillLowList();

    amountField.textProperty().addListener((obs, was, now) -> update());
    resourceBox.valueProperty().addListener((obs, was, now) -> {
      unitLabel.setText(now == null || now.getUnit() == null ? "" : now.getUnit().ASCII);
      refreshTargets();
      fillLowList();
      update();
    });
    targetBox.valueProperty().addListener((obs, was, now) -> update());

    // only resources the shelter actually has can be sent
    for (Resource resource : myShelter.getResources()) {
      if (resource.getQuantity() > 0) {
        resourceBox.getItems().add(resource);
      }
    }
    if (resourceBox.getItems().isEmpty()) {
      errorLabel.setText("Your shelter has no resources to send.");
      resourceBox.setDisable(true);
      amountField.setDisable(true);
      targetBox.setDisable(true);
    } else {
      resourceBox.getSelectionModel().selectFirst();
    }
    update();
  }

  // ---------------------------------------------------------------- form

  private void setUpResourceBox() {
    resourceBox.setConverter(new StringConverter<Resource>() {
      @Override
      public String toString(Resource resource) {
        if (resource == null) {
          return "";
        }
        String unit = resource.getUnit() == null ? "" : " " + resource.getUnit().ASCII.toLowerCase();
        return nameOf(resource) + " · " + format(resource.getQuantity()) + unit + " on hand";
      }

      @Override
      public Resource fromString(String text) {
        return null;
      }
    });
  }

  private void setUpTargetBox() {
    targetBox.setConverter(new StringConverter<Shelter>() {
      @Override
      public String toString(Shelter shelter) {
        if (shelter == null) {
          return "";
        }
        Resource sending = resourceBox.getValue();
        if (sending == null) {
          return shelter.getName();
        }
        String what = nameOf(sending).toLowerCase();
        switch (statusOf(shelter, sending)) {
          case NONE:
            return shelter.getName() + " · has no " + what;
          case OUT:
            return shelter.getName() + " · out of " + what;
          case LOW:
            return shelter.getName() + " · low on " + what;
          default:
            return shelter.getName();
        }
      }

      @Override
      public Shelter fromString(String text) {
        return null;
      }
    });
    refreshTargets();
  }

  /** Re-sorts the shelters so the ones that need the chosen resource most come first. */
  private void refreshTargets() {
    Shelter chosen = targetBox.getValue();
    Resource sending = resourceBox.getValue();
    ArrayList<Shelter> sorted = new ArrayList<Shelter>(otherShelters);
    if (sending != null) {
      sorted.sort(Comparator.comparingInt((Shelter s) -> statusOf(s, sending))
          .thenComparing(Shelter::getName));
    }
    targetBox.getItems().setAll(sorted);
    if (chosen != null) {
      targetBox.setValue(chosen);
    } else if (sending != null && !sorted.isEmpty() && statusOf(sorted.get(0), sending) < FINE) {
      // start on the shelter that needs it most
      targetBox.setValue(sorted.get(0));
    }
  }

  /** Re-checks the amount, refreshes the before/after preview and enables Send when valid. */
  private void update() {
    Resource sending = resourceBox.getValue();
    Shelter target = targetBox.getValue();
    errorLabel.setText("");
    sendButton.setDisable(true);
    if (sending == null) {
      fromChangeLabel.setText("");
      toNameLabel.setText("");
      toChangeLabel.setText("");
      return;
    }

    double onHand = sending.getQuantity();
    double amount = parseAmount(amountField.getText());
    boolean blank = amountField.getText() == null || amountField.getText().isBlank();
    boolean valid = amount > 0 && amount <= onHand;
    String unit = sending.getUnit() == null ? "" : " " + sending.getUnit().ASCII.toLowerCase();

    if (!blank && amount <= 0) {
      errorLabel.setText("Enter an amount above 0.");
    } else if (amount > onHand) {
      errorLabel.setText("You only have " + format(onHand) + unit + " of " + nameOf(sending).toLowerCase() + ".");
    }
    styleAmount(!blank && !valid);

    double sent = valid ? amount : 0;
    fromChangeLabel.setText(format(onHand) + " → " + format(onHand - sent) + unit);

    if (target == null) {
      toNameLabel.setText("");
      toChangeLabel.setText("");
    } else {
      double has = quantityIn(target, sending);
      toNameLabel.setText(target.getName());
      toChangeLabel.setText(format(has) + " → " + format(has + sent) + unit);
    }
    sendButton.setDisable(!valid || target == null);
  }

  private void styleAmount(boolean invalid) {
    amountField.getStyleClass().remove("invalid");
    if (invalid) {
      amountField.getStyleClass().add("invalid");
    }
  }

  @FXML
  private void handleSend() throws IOException {
    Resource sending = resourceBox.getValue();
    Shelter target = targetBox.getValue();
    double amount = parseAmount(amountField.getText());
    if (sending == null || target == null || amount <= 0 || amount > sending.getQuantity()) {
      return;
    }

    double left = sending.getQuantity() - amount;
    sending.setQuantity(left < 1e-9 ? 0 : left);
    // adds to the target's matching resource, or gives it a new one
    target.recieveResource(new Resource(sending.getType(), sending.getDescription(), amount, sending.getUnit()));
    HurricaneApplication.getInstance().saveData();
    goHome();
  }

  @FXML
  private void handleCancel() throws IOException {
    goHome();
  }

  private void goHome() throws IOException {
    App.setRoot(NavController.homePage(HurricaneApplication.getInstance().getCurrentUser()));
  }

  // ---------------------------------------------------------------- shelters running low

  /** Lists the other shelters that are low or out of the selected resource, out first. */
  private void fillLowList() {
    lowList.getChildren().clear();
    Resource sending = resourceBox.getValue();
    if (sending == null) {
      return;
    }

    ArrayList<Object[]> rows = new ArrayList<Object[]>();
    for (Shelter shelter : otherShelters) {
      Resource match = find(shelter, sending);
      // a shelter with none of it counts as out
      if (match == null || match.getIsOut() || match.getIsLow()) {
        rows.add(new Object[] { shelter, match });
      }
    }
    rows.sort(Comparator.comparingInt((Object[] row) -> isOut((Resource) row[1]) ? 0 : 1)
        .thenComparing(row -> ((Shelter) row[0]).getName()));

    if (rows.isEmpty()) {
      Label none = new Label("No other shelters are low on " + nameOf(sending).toLowerCase() + ".");
      none.getStyleClass().add("text-secondary");
      lowList.getChildren().add(none);
      return;
    }
    for (Object[] row : rows) {
      lowList.getChildren().add(lowRow((Shelter) row[0], (Resource) row[1], sending));
    }
  }

  private static boolean isOut(Resource resource) {
    return resource == null || resource.getIsOut();
  }

  /** One row of the low list. The resource is null when the shelter has none, so the sent one gives the name and unit. */
  private HBox lowRow(Shelter shelter, Resource resource, Resource sending) {
    Label name = new Label(shelter.getName());
    name.getStyleClass().add("h3");
    String unit = sending.getUnit() == null ? "" : " " + sending.getUnit().ASCII.toLowerCase();
    double quantity = resource == null ? 0 : resource.getQuantity();
    Label detail = new Label(nameOf(sending) + " · " + format(quantity) + unit);
    detail.getStyleClass().add("caption");

    boolean out = isOut(resource);
    Label tag = new Label(out ? "OUT" : "LOW");
    tag.getStyleClass().addAll("tag", out ? "tag-danger" : "tag-warning");

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    HBox row = new HBox(8, new VBox(2, name, detail), spacer, tag);
    row.setAlignment(Pos.CENTER_LEFT);
    row.getStyleClass().add("divided-row");
    return row;
  }

  // ---------------------------------------------------------------- helpers

  /** How a shelter stands on a resource (matched by type and unit). */
  private static int statusOf(Shelter shelter, Resource sending) {
    Resource match = find(shelter, sending);
    if (match == null) {
      return NONE;
    }
    if (match.getIsOut()) {
      return OUT;
    }
    return match.getIsLow() ? LOW : FINE;
  }

  private static double quantityIn(Shelter shelter, Resource sending) {
    Resource match = find(shelter, sending);
    return match == null ? 0 : match.getQuantity();
  }

  private static Resource find(Shelter shelter, Resource sending) {
    for (Resource resource : shelter.getResources()) {
      if (resource.getType() == sending.getType() && resource.getUnit() == sending.getUnit()) {
        return resource;
      }
    }
    return null;
  }

  private static String nameOf(Resource resource) {
    return resource.getType() == null ? "Resource" : resource.getType().ASCII;
  }

  /** The number in the text, or -1 if it isn't one. */
  private static double parseAmount(String text) {
    try {
      return Double.parseDouble(text.trim());
    } catch (NumberFormatException | NullPointerException e) {
      return -1;
    }
  }

  /** Shows whole numbers without a trailing ".0". */
  private static String format(double quantity) {
    return quantity == Math.rint(quantity) ? String.valueOf((long) quantity) : String.valueOf(quantity);
  }
}
