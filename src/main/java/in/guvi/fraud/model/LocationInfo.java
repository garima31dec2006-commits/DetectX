package in.guvi.fraud.model;

public class LocationInfo {
    public String name;
    public String riskTier;

    public LocationInfo() {}
    public LocationInfo(String name, String riskTier) {
        this.name = name;
        this.riskTier = riskTier;
    }

    public String getName() { return name; }
    public String getRiskTier() { return riskTier; }
    public boolean isHighRisk() { return "HIGH".equalsIgnoreCase(riskTier); }
}
