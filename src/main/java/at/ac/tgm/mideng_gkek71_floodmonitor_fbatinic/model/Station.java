package at.ac.tgm.mideng_gkek71_floodmonitor_fbatinic.model;

public class Station {
    String id;
    String name;
    String river;
    Location location;
    double normalWaterLevel;
    double warningWaterLevel;
    double criticalWaterLevel;
    boolean isActive;

    public Station(String id, String name, String river, Location location, double normalWaterLevel, double warningWaterLevel, double criticalWaterLevel, boolean isActive) {
        this.id = id;
        this.name = name;
        this.river = river;
        this.location = location;
        this.normalWaterLevel = normalWaterLevel;
        this.warningWaterLevel = warningWaterLevel;
        this.criticalWaterLevel = criticalWaterLevel;
        this.isActive = isActive;
    }

    public Station() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRiver() {
        return river;
    }

    public void setRiver(String river) {
        this.river = river;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public double getNormalWaterLevel() {
        return normalWaterLevel;
    }

    public void setNormalWaterLevel(double normalWaterLevel) {
        this.normalWaterLevel = normalWaterLevel;
    }

    public double getWarningWaterLevel() {
        return warningWaterLevel;
    }

    public void setWarningWaterLevel(double warningWaterLevel) {
        this.warningWaterLevel = warningWaterLevel;
    }

    public double getCriticalWaterLevel() {
        return criticalWaterLevel;
    }

    public void setCriticalWaterLevel(double criticalWaterLevel) {
        this.criticalWaterLevel = criticalWaterLevel;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }
}
