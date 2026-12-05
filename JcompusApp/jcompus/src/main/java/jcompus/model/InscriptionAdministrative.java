package jcompus.model;

import jcompus.model.enums.TypeMouvement;

import java.time.LocalDate;
import java.util.Objects;

public class InscriptionAdministrative {

    private Long id;
    private Long etudiantId;
    private Long formationId;
    private String anneeUniversitaire;
    private int niveau;
    private TypeMouvement typeMouvement;
    private LocalDate dateInscription;

    public InscriptionAdministrative() {
    }

    public InscriptionAdministrative(Long etudiantId, Long formationId, String anneeUniversitaire,
                                     int niveau, TypeMouvement typeMouvement) {
        this.etudiantId = etudiantId;
        this.formationId = formationId;
        this.anneeUniversitaire = anneeUniversitaire;
        this.niveau = niveau;
        this.typeMouvement = typeMouvement;
        this.dateInscription = LocalDate.now();
    }

    public InscriptionAdministrative(Long id, Long etudiantId, Long formationId,
                                     String anneeUniversitaire, int niveau,
                                     TypeMouvement typeMouvement, LocalDate dateInscription) {
        this.id = id;
        this.etudiantId = etudiantId;
        this.formationId = formationId;
        this.anneeUniversitaire = anneeUniversitaire;
        this.niveau = niveau;
        this.typeMouvement = typeMouvement;
        this.dateInscription = dateInscription;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public void setEtudiantId(Long etudiantId) {
        this.etudiantId = etudiantId;
    }

    public Long getFormationId() {
        return formationId;
    }

    public void setFormationId(Long formationId) {
        this.formationId = formationId;
    }

    public String getAnneeUniversitaire() {
        return anneeUniversitaire;
    }

    public void setAnneeUniversitaire(String anneeUniversitaire) {
        this.anneeUniversitaire = anneeUniversitaire;
    }

    public int getNiveau() {
        return niveau;
    }

    public void setNiveau(int niveau) {
        this.niveau = niveau;
    }

    public TypeMouvement getTypeMouvement() {
        return typeMouvement;
    }

    public void setTypeMouvement(TypeMouvement typeMouvement) {
        this.typeMouvement = typeMouvement;
    }

    public LocalDate getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(LocalDate dateInscription) {
        this.dateInscription = dateInscription;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InscriptionAdministrative other = (InscriptionAdministrative) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return "InscriptionAdministrative{id=" + id + ", etudiantId=" + etudiantId
                + ", formationId=" + formationId + ", anneeUniversitaire='" + anneeUniversitaire
                + "', niveau=" + niveau + ", typeMouvement=" + typeMouvement
                + ", dateInscription=" + dateInscription + '}';
    }
}
