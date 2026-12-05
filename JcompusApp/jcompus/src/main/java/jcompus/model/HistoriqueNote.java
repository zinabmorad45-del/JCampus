package jcompus.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class HistoriqueNote {

    private Long id;
    private Long noteId;
    private double ancienneValeur;
    private double nouvelleValeur;
    private LocalDateTime dateModification;
    private String motifJustification;
    private Long auteurId;

    public HistoriqueNote() {
    }

    /** Nouvelle entrée d'historique horodatée à la création. */
    public HistoriqueNote(Long noteId, double ancienneValeur, double nouvelleValeur,
                          String motifJustification, Long auteurId) {
        this.noteId = noteId;
        this.ancienneValeur = ancienneValeur;
        this.nouvelleValeur = nouvelleValeur;
        this.motifJustification = motifJustification;
        this.auteurId = auteurId;
        this.dateModification = LocalDateTime.now();
    }

    public HistoriqueNote(Long id, Long noteId, double ancienneValeur, double nouvelleValeur,
                          LocalDateTime dateModification, String motifJustification, Long auteurId) {
        this.id = id;
        this.noteId = noteId;
        this.ancienneValeur = ancienneValeur;
        this.nouvelleValeur = nouvelleValeur;
        this.dateModification = dateModification;
        this.motifJustification = motifJustification;
        this.auteurId = auteurId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }

    public double getAncienneValeur() { return ancienneValeur; }
    public void setAncienneValeur(double ancienneValeur) { this.ancienneValeur = ancienneValeur; }

    public double getNouvelleValeur() { return nouvelleValeur; }
    public void setNouvelleValeur(double nouvelleValeur) { this.nouvelleValeur = nouvelleValeur; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }

    public String getMotifJustification() { return motifJustification; }
    public void setMotifJustification(String motifJustification) { this.motifJustification = motifJustification; }

    public Long getAuteurId() { return auteurId; }
    public void setAuteurId(Long auteurId) { this.auteurId = auteurId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HistoriqueNote other = (HistoriqueNote) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "HistoriqueNote{id=" + id + ", noteId=" + noteId + ", ancienneValeur=" + ancienneValeur
                + ", nouvelleValeur=" + nouvelleValeur + ", dateModification=" + dateModification
                + ", motifJustification='" + motifJustification + "', auteurId=" + auteurId + '}';
    }
}
