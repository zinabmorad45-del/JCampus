package jcompus.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Classe abstraite de base des utilisateurs du système.
 * Attributs protected (#) conformément au diagramme de classes.
 */
public abstract class Utilisateur {

    protected Long id;
    protected String nom;
    protected String prenom;
    protected LocalDate dateNaissance;
    protected String adresse;
    protected String email;
    protected String telephone;
    protected String motDePasseHash;
    protected Role role;
    protected boolean actif;

    protected Utilisateur() {
        this.actif = true;
    }

    protected Utilisateur(Long id, String nom, String prenom, LocalDate dateNaissance,
                          String adresse, String email, String telephone,
                          String motDePasseHash, Role role, boolean actif) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.adresse = adresse;
        this.email = email;
        this.telephone = telephone;
        this.motDePasseHash = motDePasseHash;
        this.role = role;
        this.actif = actif;
    }

    // ----- Méthode utilitaire locale -----

    public String getNomComplet() {
        return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
    }

    // ----- Getters / Setters -----

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    // ----- equals / hashCode / toString -----

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Utilisateur other = (Utilisateur) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    /** Le hash du mot de passe est volontairement exclu. */
    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", nom='" + nom + "', prenom='" + prenom
                + "', dateNaissance=" + dateNaissance + ", adresse='" + adresse
                + "', email='" + email + "', telephone='" + telephone
                + "', role=" + (role != null ? role.getNom() : null) + ", actif=" + actif + '}';
    }
}
