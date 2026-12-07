package com.controllers;

import com.hurricane.App;
import com.hurricane.MapController;
import java.io.IOException;
import java.util.ArrayList;

import com.model.Hurricane;
import com.model.HurricaneApplication;
import com.model.HurricaneList;
import com.model.HurricaneStatus;
import com.model.Shelter;
import com.model.location.Address;
import com.model.location.MapTools;
import com.model.users.User;
import com.model.users.UserType;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/**
 * Controls the top navigation bar shown on every screen after login.
 */
public class NavController {

    /** The screens the nav bar can point at. */
    public enum Page { HOME, SHELTERS, REQUESTS, ASSIGNMENT, NEW_REQUEST, ACCOUNT,
        HURRICANES, ALERTS, VERIFICATIONS, DISPATCH, VOLUNTEERS }

    @FXML
    private Button homeLink;

    @FXML
    private Button hurricanesLink;

    @FXML
    private Button alertsLink;

    @FXML
    private Button verificationsLink;

    @FXML
    private Button dispatchLink;

    @FXML
    private Button volunteersLink;

    @FXML
    private Button sendAlertButton;

    @FXML
    private Button sheltersLink;

    @FXML
    private Button requestsLink;

    @FXML
    private Button assignmentLink;

    @FXML
    private Button newRequestButton;

    @FXML
    private Button accountLink;

    @FXML
    private Label stormTag;

    @FXML
    private Label initialsLabel;

    @FXML
    private Label nameLabel;

    @FXML
    private void initialize() {
        showUser();

        Hurricane storm = activeStorm();
        if (storm == null) {
            stormTag.setVisible(false);
            stormTag.setManaged(false);
        } else {
            stormTag.setText(("Hurricane " + storm.getName() + " · Cat " + storm.getCategory()).toUpperCase());
        }
        configureRoleLinks(null);
    }

    /**
     * Marks the screen the user is on. Screens that include nav.fxml with
     * fx:id="nav" get this controller injected as navController and call this
     * from their own initialize().
     *
     * @param page the current screen
     */
    public void setActive(Page page) {
        setActive(homeLink, page == Page.HOME);
        setActive(sheltersLink, page == Page.SHELTERS);
        setActive(requestsLink, page == Page.REQUESTS);
        setActive(assignmentLink, page == Page.ASSIGNMENT);
        setActive(accountLink, page == Page.ACCOUNT);
        setActive(hurricanesLink, page == Page.HURRICANES);
        setActive(alertsLink, page == Page.ALERTS);
        setActive(verificationsLink, page == Page.VERIFICATIONS);
        setActive(dispatchLink, page == Page.DISPATCH);
        setActive(volunteersLink, page == Page.VOLUNTEERS);

        configureRoleLinks(page);
        // no point offering "New Request" while already making one, and only victims can make them
        // boolean isVictim = HurricaneApplication.getInstance().isType(UserType.VICTIM);
        // show(newRequestButton, isVictim && page != Page.NEW_REQUEST);
        // show(requestsLink, isVictim);
    }

    /** 
     * Checks to see what type the user is then changes which navigation tabs 
     * are shown to the user
     * @param page the current screen
     */
    private void configureRoleLinks(Page page) {
        boolean isVolunteer = HurricaneApplication.getInstance().isType(UserType.VOLUNTEER);
        boolean isVictim = HurricaneApplication.getInstance().isType(UserType.VICTIM);
        boolean isAdmin = HurricaneApplication.getInstance().isType(UserType.ADMIN);
        boolean isDispatcher = HurricaneApplication.getInstance().isType(UserType.DISPATCHER);

        // admins and dispatchers get their own tabs in place of Home
        show(hurricanesLink, isAdmin);
        show(alertsLink, isAdmin);
        show(verificationsLink, isAdmin);
        show(sendAlertButton, isAdmin && page != Page.ALERTS);
        show(dispatchLink, isDispatcher);
        show(volunteersLink, isDispatcher);
        show(sheltersLink, !isAdmin);
        if (isAdmin || isDispatcher) {
            show(homeLink, false);
            show(requestsLink, false);
            show(assignmentLink, false);
            show(newRequestButton, false);
            return;
        }

        if (isVolunteer) {
            // volunteers' tabs read Requests, My Assignment, Shelters (victims keep Home, Shelters, My Requests)
            javafx.scene.layout.Pane links = (javafx.scene.layout.Pane) sheltersLink.getParent();
            links.getChildren().removeAll(requestsLink, assignmentLink);
            int at = links.getChildren().indexOf(sheltersLink);
            links.getChildren().addAll(at, java.util.List.of(requestsLink, assignmentLink));
        }

        if(isVolunteer) {
            show(homeLink, false);
            show(requestsLink, true);
            requestsLink.setText("Requests");
            show(assignmentLink, true);
            show(newRequestButton, false);
        } else {
            show(homeLink, true);
            show(requestsLink, isVictim);
            requestsLink.setText("My Requests");
            show(assignmentLink, false);
            show(newRequestButton, isVictim && page != Page.NEW_REQUEST);
        }
    }
    /**
     * Picks the screen a user lands on after signing in, which depends on their account type.
     *
     * @param user the signed in user (null goes back to the landing screen)
     * @return the fxml name to pass to App.setRoot
     */
    static String homePage(User user) {
        if (user == null || user.getType() == null) {
            return "landing";
        }
        switch (user.getType()) {
            case VOLUNTEER:
                return "openrequests";
            case DISPATCHER:
                return "dispatcher-home";
            case SHELTER_WORKER:
                return "shelterworker-home";
            case ADMIN:
                return "admin-home";
            default:
                return "home";
        }
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /**
     * Shows the logged in user's initials and name. Called again after the
     * user edits their name in Account Settings.
     */
    public void showUser() {
        User user = HurricaneApplication.getInstance().getCurrentUser();
        if (user != null) {
            initialsLabel.setText(initials(user));
            nameLabel.setText(user.getFirstName() + " " + user.getLastName());
        }
    }

    private static void setActive(Button link, boolean active) {
        link.getStyleClass().remove("active");
        if (active) {
            link.getStyleClass().add("active");
        }
    }

    @FXML
    private void goHome() throws IOException {
        App.setRoot(homePage(HurricaneApplication.getInstance().getCurrentUser()));
    }

    @FXML
    private void goRequests() throws IOException {
        if (HurricaneApplication.getInstance().isType(UserType.VOLUNTEER)) {
            App.setRoot("openrequests");
        } else {
            App.setRoot("myrequests");
        }
    }

    /**
     * Opens the shelter map and routes the user from home to the closest shelter.
     * Loads map.fxml here (not through App.setRoot) so we can reach its MapController.
     */
    @FXML
    private void goShelters() throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("map.fxml"));
        Parent root = loader.load();
        MapController map = loader.getController();
        // map.fxml includes nav.fxml with fx:id="nav", so its controller is in the namespace
        NavController nav = (NavController) loader.getNamespace().get("navController");
        if (nav != null) {
            nav.setActive(Page.SHELTERS);
        }
        homeLink.getScene().setRoot(root);

        User user = HurricaneApplication.getInstance().getCurrentUser();
        ArrayList<Shelter> shelters = HurricaneApplication.getInstance().getShelters();
        ArrayList<Address> addresses = new ArrayList<Address>();
        for (Shelter shelter : shelters) {
            if (shelter.getAddress() != null) {
                addresses.add(shelter.getAddress());
            }
        }
        if (addresses.isEmpty()) {
            return;
        }
        Address[] shelterAddresses = addresses.toArray(new Address[0]);
        Address home = user == null ? null : user.getAddress();
        if (home == null) {
            map.showAddressesOnMap(shelterAddresses);
            return;
        }

        // finding the closest shelter calls the map api once per shelter, so keep it off the UI thread
        Task<Address> findClosest = new Task<Address>() {
            @Override
            protected Address call() throws Exception {
                return MapTools.getInstance().findClosestAddress(home, shelterAddresses);
            }
        };
        findClosest.setOnSucceeded(event -> {
            if (findClosest.getValue() != null) {
                map.showRouteOnMap(home, findClosest.getValue());
            } else {
                map.showAddressesOnMap(shelterAddresses);
            }
        });
        findClosest.setOnFailed(event -> {
            findClosest.getException().printStackTrace();
            map.showAddressesOnMap(shelterAddresses);
        });
        Thread thread = new Thread(findClosest);
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void goHurricanes() throws IOException {
        App.setRoot("admin-home");
    }

    @FXML
    private void goAlerts() throws IOException {
        App.setRoot("admin-send-alert");
    }

    @FXML
    private void goVerifications() throws IOException {
        App.setRoot("admin-verification");
    }

    @FXML
    private void goDispatch() throws IOException {
        App.setRoot("dispatcher-home");
    }

    @FXML
    private void goVolunteers() throws IOException {
        App.setRoot("dispatcher-volunteers");
    }

    @FXML
    private void goAssignment() throws IOException {
        App.setRoot("activeassignment");
    }

    @FXML
    private void goNewRequest() throws IOException {
        App.setRoot("newrequest");
    }

    @FXML
    private void goAccount() throws IOException {
        if (HurricaneApplication.getInstance().isType(UserType.VOLUNTEER)) {
            App.setRoot("volunteerprofile");
        } else {
            App.setRoot("account");
        }
        
    }

    /**
     * Finds a storm that isn't over yet.
     *
     * @return the storm, or null if there isn't one
     */
    static Hurricane activeStorm() {
        for (Hurricane hurricane : HurricaneList.getInstance().getHurricaneList().values()) {
            if (hurricane.getStatus() != HurricaneStatus.OVER) {
                return hurricane;
            }
        }
        return null;
    }

    /** A user's initials, e.g. "GC" for Gary Carter. */
    static String initials(User user) {
        return initial(user.getFirstName()) + initial(user.getLastName());
    }

    private static String initial(String name) {
        return name == null || name.isEmpty() ? "" : name.substring(0, 1).toUpperCase();
    }
}
