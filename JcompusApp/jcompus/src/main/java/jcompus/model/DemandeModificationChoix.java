package jcompus.model;

import jcompus.model.enums.StatutDemande;

import java.time.LocalDate;
import java.util.Objects;

public class DemandeModificationChoix {

    private Long id;
    private Long etudiantId;
    private Long ancienModuleId;
    private Long nouveauModuleId;
    private LocalDate dateDemande;
    private String motif;
    private StatutDemande statut;

    public DemandeModificationChoix() {
        this.statut = StatutDemande.EN_ATTENTE;
    }

    /** Nouvelle demande : datée du jour, statut EN_ATTENTE. */
    public DemandeModificationChoix(Long etudiantId, Long ancienModuleId,
                                    Long nouveauModuleId, String motif) {
        this.etudiantId = etudiantId;
        this.ancienModuleId = ancienModuleId;
        this.nouveauModuleId = nouveauModuleId;
        this.motif = motif;
        this.dateDemande = LocalDate.now();
        this.statut = StatutDemande.EN_ATTENTE;
    }

    public DemandeModificationChoix(Long id, Long etudiantId, Long ancienModuleId,
                                    Long nouveauModuleId, LocalDate dateDemande,
                                    String motif, StatutDemande statut) {
        this.id = id;
        this.etudiantId = etudiantId;
        this.ancienModuleId = ancienModuleId;
        this.nouveauModuleId = nouveauModuleId;
        this.dateDemande = dateDemande;
        this.motif = motif;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public Long getAncienModuleId() { return ancienModuleId; }
    public void setAncienModuleId(Long ancienModuleId) { this.ancienModuleId = ancienModuleId; }

    public Long getNouveauModuleId() { return nouveauModuleId; }
    public void setNouveauModuleId(Long nouveauModuleId) { this.nouveauModuleId = nouveauModuleId; }

    public LocalDate getDateDemande() { return dateDemande; }
    public void setDateDemande(LocalDate dateDemande) { this.dateDemande = dateDemande; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DemandeModificationChoix other = (DemandeModificationChoix) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "DemandeModificationChoix{id=" + id + ", etudiantId=" + etudiantId
                + ", ancienModuleId=" + ancienModuleId + ", nouveauModuleId=" + nouveauModuleId
                + ", dateDemande=" + dateDemande + ", motif='" + motif + "', statut=" + statut + '}';
    }
}
