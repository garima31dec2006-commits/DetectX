package in.guvi.fraud.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AuditEntry {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    public long id;
    public String actor;
    public String action;
    public String detail;
    public LocalDateTime createdAt;

    public long getId() { return id; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getDetail() { return detail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getFormattedCreatedAt() { return createdAt == null ? "" : createdAt.format(DISPLAY_FMT); }
}
