package jcompus.model;

import java.time.LocalDate;

public class Responsable extends Utilisateur {

    private String fonction;

    public Responsable() {
        super();
    }

    public Responsable(Long id, String nom, String prenom, LocalDate dateNaissance,
                       String adresse, String email, String telephone,
                       String motDePasseHash, Role role, boolean actif,
                       String fonction) {
        super(id, nom, prenom, dateNaissance, adresse, email, telephone, motDePasseHash, role, actif);
        this.fonction = fonction;
    }

    public String getFonction() {
        return fonction;
    }

    public void setFonction(String fonction) {
        this.fonction = fonction;
    }

    @Override
    public String toString() {
        return "Responsable{" + super.toString() + ", fonction='" + fonction + "'}";
    }
}
