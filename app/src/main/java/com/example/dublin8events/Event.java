
package com.example.dublin8events;

public class Event {

    private String eventId;
    private String title;
    private String description;
    private String category;
    private String organization;
    private String startDate;
    private String endDate;
    private String recurrence;
    private String venueName;
    private String address;
    private double latitude;
    private double longitude;
    private int capacity;
    private boolean free;

    // Empty constructor required by Firestore
    public Event() {
    }

    public String getEventId() {
        return eventId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public String getOrganization() {
        return organization;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public String getRecurrence() {
        return recurrence;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isFree() {
        return free;
    }
}
