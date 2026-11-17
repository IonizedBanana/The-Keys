package com.model.location;

public class Address {
  private String street;
  private String city;
  private String state;
  private String zip;

  public Address(String street, String city, String state, String zip) {
    if (street == null || city == null || state == null || zip == null) {
      return;
    }
    this.street = street;
    this.city = city;
    this.state = state;
    this.zip = zip;
  }

  public Address(String city, String state) {
    if (city == null || state == null) {
      return;
    }
    this.city = city;
    this.state = state;
    this.street = null;
    this.zip = null;
  }

  public String getStreet() {
    return street;
  }

  public String getCity() {
    return city;
  }

  public String getState() {
    return state;
  }

  public String getZip() {
    return zip;
  }

  public Coordinates getCoordinates() {
    try {
      return MapTools.getInstance().getCoordinates(this);
    } catch (Exception e) {
      e.printStackTrace();
      return null;
    }
  }

  public String toString() {
    if (street == null && zip == null) {
      return String.format("%s, %s", city, state);
    }
    return String.format("%s, %s, %s %s", street, city, state, zip);
  }

  public double getDistanceTo(Address address) {
    final double DEGREES_TO_KM = 111.2;
    final double KM_TO_MILES = 0.6213712;
    Coordinates here = this.getCoordinates();
    Coordinates there = address.getCoordinates();
    // added due to crashes
    if (here == null || there == null)
      return -99999999;
    double latDiff = Math.abs(here.getLatitude() - there.getLatitude());
    double longDiff = Math.abs(here.getLongitude() - there.getLongitude());
    double distanceApprox = Math.sqrt(Math.pow(latDiff, 2) + Math.pow(longDiff, 2));
    return distanceApprox * DEGREES_TO_KM * KM_TO_MILES;
  }

  public boolean isWithin(Address address, int distance) {
    return getDistanceTo(address) < distance;
  }

  /**
   * Two addresses are equal when every part matches, ignoring case and extra spaces,
   * so lists can tell "Charleston, SC" and "charleston, sc " are the same place.
   */
  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof Address)) {
      return false;
    }
    Address that = (Address) other;
    return samePart(street, that.street) && samePart(city, that.city)
        && samePart(state, that.state) && samePart(zip, that.zip);
  }

  /** Kept consistent with equals(), so equal addresses also hash the same. */
  @Override
  public int hashCode() {
    return java.util.Objects.hash(normalize(street), normalize(city), normalize(state), normalize(zip));
  }

  private static boolean samePart(String a, String b) {
    return java.util.Objects.equals(normalize(a), normalize(b));
  }

  private static String normalize(String part) {
    return part == null ? null : part.trim().toLowerCase();
  }
}
