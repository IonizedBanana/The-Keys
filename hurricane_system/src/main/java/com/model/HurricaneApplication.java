package com.model;

import com.model.location.*;
import com.model.users.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

/**
 * The single entry point the UI uses to reach the model.
 *
 * <p>Controllers and the console driver call this class instead of touching
 * the lists, DataReader, DataWriter, MapTools, or the user classes directly,
 * so the UI never needs to know how anything is stored or looked up. Methods
 * return results instead of printing, and the UI decides what to show.</p>
 *
 * <p>Distances and directions come from the map api, so the MAP_API_KEY
 * environment variable has to be set (see .env).</p>
 *
 * TODO the rest of the UML methods that the scenarios don't use (newHurricane, newAlert, editUser, etc.)
 *
 * @author SynthwaveFox
 */
public class HurricaneApplication {

    /** How close a request has to be, in miles, to count as nearby. */
    private static final int NEARBY_MILES = 5;

    /** How close a storm has to be, in miles, to count as affecting someone (same as Alert). */
    private static final int AFFECTED_MILES = 25;

    /** The one shared instance. */
    private static HurricaneApplication app;

    /** Whoever is logged in, or null. */
    private User currentUser;

    /** Miles from the current user to each request, so the map api isn't asked twice. */
    private HashMap<UUID, Double> requestDistances;

    /** Private so the only instance comes from {@link #getInstance()}. */
    private HurricaneApplication() {
        // load everything up front so a bad file shows up at startup, not mid-scenario
        UserList.getInstance();
        ShelterList.getInstance();
        RequestList.getInstance();
        HurricaneList.getInstance();
        requestDistances = new HashMap<UUID, Double>();
    }

    /**
     * Returns the shared instance, creating it the first time.
     *
     * @return the application
     */
    public static HurricaneApplication getInstance() {
        if (app == null) {
            app = new HurricaneApplication();
        }
        return app;
    }

    // ---------------------------------------------------------------- accounts

    /**
     * Logs a user in.
     *
     * <p>Returns boolean instead of User (like the UML) so the login screen
     * can stay as it is. Use {@link #getCurrentUser()} for the user.</p>
     *
     * @param username the username entered
     * @param password the password entered
     * @return true if the username and password match a saved user
     */
    public boolean login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            return false;
        }
        User user = UserList.getInstance().getUser(username);
        if (user == null || !user.isMatch(username, password)) {
            return false;
        }
        setCurrentUser(user);
        return true;
    }

    /**
     * Saves everything and logs the current user out.
     */
    public void logout() {
        saveData();
        setCurrentUser(null);
    }

    /**
     * Gets the logged in user.
     *
     * @return the current user, or null if nobody is logged in
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Reports whether the logged in user is a certain type.
     *
     * @param type the type to check for
     * @return true if someone is logged in and is that type
     */
    public boolean isType(UserType type) {
        return currentUser != null && currentUser.getType() == type;
    }

    /**
     * Creates a new account without an address.
     *
     * <p>Kept for the sign up screen, which doesn't ask for an address yet.
     * Always fails, since a user can't be saved without one.</p>
     *
     * TODO add address fields to the sign up screen and call the other createAccount
     *
     * @param firstName    the user's first name
     * @param lastName     the user's last name
     * @param username     the username to log in with
     * @param emailAddress the user's email address
     * @param password     the password to log in with
     * @return false until the sign up screen sends an address
     */
    public boolean createAccount(String firstName, String lastName, String username,
                                 String emailAddress, String password) {
        return createAccount(firstName, lastName, username, emailAddress, password, null);
    }

    /**
     * Creates a new victim account, saves it, and logs the new user in.
     *
     * <p>New accounts are victims. Volunteers, shelter workers, and the
     * other types are set up separately.</p>
     *
     * @param firstName    the user's first name
     * @param lastName     the user's last name
     * @param username     the username to log in with; must not already be taken
     * @param emailAddress the user's email address
     * @param password     the password to log in with
     * @param address      the user's home address
     * @return true if the account was created and saved
     */
    public boolean createAccount(String firstName, String lastName, String username,
                                 String emailAddress, String password, Address address) {
        return createAccount(UserType.VICTIM, firstName, lastName, username, emailAddress, password,
                address, null, null);
    }

    /**
     * Creates a new account of any type, saves it, and logs the new user in.
     *
     * <p>Admins and dispatchers need a phone number. Shelter workers need the
     * name of the shelter they work at, which must already exist. The other
     * types ignore those two.</p>
     *
     * @param type         the kind of account
     * @param firstName    the user's first name
     * @param lastName     the user's last name
     * @param username     the username to log in with; must not already be taken
     * @param emailAddress the user's email address
     * @param password     the password to log in with
     * @param address      the user's home address
     * @param phoneNumber  a 10 digit phone number (admins and dispatchers only)
     * @param shelterName  the shelter they work at (shelter workers only)
     * @return true if the account was created and saved
     */
    public boolean createAccount(UserType type, String firstName, String lastName, String username,
                                 String emailAddress, String password, Address address,
                                 String phoneNumber, String shelterName) {
        if (type == null || isBlank(firstName) || isBlank(lastName) || isBlank(username)
                || isBlank(emailAddress) || isBlank(password) || address == null) {
            return false;
        }
        UserList users = UserList.getInstance();
        username = username.trim().toLowerCase();
        if (users.usernameTaken(username)) {
            return false;
        }

        User user;
        switch (type) {
            case VICTIM -> user = new Victim(firstName, lastName, username, emailAddress, password, address);
            case VOLUNTEER -> user = new Volunteer(firstName, lastName, username, emailAddress, password, address);
            case ADMIN, DISPATCHER -> {
                if (isBlank(phoneNumber)) {
                    return false;
                }
                user = type == UserType.ADMIN
                        ? new Admin(firstName, lastName, username, emailAddress, password, address, phoneNumber)
                        : new Dispatcher(firstName, lastName, username, emailAddress, password, address, phoneNumber);
            }
            case SHELTER_WORKER -> {
                // the worker is saved with a copy of their shelter, so it has to be a real one
                Shelter shelter = isBlank(shelterName) ? null : getShelter(shelterName);
                if (shelter == null) {
                    return false;
                }
                // this constructor takes password before email (the shorter ones mix them up)
                user = new ShelterWorker(UUID.randomUUID(), firstName, lastName, username, password,
                        emailAddress, address, new ArrayList<Alert>(), shelter);
            }
            default -> {
                return false;
            }
        }
        // the setters quietly skip bad values (like a phone number of the wrong length), so check what stuck
        // (phone first: Admin.isValid() throws if its phone number never got set)
        if (!hasPhoneIfNeeded(user) || !user.isValid() || !username.equals(user.getUsername())) {
            return false;
        }

        users.addUser(user);
        if (!users.save()) {
            // don't leave an unsaved account in memory that could be logged into
            users.getUserList().remove(username);
            return false;
        }
        setCurrentUser(user);
        return true;
    }

    /**
     * Reports whether a username is free for a new account.
     *
     * @param username the username to check
     * @return true if it isn't blank and nobody has it yet
     */
    public boolean isUsernameAvailable(String username) {
        return !isBlank(username) && !UserList.getInstance().usernameTaken(username.trim().toLowerCase());
    }

    /**
     * Reports whether an admin or dispatcher kept the phone number they were given.
     */
    private static boolean hasPhoneIfNeeded(User user) {
        if (user instanceof Admin) {
            return !isBlank(((Admin) user).getPhoneNumber());
        }
        if (user instanceof Dispatcher) {
            return !isBlank(((Dispatcher) user).getPhoneNumber());
        }
        return true;
    }

    /**
     * Fills in the logged in victim's details.
     *
     * @param age         the victim's age
     * @param sex         the victim's sex
     * @param phoneNumber a number responders can call
     * @param description anything responders should know about the victim
     * @return true if the current user is a victim and the details were saved
     */
    public boolean addInfo(int age, char sex, String phoneNumber, String description) {
        if (!isType(UserType.VICTIM)) {
            return false;
        }
        Victim victim = (Victim) currentUser;
        victim.setAge(age);
        victim.setSex(sex);
        victim.setPhoneNumber(phoneNumber);
        victim.setDescription(description);
        return UserList.getInstance().save();
    }

    /**
     * Adds someone without an account (a family member or a pet) to the
     * logged in victim's party. People count toward the party size; pets don't.
     *
     * @param name        the person's or pet's name
     * @param age         their age
     * @param isPet       true for a pet
     * @param description anything responders should know, like "dog" or "asthma"
     * @return true if they were added
     */
    public boolean addPartyMember(String name, int age, boolean isPet, String description) {
        if (!isType(UserType.VICTIM) || isBlank(name) || age < 0 || age > Byte.MAX_VALUE) {
            return false;
        }
        Victim victim = (Victim) currentUser;
        if (victim.getParty() == null) {
            victim.setParty(new ArrayList<Victim.Person>());
        }
        // Victim recounts the party size itself, leaving out pets
        victim.addPartyMember(victim.new Person(name, (byte) age, isPet, description));
        return UserList.getInstance().save();
    }

    // ---------------------------------------------------------------- requests

    /**
     * Creates a relief request for the logged in victim at their home address.
     *
     * <p>Builds the Request here instead of through Victim.createRequest(),
     * since that constructor leaves the id, status, and type empty.</p>
     *
     * @param severity    how urgent it is, 1 to 5
     * @param type        the kind of help needed
     * @param description what is going on
     * @param medicalNote what medical help is needed, or null/blank if none
     * @return the new request, or null if it couldn't be made
     */
    public Request newRequest(byte severity, ResponseType type, String description, String medicalNote) {
        if (!isType(UserType.VICTIM) || type == null || isBlank(description)
                || severity < 1 || severity > 5 || currentUser.getAddress() == null) {
            return null;
        }
        Victim victim = (Victim) currentUser;
        Request request = new Request(UUID.randomUUID(), victim.getUsername(), severity,
                victim.getAddress(), ResponseStatus.WAITING, type, description,
                isBlank(medicalNote) ? null : medicalNote);
        RequestList.getInstance().addRequest(request);
        victim.getCreatedRequests().add(request);
        if (!saveData()) {
            return null;
        }
        return request;
    }

    /**
     * Gets a request by its id.
     *
     * @param id the request's id
     * @return the request, or null if there isn't one
     */
    public Request getRequest(UUID id) {
        return RequestList.getInstance().getRequest(id);
    }

    /**
     * Gets every request that isn't complete, with requests recommended for the
     * logged in user first, then the most severe.
     *
     * @return the open requests
     */
    public ArrayList<Request> getOpenRequests() {
        ArrayList<Request> open = new ArrayList<Request>();
        for (Request request : RequestList.getInstance().getRequestList().values()) {
            if (request.getStatus() != ResponseStatus.COMPLETE) {
                open.add(request);
            }
        }
        // decide each one once up front, since each check can call the map api
        HashMap<UUID, Boolean> recommended = new HashMap<UUID, Boolean>();
        for (Request request : open) {
            recommended.put(request.getId(), isRecommended(request));
        }
        open.sort((a, b) -> {
            boolean aRecommended = recommended.get(a.getId());
            if (aRecommended != recommended.get(b.getId())) {
                return aRecommended ? -1 : 1;
            }
            return b.getSeverity() - a.getSeverity();
        });
        return open;
    }

    /**
     * Reports whether a request is recommended for the logged in volunteer:
     * it is within {@value #NEARBY_MILES} miles and needs the kind of help
     * they specialize in.
     *
     * @param request the request to check
     * @return true if it is recommended
     */
    public boolean isRecommended(Request request) {
        if (!matchesSpecialty(request)) {
            return false;
        }
        double miles = getDistanceTo(request);
        return miles >= 0 && miles < NEARBY_MILES;
    }

    /**
     * Explains why a request is recommended for the logged in volunteer.
     *
     * @param request the request to explain
     * @return the reason, or null if it isn't recommended
     */
    public String getRecommendationReason(Request request) {
        if (!isRecommended(request)) {
            return null;
        }
        return String.format("It is %.1f miles from you and needs %s help, which is your specialty.",
                getDistanceTo(request), request.getResponderType().ASCII.toLowerCase());
    }

    /**
     * Gets roughly how far a request is from the logged in user, in a straight line.
     *
     * @param request the request
     * @return the distance in miles, or -1 if it couldn't be worked out
     */
    public double getDistanceTo(Request request) {
        if (currentUser == null || currentUser.getAddress() == null
                || request == null || request.getAddress() == null) {
            return -1;
        }
        Double miles = requestDistances.get(request.getId());
        if (miles == null) {
            miles = distanceBetween(currentUser.getAddress(), request.getAddress());
            requestDistances.put(request.getId(), miles);
        }
        return miles;
    }

    /**
     * Gets the user who made a request.
     *
     * @param request the request
     * @return the user, or null if they can't be found
     */
    public User getRequester(Request request) {
        if (request == null) {
            return null;
        }
        return request.getRequesteeUser();
    }

    /**
     * Gets everyone a request is for: whoever made it first, then the people
     * and pets with them.
     *
     * @param request the request
     * @return the whole party, empty if the request wasn't made by a victim
     */
    public ArrayList<Victim.Person> getParty(Request request) {
        if (request == null) {
            return new ArrayList<Victim.Person>();
        }
        User user = request.getRequesteeUser();
        if (user instanceof Victim && ((Victim) user).getParty() != null) {
            return ((Victim) user).getFullParty();
        }
        return new ArrayList<Victim.Person>();
    }

    /**
     * Assigns a request to the logged in volunteer.
     *
     * @param request the request to take
     * @return true if it was assigned
     */
    public boolean assignRequest(Request request) {
        if (!isType(UserType.VOLUNTEER) || request == null
                || request.getStatus() == ResponseStatus.COMPLETE
                || getAssignedVolunteer(request) != null) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        volunteer.setAssignedRequest(request);
        volunteer.setAvailible(false);
        request.updateStatus(ResponseStatus.ASSIGNED);
        return saveData();
    }

    /**
     * Finds the volunteer handling a request, so other volunteers can see it's taken.
     *
     * @param request the request
     * @return the volunteer, or null if nobody has it
     */
    public Volunteer getAssignedVolunteer(Request request) {
        for (User user : UserList.getInstance().getUserList().values()) {
            if (user instanceof Volunteer) {
                Request assigned = ((Volunteer) user).getAssignedRequest();
                if (assigned != null && assigned.getId().equals(request.getId())) {
                    return (Volunteer) user;
                }
            }
        }
        return null;
    }

    /**
     * Marks a request complete, if the logged in user's role is allowed to.
     *
     * <p>The user classes decide who may do this and explain when they can't
     * (volunteers can't). Shelter workers and dispatchers can.</p>
     *
     * @param request the request to finish
     * @return true if the request is now complete
     */
    public boolean finishRequest(Request request) {
        if (currentUser == null || request == null) {
            return false;
        }
        switch (currentUser.getType()) {
            case VOLUNTEER -> ((Volunteer) currentUser).finishRequest(request);
            case SHELTER_WORKER -> ((ShelterWorker) currentUser).finishRequest(request);
            case DISPATCHER -> ((Dispatcher) currentUser).finishRequest(request);
            default -> {
                return false;
            }
        }
        if (request.getStatus() != ResponseStatus.COMPLETE) {
            return false;
        }
        Volunteer volunteer = getAssignedVolunteer(request);
        if (volunteer != null) {
            volunteer.setAssignedRequest(null);
            volunteer.setAvailible(true);
        }
        return saveData();
    }

    /**
     * Writes a printable .txt summary of a trip for the logged in responder.
     *
     * @param request  the request being responded to
     * @param shelter  the shelter the party is going to
     * @param fileName the file to write
     * @return true if the file was written
     */
    public boolean exportTripInfo(Request request, Shelter shelter, String fileName) {
        if (currentUser == null || request == null) {
            return false;
        }
        return request.exportToTxt(fileName, currentUser, shelter);
    }

    // ---------------------------------------------------------------- maps

    /**
     * Gets turn by turn driving directions.
     *
     * @param from where the trip starts
     * @param to   where the trip ends
     * @return one direction per step, or null if the map api couldn't route it
     */
    public String[] getDirections(Address from, Address to) {
        if (from == null || to == null) {
            return null;
        }
        try {
            return MapTools.getInstance().getDrivingDirections(from, to);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- shelters

    /**
     * Gets every shelter.
     *
     * @return the shelters
     */
    public ArrayList<Shelter> getShelters() {
        return new ArrayList<Shelter>(ShelterList.getInstance().getShelterList().values());
    }

    /**
     * Gets a shelter by name.
     *
     * @param name the shelter's name
     * @return the shelter, or null if there isn't one
     */
    public Shelter getShelter(String name) {
        return ShelterList.getInstance().getShelter(name);
    }

    /**
     * Works out what a shelter needs to offer for a request's party: pet
     * friendly if anyone in it is a pet, and medical staff if the request has
     * a medical note.
     *
     * @param request the request
     * @return the accomodations needed, empty if none
     */
    public ArrayList<Accomodation> getShelterNeeds(Request request) {
        ArrayList<Accomodation> needs = new ArrayList<Accomodation>();
        if (request == null) {
            return needs;
        }
        for (Victim.Person person : getParty(request)) {
            if (person.isPet()) {
                needs.add(Accomodation.PET_FRIENDLY);
                break;
            }
        }
        if (!isBlank(request.getMedicalNote())) {
            needs.add(Accomodation.MEDICAL_STAFF);
        }
        return needs;
    }

    /**
     * Finds the shelters with room for a request's whole party that offer
     * everything the party needs (see {@link #getShelterNeeds}), nearest first
     * in a straight line.
     *
     * @param request the request the party belongs to
     * @return the shelters that fit
     */
    public ArrayList<Shelter> findShelters(Request request) {
        ArrayList<Shelter> matches = new ArrayList<Shelter>();
        if (request == null || request.getAddress() == null) {
            return matches;
        }
        int partySize = getPartySize(request);
        ArrayList<Accomodation> needs = getShelterNeeds(request);
        HashMap<UUID, Double> miles = new HashMap<UUID, Double>();
        for (Shelter shelter : getShelters()) {
            if (shelter.availableSpace() >= partySize && shelter.getAccomodations() != null
                    && shelter.getAccomodations().containsAll(needs)) {
                matches.add(shelter);
                miles.put(shelter.getId(), distanceBetween(request.getAddress(), shelter.getAddress()));
            }
        }
        // unknown distances (-1) go last
        matches.sort((a, b) -> Double.compare(sortableMiles(miles.get(a.getId())),
                sortableMiles(miles.get(b.getId()))));
        return matches;
    }

    /**
     * Finds the shelter with room for a request's whole party that is the
     * shortest drive from the pickup address.
     *
     * @param request the request the party belongs to
     * @return the closest shelter, or null if none fit or the map api failed
     */
    public Shelter findClosestShelter(Request request) {
        ArrayList<Shelter> matches = findShelters(request);
        if (matches.isEmpty()) {
            return null;
        }
        Address[] addresses = new Address[matches.size()];
        for (int i = 0; i < matches.size(); i++) {
            addresses[i] = matches.get(i).getAddress();
        }
        try {
            Address closest = MapTools.getInstance().findClosestAddress(request.getAddress(), addresses);
            for (Shelter shelter : matches) {
                if (shelter.getAddress() == closest) {
                    return shelter;
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    /**
     * Gets the shelter the logged in shelter worker runs.
     *
     * <p>Looks the shelter up in ShelterList so changes land on the copy that
     * gets saved, not the separate copy loaded with the worker.</p>
     *
     * @return the shelter, or null if the current user isn't a shelter worker
     */
    public Shelter getMyShelter() {
        if (!isType(UserType.SHELTER_WORKER)) {
            return null;
        }
        Shelter own = ((ShelterWorker) currentUser).getShelter();
        return own == null ? null : getShelter(own.getName());
    }

    /**
     * Checks a request's party into the logged in shelter worker's shelter:
     * the people are added to its occupants and count toward occupancy, and
     * pets are recorded separately.
     *
     * @param request the request whose party arrived
     * @return true if they were checked in
     */
    public boolean checkIn(Request request) {
        Shelter shelter = getMyShelter();
        if (shelter == null || request == null) {
            return false;
        }
        int partySize = getPartySize(request);
        if (shelter.availableSpace() < partySize) {
            return false;
        }
        Victim requestee = (Victim)request.getRequesteeUser();
        shelter.registerArrival(requestee.new Party(requestee));
        return saveData();
    }

    // ---------------------------------------------------------------- hurricanes

    /**
     * Gets a hurricane by name.
     *
     * @param name the hurricane's name
     * @return the hurricane, or null if there isn't one
     */
    public Hurricane getHurricane(String name) {
        return HurricaneList.getInstance().getHurricane(name);
    }

    /**
     * Reports whether a storm that isn't over is at, has hit, or will reach
     * somewhere within {@value #AFFECTED_MILES} miles of the logged in user.
     *
     * @return true if the current user is affected
     */
    public boolean isAffected() {
        if (currentUser == null || currentUser.getAddress() == null) {
            return false;
        }
        Address home = currentUser.getAddress();
        for (Hurricane hurricane : HurricaneList.getInstance().getHurricaneList().values()) {
            if (hurricane.getStatus() == HurricaneStatus.OVER) {
                continue;
            }
            ArrayList<Address> places = new ArrayList<Address>(hurricane.getImpactArea());
            places.addAll(hurricane.getPredictedPath());
            places.add(hurricane.getCurrentAddress());
            for (Address place : places) {
                double miles = distanceBetween(home, place);
                if (miles >= 0 && miles < AFFECTED_MILES) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Gets every hurricane: storms that aren't over first, then by category.
     *
     * @return the hurricanes
     */
    public ArrayList<Hurricane> getHurricanes() {
        ArrayList<Hurricane> storms = new ArrayList<Hurricane>(HurricaneList.getInstance().getHurricaneList().values());
        storms.sort((a, b) -> {
            boolean aOver = a.getStatus() == HurricaneStatus.OVER;
            if (aOver != (b.getStatus() == HurricaneStatus.OVER)) {
                return aOver ? 1 : -1;
            }
            return b.getCategory() - a.getCategory();
        });
        return storms;
    }

    /**
     * Saves a new or edited hurricane. HurricaneList files storms by name, so
     * a renamed storm is re-filed under its new name.
     *
     * @param hurricane the storm
     * @param oldName   its name before editing, or null for a new storm
     * @return true if saved; false if not an admin, the storm isn't valid,
     *         another storm already has the name, or saving failed
     */
    public boolean saveHurricane(Hurricane hurricane, String oldName) {
        if (!isType(UserType.ADMIN) || hurricane == null || !hurricane.isValid()) {
            return false;
        }
        HashMap<String, Hurricane> storms = HurricaneList.getInstance().getHurricaneList();
        Hurricane sameName = storms.get(hurricane.getName());
        if (sameName != null && sameName != hurricane) {
            return false;
        }
        if (oldName != null && !oldName.equals(hurricane.getName())) {
            storms.remove(oldName);
        }
        storms.put(hurricane.getName(), hurricane);
        return HurricaneList.getInstance().save();
    }

    /**
     * Counts users whose home is in one of the given places (same city and
     * state). This is what alerts and the admin screens use for "about N users";
     * it doesn't call the map api, so it works offline.
     *
     * @param places the cities to check
     * @return how many users live in them
     */
    public int countUsersIn(ArrayList<Address> places) {
        int count = 0;
        for (User user : UserList.getInstance().getUserList().values()) {
            if (user != null && livesIn(user, places)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Counts users who live where a storm that isn't over is, has been, or is headed.
     *
     * @return how many users are in affected areas
     */
    public int countUsersAffected() {
        ArrayList<Address> places = new ArrayList<Address>();
        for (Hurricane storm : HurricaneList.getInstance().getHurricaneList().values()) {
            if (storm.getStatus() != HurricaneStatus.OVER) {
                places.addAll(stormPlaces(storm));
            }
        }
        return countUsersIn(places);
    }

    /**
     * Every place a storm touches: where it is, where it's been, and where it's going.
     *
     * @param storm the storm
     * @return its places, without nulls
     */
    public ArrayList<Address> stormPlaces(Hurricane storm) {
        ArrayList<Address> places = new ArrayList<Address>();
        if (storm.getCurrentAddress() != null) {
            places.add(storm.getCurrentAddress());
        }
        places.addAll(storm.getPredictedPath());
        places.addAll(storm.getImpactArea());
        return places;
    }

    /**
     * Sends an alert from the logged in admin to everyone who lives in one of
     * the affected places, and saves it.
     *
     * <p>Admin.sendAlert filters with the map api, which throws when there's no
     * api key, so this matches users by city and state instead.</p>
     *
     * @param places  the affected cities
     * @param message the alert text; its first line is shown as the title
     * @return how many users got it, or -1 if it couldn't be sent
     */
    public int sendAlert(ArrayList<Address> places, String message) {
        if (!isType(UserType.ADMIN) || places == null || places.isEmpty() || isBlank(message)) {
            return -1;
        }
        Alert alert = new Alert(new ArrayList<Address>(places), message.trim(), currentUser.getUsername(),
                new java.util.Date());
        ArrayList<User> reached = new ArrayList<User>();
        for (User user : UserList.getInstance().getUserList().values()) {
            if (user != null && livesIn(user, places)) {
                deliver(user, alert);
                reached.add(user);
            }
        }
        // the admin keeps a copy, so "Recently sent" works even when nobody lived there
        if (!reached.contains(currentUser)) {
            deliver(currentUser, alert);
        }
        if (!UserList.getInstance().save()) {
            for (User user : UserList.getInstance().getUserList().values()) {
                if (user != null && user.getReceivedAlerts() != null) {
                    user.getReceivedAlerts().remove(alert);
                }
            }
            return -1;
        }
        return reached.size();
    }

    /**
     * Gets the alerts admins have sent, newest first, one per alert (every
     * user who got an alert holds their own copy of it).
     *
     * @return the sent alerts
     */
    public ArrayList<Alert> getSentAlerts() {
        HashMap<String, Alert> unique = new HashMap<String, Alert>();
        for (User user : UserList.getInstance().getUserList().values()) {
            if (user == null || user.getReceivedAlerts() == null) {
                continue;
            }
            for (Alert alert : user.getReceivedAlerts()) {
                User sender = alert.getIssuedBy() == null ? null : UserList.getInstance().getUser(alert.getIssuedBy());
                if (sender instanceof Admin) {
                    unique.putIfAbsent(alertKey(alert), alert);
                }
            }
        }
        ArrayList<Alert> alerts = new ArrayList<Alert>(unique.values());
        alerts.sort((a, b) -> compareNewestFirst(a, b));
        return alerts;
    }

    /**
     * Gets the alerts and messages the logged in user has received, newest first.
     *
     * @return their alerts, empty if none
     */
    public ArrayList<Alert> getMyAlerts() {
        ArrayList<Alert> alerts = new ArrayList<Alert>();
        if (currentUser == null || currentUser.getReceivedAlerts() == null) {
            return alerts;
        }
        alerts.addAll(currentUser.getReceivedAlerts());
        // admins keep a copy of what they sent; that isn't something they "received"
        alerts.removeIf(alert -> currentUser.getUsername().equals(alert.getIssuedBy()));
        alerts.sort((a, b) -> compareNewestFirst(a, b));
        return alerts;
    }

    /**
     * Gets every volunteer, by name.
     *
     * @return the volunteers
     */
    public ArrayList<Volunteer> getVolunteers() {
        ArrayList<Volunteer> volunteers = new ArrayList<Volunteer>();
        for (User user : UserList.getInstance().getUserList().values()) {
            if (user instanceof Volunteer) {
                volunteers.add((Volunteer) user);
            }
        }
        volunteers.sort((a, b) -> (a.getFirstName() + a.getLastName()).compareToIgnoreCase(b.getFirstName() + b.getLastName()));
        return volunteers;
    }

    /**
     * Verifies a volunteer's credential, for the logged in admin.
     *
     * @param credential the credential
     * @return true if it was verified and saved
     */
    public boolean verifyCredential(Credential credential) {
        if (!isType(UserType.ADMIN) || credential == null) {
            return false;
        }
        ((Admin) currentUser).verifyCredential(credential);
        if (!UserList.getInstance().save()) {
            credential.setVerified(false);
            return false;
        }
        return true;
    }

    /**
     * Rejects a volunteer's credential, for the logged in admin. It's removed,
     * so the volunteer can submit a corrected one.
     *
     * @param volunteer  whose credential it is
     * @param credential the credential
     * @return true if it was removed and saved
     */
    public boolean rejectCredential(Volunteer volunteer, Credential credential) {
        if (!isType(UserType.ADMIN) || volunteer == null || volunteer.getCredentials() == null) {
            return false;
        }
        int index = volunteer.getCredentials().indexOf(credential);
        if (index < 0) {
            return false;
        }
        volunteer.getCredentials().remove(index);
        if (!UserList.getInstance().save()) {
            volunteer.getCredentials().add(index, credential);
            return false;
        }
        return true;
    }

    /**
     * Marks a volunteer's identity as checked, for the logged in admin.
     *
     * @param volunteer the volunteer
     * @return true if it was saved
     */
    public boolean verifyIdentity(Volunteer volunteer) {
        if (!isType(UserType.ADMIN) || volunteer == null) {
            return false;
        }
        volunteer.setIdentityVerified(true);
        if (!UserList.getInstance().save()) {
            volunteer.setIdentityVerified(false);
            return false;
        }
        return true;
    }

    /**
     * Assigns a volunteer to a request, for the logged in dispatcher, and lets
     * the volunteer and the person who asked know.
     *
     * <p>Doesn't use Dispatcher.respondToRequest, since its notifications are
     * filtered through the map api, which throws without an api key.</p>
     *
     * @param request   the request
     * @param volunteer an available volunteer who isn't already on a request
     * @return true if assigned and saved
     */
    public boolean dispatchVolunteer(Request request, Volunteer volunteer) {
        if (!isType(UserType.DISPATCHER) || request == null || volunteer == null
                || request.getStatus() == ResponseStatus.COMPLETE
                || !volunteer.getIsAvailible() || volunteer.getAssignedRequest() != null
                || getAssignedVolunteer(request) != null) {
            return false;
        }
        ResponseStatus oldStatus = request.getStatus();
        volunteer.setAssignedRequest(request);
        volunteer.setAvailible(false);
        request.updateStatus(ResponseStatus.ASSIGNED);

        String what = firstLine(request.getDescription());
        Alert toVolunteer = message("You've been assigned a request: " + what, volunteer);
        deliver(volunteer, toVolunteer);
        User requester = request.getRequesteeUser();
        Alert toRequester = requester == null ? null
                : message("Help is coming: " + volunteer.getFirstName() + " " + volunteer.getLastName()
                        + " is on your request (" + what + ").", requester);
        if (toRequester != null) {
            deliver(requester, toRequester);
        }

        if (!saveData()) {
            volunteer.setAssignedRequest(null);
            volunteer.setAvailible(true);
            request.updateStatus(oldStatus);
            volunteer.getReceivedAlerts().remove(toVolunteer);
            if (toRequester != null) {
                requester.getReceivedAlerts().remove(toRequester);
            }
            return false;
        }
        return true;
    }

    /**
     * Asks the person who made a request for more information, for the logged
     * in dispatcher. The request moves to "More Info Needed" and the question
     * shows up on their home screen.
     *
     * @param request  the request
     * @param question what to ask
     * @return true if sent and saved; false if the requester has no account
     */
    public boolean requestMoreInfo(Request request, String question) {
        User requester = request == null ? null : request.getRequesteeUser();
        if (!isType(UserType.DISPATCHER) || requester == null || isBlank(question)
                || request.getStatus() == ResponseStatus.COMPLETE) {
            return false;
        }
        ResponseStatus oldStatus = request.getStatus();
        Alert alert = message("A dispatcher has a question about your request (" + firstLine(request.getDescription())
                + "):\n" + question.trim(), requester);
        deliver(requester, alert);
        request.updateStatus(ResponseStatus.MORE_INFO_NEEDED);
        if (!saveData()) {
            requester.getReceivedAlerts().remove(alert);
            request.updateStatus(oldStatus);
            return false;
        }
        return true;
    }

    /**
     * Changes a request's status, for the logged in dispatcher. Completing it
     * also frees the volunteer who had it.
     *
     * @param request the request
     * @param status  the new status
     * @return true if changed and saved
     */
    public boolean updateRequestStatus(Request request, ResponseStatus status) {
        if (!isType(UserType.DISPATCHER) || request == null || status == null) {
            return false;
        }
        if (status == ResponseStatus.COMPLETE) {
            return finishRequest(request);
        }
        ResponseStatus oldStatus = request.getStatus();
        ((Dispatcher) currentUser).updateRequest(request, status);
        if (!saveData()) {
            request.updateStatus(oldStatus);
            return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- volunteers

    /**
     * Gets the logged in volunteer's current request.
     *
     * <p>A volunteer loaded from user.json holds its own copy of the request, so
     * this looks up the live one in the request list (the one status changes
     * should go to). If that request has been completed since, the volunteer is
     * freed for the next one.</p>
     *
     * @return the request, or null if they aren't on one
     */
    public Request getMyAssignment() {
        if (!isType(UserType.VOLUNTEER)) {
            return null;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        Request held = volunteer.getAssignedRequest();
        if (held == null || held.getId() == null) {
            return null;
        }
        Request live = RequestList.getInstance().getRequest(held.getId());
        if (live == null || live.getStatus() == ResponseStatus.COMPLETE) {
            volunteer.setAssignedRequest(null);
            volunteer.setAvailible(true);
            UserList.getInstance().save();
            return null;
        }
        if (live != held) {
            volunteer.setAssignedRequest(live);
        }
        return live;
    }

    /**
     * Explains why the logged in volunteer can't accept a request.
     *
     * @param request the request
     * @return the reason, or null if they can accept it
     */
    public String whyCantAccept(Request request) {
        if (!isType(UserType.VOLUNTEER) || request == null) {
            return "Only volunteers can accept requests.";
        }
        if (request.getStatus() == ResponseStatus.COMPLETE) {
            return "This request is already complete.";
        }
        Volunteer taker = getAssignedVolunteer(request);
        if (taker == currentUser) {
            return "You're already on this request.";
        }
        if (taker != null) {
            return taker.getFirstName() + " " + initial(taker.getLastName()) + " is already on this request.";
        }
        if (getMyAssignment() != null) {
            return "Finish or release your current request first.";
        }
        if (!((Volunteer) currentUser).getIsAvailible()) {
            return "Turn on Available to accept requests.";
        }
        return null;
    }

    /**
     * Accepts a request for the logged in volunteer, and tells the person who
     * asked that help is coming.
     *
     * @param request the request
     * @return true if accepted and saved
     */
    public boolean acceptRequest(Request request) {
        if (whyCantAccept(request) != null) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        ResponseStatus oldStatus = request.getStatus();
        volunteer.setAssignedRequest(request);
        volunteer.setAvailible(false);
        request.updateStatus(ResponseStatus.ASSIGNED);
        User requester = request.getRequesteeUser();
        Alert toRequester = requester == null ? null
                : message("Help is coming: " + volunteer.getFirstName() + " " + volunteer.getLastName()
                        + " accepted your request (" + firstLine(request.getDescription()) + ").", requester);
        if (toRequester != null) {
            deliver(requester, toRequester);
        }
        if (!saveData()) {
            volunteer.setAssignedRequest(null);
            volunteer.setAvailible(true);
            request.updateStatus(oldStatus);
            if (toRequester != null) {
                requester.getReceivedAlerts().remove(toRequester);
            }
            return false;
        }
        return true;
    }

    /**
     * Hands the logged in volunteer's request back, for when they can't make
     * it. The request goes back to waiting for someone else.
     *
     * @return true if released and saved
     */
    public boolean releaseRequest() {
        Request request = getMyAssignment();
        if (request == null) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        ResponseStatus oldStatus = request.getStatus();
        volunteer.setAssignedRequest(null);
        volunteer.setAvailible(true);
        request.updateStatus(ResponseStatus.WAITING);
        if (!saveData()) {
            volunteer.setAssignedRequest(request);
            volunteer.setAvailible(false);
            request.updateStatus(oldStatus);
            return false;
        }
        return true;
    }

    /**
     * Changes the status of the logged in volunteer's request. Volunteers
     * can't complete requests; a dispatcher does that.
     *
     * @param status assigned, in progress or more info needed
     * @return true if changed and saved
     */
    public boolean updateMyAssignmentStatus(ResponseStatus status) {
        Request request = getMyAssignment();
        if (request == null || status == null || status == ResponseStatus.COMPLETE || status == ResponseStatus.WAITING) {
            return false;
        }
        ResponseStatus oldStatus = request.getStatus();
        ((Volunteer) currentUser).updateRequest(request, status);
        if (!saveData()) {
            request.updateStatus(oldStatus);
            return false;
        }
        return true;
    }

    /**
     * Turns the logged in volunteer's availability on or off, and saves it.
     *
     * @param available true if they can take requests
     * @return true if saved
     */
    public boolean setAvailable(boolean available) {
        if (!isType(UserType.VOLUNTEER)) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        boolean old = volunteer.getIsAvailible();
        volunteer.setAvailible(available);
        if (!UserList.getInstance().save()) {
            volunteer.setAvailible(old);
            return false;
        }
        return true;
    }

    /**
     * Sets the kinds of help the logged in volunteer can give, and saves it.
     *
     * @param fields their fields of expertise
     * @return true if saved
     */
    public boolean setExpertise(ArrayList<ResponseType> fields) {
        if (!isType(UserType.VOLUNTEER) || fields == null) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        ArrayList<ResponseType> old = new ArrayList<ResponseType>(volunteer.getFieldsOfExpertise());
        volunteer.getFieldsOfExpertise().clear();
        volunteer.getFieldsOfExpertise().addAll(fields);
        if (!UserList.getInstance().save()) {
            volunteer.getFieldsOfExpertise().clear();
            volunteer.getFieldsOfExpertise().addAll(old);
            return false;
        }
        return true;
    }

    /**
     * Submits a credential for the logged in volunteer. It counts once an
     * admin verifies it.
     *
     * @param type       what it is, like "CPR / First Aid"
     * @param issuer     who issued it
     * @param expiration when it expires
     * @return true if saved
     */
    public boolean submitCredential(String type, String issuer, java.util.Date expiration) {
        if (!isType(UserType.VOLUNTEER) || isBlank(type) || isBlank(issuer) || expiration == null) {
            return false;
        }
        Volunteer volunteer = (Volunteer) currentUser;
        if (volunteer.getCredentials() == null) {
            volunteer.setCredentials(new ArrayList<Credential>());
        }
        Credential credential = new Credential(type.trim(), issuer.trim(), expiration, false);
        volunteer.getCredentials().add(credential);
        if (!UserList.getInstance().save()) {
            volunteer.getCredentials().remove(credential);
            return false;
        }
        return true;
    }

    private static String initial(String name) {
        return isBlank(name) ? "" : name.substring(0, 1).toUpperCase() + ".";
    }

    /** Reports whether a user's home is in one of the places (same city and state). */
    private static boolean livesIn(User user, ArrayList<Address> places) {
        Address home = user.getAddress();
        if (home == null || home.getCity() == null || home.getState() == null) {
            return false;
        }
        for (Address place : places) {
            if (place != null && home.getCity().trim().equalsIgnoreCase(String.valueOf(place.getCity()).trim())
                    && home.getState().trim().equalsIgnoreCase(String.valueOf(place.getState()).trim())) {
                return true;
            }
        }
        return false;
    }

    /** Adds an alert to a user's inbox, starting one if they don't have one yet. */
    private static void deliver(User user, Alert alert) {
        if (user.getReceivedAlerts() == null) {
            user.setReceivedAlerts(new ArrayList<Alert>());
        }
        user.getReceivedAlerts().add(alert);
    }

    /** A message from the logged in user to one person, as an alert at their home. */
    private Alert message(String text, User to) {
        ArrayList<Address> where = new ArrayList<Address>();
        if (to.getAddress() != null) {
            where.add(to.getAddress());
        }
        return new Alert(where, text, currentUser.getUsername(), new java.util.Date());
    }

    private static String alertKey(Alert alert) {
        return alert.getIssuedBy() + "|" + alert.getDescription() + "|"
                + (alert.getTimestamp() == null ? "" : alert.getTimestamp().getTime() / 1000);
    }

    private static int compareNewestFirst(Alert a, Alert b) {
        long aTime = a.getTimestamp() == null ? 0 : a.getTimestamp().getTime();
        long bTime = b.getTimestamp() == null ? 0 : b.getTimestamp().getTime();
        return Long.compare(bTime, aTime);
    }

    private static String firstLine(String text) {
        return isBlank(text) ? "your request" : text.strip().split("\n", 2)[0];
    }

    // ---------------------------------------------------------------- saving

    /**
     * Saves users, requests, shelters, and hurricanes.
     *
     * @return true if everything saved
     */
    public boolean saveData() {
        boolean saved = UserList.getInstance().save();
        saved = RequestList.getInstance().save() && saved;
        saved = ShelterList.getInstance().save() && saved;
        saved = HurricaneList.getInstance().save() && saved;
        return saved;
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Switches the logged in user, forgetting distances worked out for the last one.
     */
    private void setCurrentUser(User user) {
        currentUser = user;
        requestDistances.clear();
    }

    /**
     * Reports whether a request needs the kind of help the logged in volunteer specializes in.
     */
    private boolean matchesSpecialty(Request request) {
        return isType(UserType.VOLUNTEER) && request != null
                && ((Volunteer) currentUser).getFieldsOfExpertise().contains(request.getResponderType());
    }

    /**
     * Gets the straight line distance between two addresses, or -1 if the map api can't place them.
     */
    private static double distanceBetween(Address from, Address to) {
        if (from == null || to == null) {
            return -1;
        }
        try {
            return from.getDistanceTo(to);
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Puts unknown distances after every known one when sorting.
     */
    private static double sortableMiles(Double miles) {
        return (miles == null || miles < 0) ? Double.MAX_VALUE : miles;
    }

    /**
     * Gets how many people a request is for, from the victim who made it.
     */
    private static int getPartySize(Request request) {
        User user = request.getRequesteeUser();
        return (user instanceof Victim) ? ((Victim) user).getPartySize() : 1;
    }

    /**
     * Reports whether text is missing or only whitespace.
     *
     * @param text the text to check
     * @return true if the text is null or blank
     */
    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
