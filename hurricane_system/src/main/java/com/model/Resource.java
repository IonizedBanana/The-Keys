package com.model;
/**
 * 
 * Resource
 * @author LoganH627
 */
public class Resource {
    private ResourceType type;
    private String description;
    private double quantity;
    private Unit unit;
    private boolean isLow;
    private boolean isOut;

    public Resource(ResourceType type, String description, double quantity, Unit unit, boolean isLow) {
        this.type = type;
        this.description = description;
        this.unit = unit;
        this.isLow = isLow;
        setQuantity(quantity);
    }
    public Resource(ResourceType type, String description, double quantity, Unit unit) {
        this.type = type;
        this.description = description;
        this.unit = unit;
        this.isLow = false;
        setQuantity(quantity);
    }
    public void setQuantity(double newQuantity) {
        if(newQuantity >= 0) {
            this.quantity = newQuantity;
        } else {
            return;
        }
        if (this.quantity == 0) {
            this.isOut = true;
        } else {
            this.isOut = false;
        }
    }
    public void updateQuantity(double delta) {
        if (this.quantity + delta < 0) {
            this.quantity = 0;
        } else {
            this.quantity += delta;
        }
        if (this.quantity == 0) {
            this.isOut = true;
        } else if (this.isOut && this.quantity != 0) {
            this.isOut = false;
        }
    }
    public ResourceType getType() {
        return type;
    }
    public String getDescription() {
        return description;
    }
    public void updateDescription(String description) {
        this.description += (", " + description);
    }
    public double getQuantity() {
        return quantity;
    }
    public Unit getUnit() {
        return unit;
    }
    public boolean getIsLow() {
        return isLow;
    }
    public void setIsLow(boolean isLow) {
        this.isLow = isLow;
    }
    public boolean getIsOut() {
        return isOut;
    }
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Resource) || other == null) {
            return false;
        }
        if (this.unit != Unit.QTY) {
            return this.type == ((Resource)other).type && this.unit == ((Resource)other).unit;
        } else {
            return this.type == ((Resource)other).type && this.unit == ((Resource)other).unit && this.description.equalsIgnoreCase(((Resource)other).description);
        }
    }
    // public boolean equals(Resource other) {
    //     if (other == null) {
    //         return false;
    //     } 
    //     return this.type == other.type &&
    //            this.unit == other.unit;
    // }
    public String toString() {
    return (quantity + " " +this.unit.ASCII + " of " + this.type.ASCII);
  }
}
