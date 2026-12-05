package jcompus.model;

import java.time.LocalDate;
import java.util.Objects;

public class Absence {

    private Long id;
    private Long etudiantId;
    private Long seanceId;
    private LocalDate dateAbsence;
    private boolean justifiee;

    public Absence() {
    }

    public Absence(Long id, Long etudiantId, Long seanceId, LocalDate dateAbsence, boolean justifiee) {
        this.id = id;
        this.etudiantId = etudiantId;
        this.seanceId = seanceId;
        this.dateAbsence = dateAbsence;
        this.justifiee = justifiee;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public Long getSeanceId() { return seanceId; }
    public void setSeanceId(Long seanceId) { this.seanceId = seanceId; }

    public LocalDate getDateAbsence() { return dateAbsence; }
    public void setDateAbsence(LocalDate dateAbsence) { this.dateAbsence = dateAbsence; }

    public boolean isJustifiee() { return justifiee; }
    public void setJustifiee(boolean justifiee) { this.justifiee = justifiee; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Absence other = (Absence) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Absence{id=" + id + ", etudiantId=" + etudiantId + ", seanceId=" + seanceId
                + ", dateAbsence=" + dateAbsence + ", justifiee=" + justifiee + '}';
    }
}
