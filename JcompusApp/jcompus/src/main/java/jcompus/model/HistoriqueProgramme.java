package jcompus.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class HistoriqueProgramme {

    private Long id;
    private Long formationId;
    private String anneeUniversitaire;
    private String entiteModifiee;
    private String descriptionModif;
    private LocalDateTime dateModification;

    public HistoriqueProgramme() {
    }

    /** Nouvelle entrée d'historique horodatée à la création. */
    public HistoriqueProgramme(Long formationId, String anneeUniversitaire,
                               String entiteModifiee, String descriptionModif) {
        this.formationId = formationId;
        this.anneeUniversitaire = anneeUniversitaire;
        this.entiteModifiee = entiteModifiee;
        this.descriptionModif = descriptionModif;
        this.dateModification = LocalDateTime.now();
    }

    public HistoriqueProgramme(Long id, Long formationId, String anneeUniversitaire,
                               String entiteModifiee, String descriptionModif,
                               LocalDateTime dateModification) {
        this.id = id;
        this.formationId = formationId;
        this.anneeUniversitaire = anneeUniversitaire;
        this.entiteModifiee = entiteModifiee;
        this.descriptionModif = descriptionModif;
        this.dateModification = dateModification;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFormationId() { return formationId; }
    public void setFormationId(Long formationId) { this.formationId = formationId; }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }

    public String getEntiteModifiee() { return entiteModifiee; }
    public void setEntiteModifiee(String entiteModifiee) { this.entiteModifiee = entiteModifiee; }

    public String getDescriptionModif() { return descriptionModif; }
    public void setDescriptionModif(String descriptionModif) { this.descriptionModif = descriptionModif; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HistoriqueProgramme other = (HistoriqueProgramme) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "HistoriqueProgramme{id=" + id + ", formationId=" + formationId
                + ", anneeUniversitaire='" + anneeUniversitaire + "', entiteModifiee='" + entiteModifiee
                + "', descriptionModif='" + descriptionModif + "', dateModification=" + dateModification + '}';
    }
}
