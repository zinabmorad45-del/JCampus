package jcompus.model;

import java.time.LocalDate;

public class Enseignant extends Utilisateur {

    private String grade;
    private String specialite;
    private String domaineExpertise;

    public Enseignant() {
        super();
    }

    public Enseignant(Long id, String nom, String prenom, LocalDate dateNaissance,
                      String adresse, String email, String telephone,
                      String motDePasseHash, Role role, boolean actif,
                      String grade, String specialite, String domaineExpertise) {
        super(id, nom, prenom, dateNaissance, adresse, email, telephone, motDePasseHash, role, actif);
        this.grade = grade;
        this.specialite = specialite;
        this.domaineExpertise = domaineExpertise;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public String getDomaineExpertise() {
        return domaineExpertise;
    }

    public void setDomaineExpertise(String domaineExpertise) {
        this.domaineExpertise = domaineExpertise;
    }

    @Override
    public String toString() {
        return "Enseignant{" + super.toString() + ", grade='" + grade + "', specialite='" + specialite
                + "', domaineExpertise='" + domaineExpertise + "'}";
    }
}
