package jcompus.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Notification {

    private Long id;
    private Long utilisateurId;
    private String message;
    private LocalDateTime dateEnvoi;
    private boolean lue;

    public Notification() {
    }

    /** Nouvelle notification non lue, horodatée à la création. */
    public Notification(Long utilisateurId, String message) {
        this.utilisateurId = utilisateurId;
        this.message = message;
        this.dateEnvoi = LocalDateTime.now();
        this.lue = false;
    }

    public Notification(Long id, Long utilisateurId, String message,
                        LocalDateTime dateEnvoi, boolean lue) {
        this.id = id;
        this.utilisateurId = utilisateurId;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
        this.lue = lue;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getDateEnvoi() {
        return dateEnvoi;
    }

    public void setDateEnvoi(LocalDateTime dateEnvoi) {
        this.dateEnvoi = dateEnvoi;
    }

    public boolean isLue() {
        return lue;
    }

    public void setLue(boolean lue) {
        this.lue = lue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Notification other = (Notification) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "Notification{id=" + id + ", utilisateurId=" + utilisateurId
                + ", message='" + message + "', dateEnvoi=" + dateEnvoi + ", lue=" + lue + '}';
    }
}
