package in.guvi.fraud.model;

import java.time.LocalDateTime;

public class User {
    public long id;
    public String username;
    public String fullName;
    public String passwordHash;
    public String role;
    public String customerId;
    public LocalDateTime createdAt;

    public long getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public String getCustomerId() { return customerId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
