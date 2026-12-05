package jcompus.model;

import java.time.LocalDate;

public class Administrateur extends Utilisateur {

    private int niveauAcces;

    public Administrateur() {
        super();
    }

    public Administrateur(Long id, String nom, String prenom, LocalDate dateNaissance,
                          String adresse, String email, String telephone,
                          String motDePasseHash, Role role, boolean actif,
                          int niveauAcces) {
        super(id, nom, prenom, dateNaissance, adresse, email, telephone, motDePasseHash, role, actif);
        this.niveauAcces = niveauAcces;
    }

    public int getNiveauAcces() {
        return niveauAcces;
    }

    public void setNiveauAcces(int niveauAcces) {
        this.niveauAcces = niveauAcces;
    }

    @Override
    public String toString() {
        return "Administrateur{" + super.toString() + ", niveauAcces=" + niveauAcces + '}';
    }
}
