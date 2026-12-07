package com.controllers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.model.*;
import com.model.location.Address;
import com.model.location.Coordinates;
import com.model.location.MapTools;
import com.model.users.User;
import com.model.users.Victim;
import com.model.users.Volunteer;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import java.io.File;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.layout.VBox;
/**
 * 
 * ActiveAssignmentController the controller for the current active assignment screen of the volunteer user type
 * @author LoganH627
 */
public class ActiveAssignmentController {
    public static Request activeRequest;
    @FXML private Label titleLabel, statusBadge, metaLabel;
    @FXML private Label requestByLabel, addressLabel,situationLabel, medicalNoteLabel;
    @FXML private Label bestShelterName, bestShelterMeta, bestShelterNeeds, otherFitsLabel, directionsHeaderLabel;
    @FXML private Button callButton;
    @FXML private ToggleButton statusAssigned, statusInProgress, statusMoreInfo;
    @FXML private NavController navController;
    @FXML private VBox partyListVBox, directionsStepsVBox;

    private ToggleGroup statusGroup;
    private User requesteeUser;
    private Shelter selectedShelter;
    /**
     * sets up the screens when they are opening
     */
    @FXML
    public void initialize() {
        if(navController != null) {
            navController.setActive(NavController.Page.ASSIGNMENT);
        }
        if (activeRequest == null) {
            User current = HurricaneApplication.getInstance().getCurrentUser();
            if (current instanceof Volunteer && ((Volunteer) current).getAssignedRequest() != null) {
                activeRequest = ((Volunteer) current).getAssignedRequest();
            }
        }
        if (activeRequest == null) return;
        requesteeUser = activeRequest.getRequesteeUser();
        String fullName = (requesteeUser != null) ? requesteeUser.getFirstName() + " " + requesteeUser.getLastName() : 
        activeRequest.getRequestee();
        titleLabel.setText(activeRequest.getDescription());
        statusBadge.setText(activeRequest.getStatus().toString());
        String shortId = "#" + activeRequest.getId().toString().substring(0, 6).toUpperCase();
        metaLabel.setText(shortId + " . Urgency " + activeRequest.getSeverity() + "/5");
        requestByLabel.setText(fullName);
        addressLabel.setText(activeRequest.getAddress() != null ? activeRequest.getAddress().toString() : "");
        situationLabel.setText(activeRequest.getDescription());
        medicalNoteLabel.setText(activeRequest.getMedicalNote() != null ? activeRequest.getMedicalNote() : "None");

        String firstName = fullName.split(" ")[0];
        callButton.setText("Call " + firstName);
        populatePartyList();
        statusGroup = new ToggleGroup();
        statusAssigned.setToggleGroup(statusGroup);
        statusInProgress.setToggleGroup(statusGroup);
        statusMoreInfo.setToggleGroup(statusGroup);
        if (activeRequest.getStatus() == ResponseStatus.ASSIGNED) {
            statusAssigned.setSelected(true);
        } else if (activeRequest.getStatus() == ResponseStatus.IN_PROGRESS) {
            statusInProgress.setSelected(true);
        } else {
            statusMoreInfo.setSelected(true);
        }
        statusGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                String text = ((ToggleButton) newVal).getText();
                if (text.equalsIgnoreCase("Assigned")) {
                    activeRequest.setStatus(ResponseStatus.ASSIGNED);
                } else if (text.equalsIgnoreCase("In progress")) {
                    activeRequest.setStatus(ResponseStatus.IN_PROGRESS);
                } else {
                    activeRequest.setStatus(ResponseStatus.MORE_INFO_NEEDED);
                }
                statusBadge.setText(activeRequest.getStatus().toString());
                RequestList.getInstance().save();
            }
        });
        loadBestShelterAndDirections();
    }
    /**
     * makes and adds all party members to a list
     */
    private void populatePartyList() {
        if (partyListVBox == null) return;
        partyListVBox.getChildren().clear();
        if (requesteeUser instanceof Victim) {
            ArrayList<Victim.Person> fullParty = ((Victim) requesteeUser).getFullParty();
            if (fullParty != null && !fullParty.isEmpty()) {
                for (Victim.Person person : fullParty) {
                    String tag = person.isPet() ? "Pet" : "Person";
                    String desc = (person.getDescription() != null && !person.getDescription().isBlank()) ? " . " + person.getDescription() : "";
                    Label row = new Label(person.getName() + " . " + person.getAge() + " . " + tag + desc);
                    row.setWrapText(true);
                    partyListVBox.getChildren().add(row);
                }
                return;
            }
        }
        String fallbackName = (requesteeUser != null) ? requesteeUser.getFirstName() + " " + requesteeUser.getLastName() : 
            activeRequest.getRequestee();
        partyListVBox.getChildren().add(new Label(fallbackName + " . Party of 1"));
    }
    /**
     * looks through the shelters and finds the best of based on accomadations and distance then finds the directions to the shelter 
     * from the request location
     */
    private void loadBestShelterAndDirections() {
        List<Shelter> shelters = new ArrayList<>(ShelterList.getInstance().getShelterList().values());
        if (shelters.isEmpty()) {
            bestShelterName.setText("No shelters available");
            return;
        }
        boolean needsPets = false;
        int totalPartySize = 1;
        if (requesteeUser instanceof Victim) {
            ArrayList<Victim.Person> fullParty = ((Victim) requesteeUser).getFullParty();
            if (fullParty != null && !fullParty.isEmpty()) {
                totalPartySize = fullParty.size();
                for (Victim.Person person : fullParty) {
                    if (person.isPet()) needsPets = true;
                }
            }
        }
        boolean needsMedical = (activeRequest.getResponderType() == ResponseType.MEDICAL) || (activeRequest.getMedicalNote() != null && 
            !activeRequest.getMedicalNote().isBlank() && !activeRequest.getMedicalNote().equalsIgnoreCase("None"));
        final boolean reqPets = needsPets;
        final boolean reqMedical = needsMedical;
        final int partyCount = totalPartySize;
        Address pickup = activeRequest.getAddress();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                Map<Shelter, Double> distMap = new HashMap<>();
                Coordinates pickupCoords = null;
                if (pickup != null) {
                    try {
                        pickupCoords = MapTools.getInstance().getCoordinates(pickup);
                    } catch (Exception e) {
                        System.err.println("Could not locate pickup address: " + e.getMessage());
                    }
                }
                List<Shelter> matching = new ArrayList<>();
                for (Shelter shelter : shelters) {
                    ArrayList<Accomodation> acc = shelter.getAccomodations();
                    boolean hasPets = acc != null && acc.contains(Accomodation.PET_FRIENDLY);
                    boolean hasMed = acc != null && acc.contains(Accomodation.MEDICAL_STAFF);
                    boolean hasSpace = shelter.availableSpace() >= partyCount;
                    if ((!reqPets || hasPets) && (!reqMedical || hasMed) && hasSpace) {
                        matching.add(shelter);
                    }
                    if (pickupCoords != null && shelter.getAddress() != null) {
                        try {
                            Coordinates sCoords = MapTools.getInstance().getCoordinates(shelter.getAddress());
                            distMap.put(shelter, calculateMiles(pickupCoords, sCoords));
                        } catch (Exception ignored) {}
                    }
                }
                if (matching.isEmpty()) matching.addAll(shelters);
                matching.sort(Comparator.comparingDouble(shelter -> distMap.getOrDefault(shelter, Double.MAX_VALUE)));
                Shelter best = matching.get(0);
                String[] directions = null;
                if (pickup != null && best.getAddress() != null) {
                    try {
                        directions = MapTools.getInstance().getDrivingDirections(pickup, best.getAddress());
                    } catch (Exception ignored) {}
                }
                final String[] finalDirections = directions;
                Platform.runLater(() -> updateShelterUI(best, matching, distMap, reqPets, reqMedical, finalDirections));
                return null;
            }
        };

        task.setOnFailed(e -> {
            String reason = (task.getException() != null) ? task.getException().getMessage() : "Unknown error";
            bestShelterName.setText("Unable to load shelter");
            bestShelterMeta.setText("Error: " + reason);
            if (directionsStepsVBox != null) {
                directionsStepsVBox.getChildren().clear();
                Label errLabel = new Label("Directions could not be loaded (" + reason + ").");
                errLabel.setWrapText(true);
                errLabel.getStyleClass().add("text-muted");
                directionsStepsVBox.getChildren().add(errLabel);
            }
        });
        
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }
    /**
     * this updates the shelter box in the screen based on the information given about a shelter
     * @param best the shelter that matches the requirements the best
     * @param matching any matching shelter to the requirments 
     * @param distMap a map of distances
     * @param reqPets wither a shelter allows for pets
     * @param reqMedical wither a shelter has medical help
     * @param directions the directions to the shelter
     */
    private void updateShelterUI(Shelter best, List<Shelter> matching, Map<Shelter, Double> distMap, boolean reqPets, 
        boolean reqMedical, String[] directions) {
        
            this.selectedShelter = best;
        bestShelterName.setText(best.getName());
        String distStr = distMap.containsKey(best) ? String.format("%.1f mi . ", distMap.get(best)) : "";
        List<String> tags = new ArrayList<>();
        tags.add(best.availableSpace() + " spaces open");
        if (best.getAccomodations() != null) {
            for (Accomodation a : best.getAccomodations()) {
                tags.add(a.accomodation);
            }
        }
        bestShelterMeta.setText(distStr + String.join(" . ", tags));
        List<String> matchedNeeds = new ArrayList<>();
        if (reqPets) matchedNeeds.add("pet friendly");
        if (reqMedical) matchedNeeds.add("medical staff");
        bestShelterNeeds.setText(matchedNeeds.isEmpty() ? "Matches general shelter capacity." : 
            "Needs: " + String.join(" and ", matchedNeeds) + ".");
        if (matching.size() > 1) {
            List<String> others = new ArrayList<>();
            for (int i = 1; i < Math.min(matching.size(), 3); i++) {
                others.add(matching.get(i).getName());
            }
            otherFitsLabel.setText("Other fits: " + String.join(" . ", others));
        } else {
            otherFitsLabel.setText("");
        }
        if (directionsStepsVBox != null) {
            directionsStepsVBox.getChildren().clear();
            if (directions != null && directions.length > 0) {
                if (directionsHeaderLabel != null && distMap.containsKey(best)) {
                    directionsHeaderLabel.setText(String.format("Directions . %.1f mi", distMap.get(best)));
                }
                for (int i = 0; i < directions.length; i++) {
                    Label step = new Label((i + 1) + ". " + directions[i]);
                    step.setWrapText(true);
                    step.getStyleClass().add("text-secondary");
                    directionsStepsVBox.getChildren().add(step);
                }
            } else {
                Label fallback = new Label("Drive to " + (best.getAddress() != null ? best.getAddress().toString() : best.getName()));
                fallback.setWrapText(true);
                fallback.getStyleClass().add("text-secondary");
                directionsStepsVBox.getChildren().add(fallback);
            }
        }
    }
    /**
     * makes a file to export the directions to a shelter to
     */
    @FXML
    private void handleExportTripSheet() {
        if (activeRequest == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName("TripSheet_" + activeRequest.getId().toString().substring(0, 6) + ".txt");
        File file = chooser.showSaveDialog(titleLabel.getScene().getWindow());
        if (file != null) {
            User responder = HurricaneApplication.getInstance().getCurrentUser();
            activeRequest.exportToTxt(file.getAbsolutePath(), responder, selectedShelter);
        }
    }
    /**
     * this calls the requester based on the victims information
     */
    @FXML
    private void handleCallRequester() {
        if ( activeRequest == null) return;
        String name = (requesteeUser != null) ? requesteeUser.getFirstName() + " " + requesteeUser.getLastName() :
        activeRequest.getRequestee();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Calling requester");
        alert.setHeaderText("Calling " + name);
        alert.setContentText("Connecting call to " + name + "...");
        alert.showAndWait();
    }
    /**
     * 
     * calculates the miles between a volunteers location and a requests location to find the distance
     * @param a the coordinates of a location
     * @param b the coordinates of another location
     * @return the amount of miles inbetween the two locations
     */
    private double calculateMiles(Coordinates a, Coordinates b) {
        double earthRadiusMiles = 3958.8;
        double dLat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double dLon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double lat1 = Math.toRadians(a.getLatitude());
        double lat2 = Math.toRadians(b.getLatitude());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * earthRadiusMiles * Math.asin(Math.sqrt(h));
    }

    
}
