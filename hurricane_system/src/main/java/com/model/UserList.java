package com.model;

import java.util.HashMap;
import com.model.users.*;

public class UserList {
  private static UserList userList;
  private HashMap<String, User> users;

  private UserList() {
    users = DataReader.getUsers();
  }

  public static UserList getInstance() {
    if (userList == null) {
      userList = new UserList();
      return userList;
    }
    return userList;
  }

  public User getUser(String name) {
    return users.get(name.toLowerCase());
  }

  public void addUser(User user) {
    if (users.containsKey(user.getUsername().toLowerCase())) {
      return;
    }
    users.put(user.getUsername().toLowerCase(), user);
  }

  public boolean save() {
    return DataWriter.saveUsers(users);
  }

  public HashMap<String, User> getUserList() {
    return this.users;
  }

  public void clear() {
    this.users = new HashMap<String, User>();
  }

  public boolean usernameTaken(String username) {
    return users.containsKey(username.toLowerCase());
  }

  public void convert(User user) {
    if (user.getId().equals(users.get(user.getUsername()).getId())) {
      users.replace(user.getUsername(), user);
    }
  }
}
