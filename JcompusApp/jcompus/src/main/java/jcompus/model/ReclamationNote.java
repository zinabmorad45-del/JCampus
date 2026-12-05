package jcompus.model;

import jcompus.model.enums.StatutDemande;

import java.time.LocalDateTime;
import java.util.Objects;

public class ReclamationNote {

    private Long id;
    private Long noteId;
    private Long etudiantId;
    private LocalDateTime dateReclamation;
    private String motif;
    private StatutDemande statut = StatutDemande.EN_ATTENTE;
    private String decisionResponsable;

    public ReclamationNote() {
    }

    /** Nouvelle réclamation : horodatée, statut EN_ATTENTE. */
    public ReclamationNote(Long noteId, Long etudiantId, String motif) {
        this.noteId = noteId;
        this.etudiantId = etudiantId;
        this.motif = motif;
        this.dateReclamation = LocalDateTime.now();
        this.statut = StatutDemande.EN_ATTENTE;
    }

    public ReclamationNote(Long id, Long noteId, Long etudiantId, LocalDateTime dateReclamation,
                           String motif, StatutDemande statut, String decisionResponsable) {
        this.id = id;
        this.noteId = noteId;
        this.etudiantId = etudiantId;
        this.dateReclamation = dateReclamation;
        this.motif = motif;
        this.statut = statut;
        this.decisionResponsable = decisionResponsable;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public LocalDateTime getDateReclamation() { return dateReclamation; }
    public void setDateReclamation(LocalDateTime dateReclamation) { this.dateReclamation = dateReclamation; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    public String getDecisionResponsable() { return decisionResponsable; }
    public void setDecisionResponsable(String decisionResponsable) { this.decisionResponsable = decisionResponsable; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ReclamationNote other = (ReclamationNote) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "ReclamationNote{id=" + id + ", noteId=" + noteId + ", etudiantId=" + etudiantId
                + ", dateReclamation=" + dateReclamation + ", motif='" + motif + "', statut=" + statut
                + ", decisionResponsable='" + decisionResponsable + "'}";
    }
}
