package com.model;

import java.util.HashMap;

public class HurricaneList {
  private static HurricaneList hurricaneList;
  private HashMap<String, Hurricane> hurricanes;

  private HurricaneList() {
    hurricanes = DataReader.getHurricanes();
  }

  public static HurricaneList getInstance() {
    if (hurricaneList == null) {
      hurricaneList = new HurricaneList();
      return hurricaneList;
    }
    return hurricaneList;
  }

  public Hurricane getHurricane(String name) {
    return hurricanes.get(name);
  }

  /**
   * Adds a hurricane to the list. Ignores null hurricanes and ones without a
   * name or with a category outside 1 to 5 (see Hurricane.isValid()).
   *
   * @param hurricane the hurricane to add
   */
  public void addHurricane(Hurricane hurricane) {
    if (hurricane == null || !hurricane.isValid()) {
      return;
    }
    hurricanes.put(hurricane.getName(), hurricane);
  }

  public boolean save() {
    return DataWriter.saveHurricanes(hurricanes);
  }
  
  public void clear() {
    this.hurricanes = new HashMap<String, Hurricane>();
  }

  public HashMap<String, Hurricane> getHurricaneList() {
    return this.hurricanes;
  }
}
