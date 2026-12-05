package jcompus.model;

import java.time.LocalDate;
import java.util.Objects;

public class Bulletin {

    private Long idBulletin;
    private Long etudiantId;
    private Long semestreId;
    private LocalDate dateGeneration;
    private double moyenneGenerale;
    private String decision;

    public Bulletin() {
    }

    public Bulletin(Long idBulletin, Long etudiantId, Long semestreId, LocalDate dateGeneration,
                    double moyenneGenerale, String decision) {
        this.idBulletin = idBulletin;
        this.etudiantId = etudiantId;
        this.semestreId = semestreId;
        this.dateGeneration = dateGeneration;
        this.moyenneGenerale = moyenneGenerale;
        this.decision = decision;
    }

    public Long getIdBulletin() { return idBulletin; }
    public void setIdBulletin(Long idBulletin) { this.idBulletin = idBulletin; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public Long getSemestreId() { return semestreId; }
    public void setSemestreId(Long semestreId) { this.semestreId = semestreId; }

    public LocalDate getDateGeneration() { return dateGeneration; }
    public void setDateGeneration(LocalDate dateGeneration) { this.dateGeneration = dateGeneration; }

    public double getMoyenneGenerale() { return moyenneGenerale; }
    public void setMoyenneGenerale(double moyenneGenerale) { this.moyenneGenerale = moyenneGenerale; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Bulletin other = (Bulletin) o;
        return idBulletin != null && idBulletin.equals(other.idBulletin);
    }

    @Override
    public int hashCode() { return Objects.hashCode(idBulletin); }

    @Override
    public String toString() {
        return "Bulletin{idBulletin=" + idBulletin + ", etudiantId=" + etudiantId
                + ", semestreId=" + semestreId + ", dateGeneration=" + dateGeneration
                + ", moyenneGenerale=" + moyenneGenerale + ", decision='" + decision + "'}";
    }
}
