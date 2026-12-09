package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents a named 3D mesh zone inside a venue's .glb floorplan model.
 */
public class VenueHotspot {
    private int id;
    private int venueId;
    private String meshName;
    private String zoneTitle;
    private String zoneType;
    private int capacity;
    private BigDecimal extraHourlyRate;
    private String description;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getVenueId() { return venueId; }
    public void setVenueId(int venueId) { this.venueId = venueId; }

    public String getMeshName() { return meshName; }
    public void setMeshName(String meshName) { this.meshName = meshName; }

    public String getZoneTitle() { return zoneTitle; }
    public void setZoneTitle(String zoneTitle) { this.zoneTitle = zoneTitle; }

    public String getZoneType() { return zoneType; }
    public void setZoneType(String zoneType) { this.zoneType = zoneType; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public BigDecimal getExtraHourlyRate() { return extraHourlyRate; }
    public void setExtraHourlyRate(BigDecimal extraHourlyRate) { this.extraHourlyRate = extraHourlyRate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
