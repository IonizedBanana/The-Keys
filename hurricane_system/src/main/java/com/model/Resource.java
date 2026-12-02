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

    public Resource(ResourceType type, String description, double quantity, Unit unit) {
        this.type = type;
        this.description = description;
        if (quantity > 0) {
            this.quantity = quantity;
        } else {
            return;
        }
        this.unit = unit;
    }
    public void setQuantity(double newQuantity) {
        if(newQuantity > 0) {
            this.quantity = newQuantity;
        } else {
            return;
        }
    }
    public void updateQuantity(double delta) {
        if (this.quantity + delta < 0) {
            this.quantity = 0;
        } else {
            this.quantity += delta;
        }
    }
    public ResourceType getType() {
        return type;
    }
    public String getDescription() {
        return description;
    }
    public double getQuantity() {
        return quantity;
    }
    public Unit getUnit() {
        return unit;
    }
    
    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Resource) || other == null) {
            return false;
        }
        return this.type == ((Resource)other).type &&
               this.unit == ((Resource)other).unit;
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
