package com.controllers;

import java.util.function.BiConsumer;

import com.model.Resource;

import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * Controls one row loaded from resource-row.fxml. Call {@link #setResource} to fill it in.
 */
public class ResourceRowController {

    @FXML
    private Label nameLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private TextField quantityField;

    @FXML
    private Label unitLabel;

    @FXML
    private CheckBox lowCheckBox;

    @FXML
    private Label statusLabel;

    private Resource resource;
    private BiConsumer<Resource, Double> onUpdate;
    private Runnable onChanged;

    /**
     * Fills the row from a resource.
     *
     * @param resource  the resource to show
     * @param onUpdate  called with the resource and the new quantity when Update is pressed
     * @param onChanged called after anything about the resource changes (new quantity or low flag)
     */
    public void setResource(Resource resource, BiConsumer<Resource, Double> onUpdate, Runnable onChanged) {
        this.resource = resource;
        this.onUpdate = onUpdate;
        this.onChanged = onChanged;

        nameLabel.setText(resource.getType() == null ? "Resource" : resource.getType().ASCII);
        descriptionLabel.setText(resource.getDescription() == null ? "" : resource.getDescription());
        unitLabel.setText(resource.getUnit() == null ? "" : resource.getUnit().ASCII);
        refresh();
    }

    /** Re-reads the resource's state into the quantity, checkbox and status tag. */
    private void refresh() {
        quantityField.setText(format(resource.getQuantity()));
        quantityField.getStyleClass().remove("invalid");

        lowCheckBox.setSelected(resource.getIsLow());
        // an item that is out is already past low
        lowCheckBox.setDisable(resource.getIsOut());

        if (resource.getIsOut()) {
            statusLabel.setText("OUT");
            statusLabel.getStyleClass().setAll("tag", "tag-danger");
        } else if (resource.getIsLow()) {
            statusLabel.setText("LOW");
            statusLabel.getStyleClass().setAll("tag", "tag-warning");
        } else {
            statusLabel.setText("IN STOCK");
            statusLabel.getStyleClass().setAll("tag", "tag-success");
        }
    }

    @FXML
    private void handleUpdate() {
        double newQuantity;
        try {
            newQuantity = Double.parseDouble(quantityField.getText().trim());
        } catch (NumberFormatException e) {
            newQuantity = -1;
        }
        if (newQuantity < 0) {
            if (!quantityField.getStyleClass().contains("invalid")) {
                quantityField.getStyleClass().add("invalid");
            }
            return;
        }
        if (onUpdate != null) {
            onUpdate.accept(resource, newQuantity);
        }
        refresh();
        if (onChanged != null) {
            onChanged.run();
        }
    }

    @FXML
    private void handleLowToggled() {
        resource.setIsLow(lowCheckBox.isSelected());
        refresh();
        if (onChanged != null) {
            onChanged.run();
        }
    }

    /** Shows whole numbers without a trailing ".0". */
    private static String format(double quantity) {
        return quantity == Math.rint(quantity) ? String.valueOf((long) quantity) : String.valueOf(quantity);
    }
}
