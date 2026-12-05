package jcompus.model;

import jcompus.model.enums.StatutParcours;

import java.time.LocalDate;

public class Etudiant extends Utilisateur {

    private String numeroEtudiant;
    private StatutParcours statutAcademique;

    public Etudiant() {
        super();
    }

    public Etudiant(Long id, String nom, String prenom, LocalDate dateNaissance,
                    String adresse, String email, String telephone,
                    String motDePasseHash, Role role, boolean actif,
                    String numeroEtudiant, StatutParcours statutAcademique) {
        super(id, nom, prenom, dateNaissance, adresse, email, telephone, motDePasseHash, role, actif);
        this.numeroEtudiant = numeroEtudiant;
        this.statutAcademique = statutAcademique;
    }

    public String getNumeroEtudiant() {
        return numeroEtudiant;
    }

    public void setNumeroEtudiant(String numeroEtudiant) {
        this.numeroEtudiant = numeroEtudiant;
    }

    public StatutParcours getStatutAcademique() {
        return statutAcademique;
    }

    public void setStatutAcademique(StatutParcours statutAcademique) {
        this.statutAcademique = statutAcademique;
    }

    @Override
    public String toString() {
        return "Etudiant{" + super.toString() + ", numeroEtudiant='" + numeroEtudiant
                + "', statutAcademique=" + statutAcademique + '}';
    }
}
