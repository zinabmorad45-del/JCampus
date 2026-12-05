package jcompus.model;

import jcompus.model.enums.StatutDemande;

import java.util.Objects;

public class JustificatifAbsence {

    private Long id;
    private Long absenceId;
    private String cheminDocument;
    private String commentaire;
    private StatutDemande statut = StatutDemande.EN_ATTENTE;

    public JustificatifAbsence() {
    }

    /** Nouveau justificatif : statut EN_ATTENTE. */
    public JustificatifAbsence(Long absenceId, String cheminDocument, String commentaire) {
        this.absenceId = absenceId;
        this.cheminDocument = cheminDocument;
        this.commentaire = commentaire;
        this.statut = StatutDemande.EN_ATTENTE;
    }

    public JustificatifAbsence(Long id, Long absenceId, String cheminDocument,
                               String commentaire, StatutDemande statut) {
        this.id = id;
        this.absenceId = absenceId;
        this.cheminDocument = cheminDocument;
        this.commentaire = commentaire;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAbsenceId() { return absenceId; }
    public void setAbsenceId(Long absenceId) { this.absenceId = absenceId; }

    public String getCheminDocument() { return cheminDocument; }
    public void setCheminDocument(String cheminDocument) { this.cheminDocument = cheminDocument; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JustificatifAbsence other = (JustificatifAbsence) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "JustificatifAbsence{id=" + id + ", absenceId=" + absenceId + ", cheminDocument='"
                + cheminDocument + "', commentaire='" + commentaire + "', statut=" + statut + '}';
    }
}
