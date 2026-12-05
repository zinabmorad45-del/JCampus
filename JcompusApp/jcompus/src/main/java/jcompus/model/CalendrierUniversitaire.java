package jcompus.model;

import java.time.LocalDate;
import java.util.Objects;

public class CalendrierUniversitaire {

    private Long id;
    private String anneeUniversitaire;
    private LocalDate debutInscriptions;
    private LocalDate finInscriptions;
    private LocalDate dateLimiteDepotNotes;
    private Long responsableId;

    public CalendrierUniversitaire() {
    }

    public CalendrierUniversitaire(Long id, String anneeUniversitaire, LocalDate debutInscriptions,
                                   LocalDate finInscriptions, LocalDate dateLimiteDepotNotes,
                                   Long responsableId) {
        this.id = id;
        this.anneeUniversitaire = anneeUniversitaire;
        this.debutInscriptions = debutInscriptions;
        this.finInscriptions = finInscriptions;
        this.dateLimiteDepotNotes = dateLimiteDepotNotes;
        this.responsableId = responsableId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }

    public LocalDate getDebutInscriptions() { return debutInscriptions; }
    public void setDebutInscriptions(LocalDate debutInscriptions) { this.debutInscriptions = debutInscriptions; }

    public LocalDate getFinInscriptions() { return finInscriptions; }
    public void setFinInscriptions(LocalDate finInscriptions) { this.finInscriptions = finInscriptions; }

    public LocalDate getDateLimiteDepotNotes() { return dateLimiteDepotNotes; }
    public void setDateLimiteDepotNotes(LocalDate dateLimiteDepotNotes) { this.dateLimiteDepotNotes = dateLimiteDepotNotes; }

    public Long getResponsableId() { return responsableId; }
    public void setResponsableId(Long responsableId) { this.responsableId = responsableId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CalendrierUniversitaire other = (CalendrierUniversitaire) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "CalendrierUniversitaire{id=" + id + ", anneeUniversitaire='" + anneeUniversitaire
                + "', debutInscriptions=" + debutInscriptions + ", finInscriptions=" + finInscriptions
                + ", dateLimiteDepotNotes=" + dateLimiteDepotNotes + ", responsableId=" + responsableId + '}';
    }
}
