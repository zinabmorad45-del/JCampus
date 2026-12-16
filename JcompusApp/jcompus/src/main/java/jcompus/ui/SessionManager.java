package jcompus.ui;

import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;

public class SessionManager {

    private static SessionManager instance;
    private Utilisateur utilisateurConnecte;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public void setUtilisateurConnecte(Utilisateur utilisateur) {
        this.utilisateurConnecte = utilisateur;
    }

    public Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public boolean isEstConnecte() {
        return utilisateurConnecte != null;
    }

    public void deconnecter() {
        this.utilisateurConnecte = null;
    }

    // --- Méthodes rapides de vérification des rôles ---

    public RoleType getRole() {
        if (isEstConnecte() && utilisateurConnecte.getRole() != null) {
            return utilisateurConnecte.getRole().getNom(); // <-- adapte le nom du getter si besoin
        }
        return null;
    }

    public boolean isAdmin() {
        return getRole() == RoleType.ADMIN;
    }

    public boolean isResponsable() {
        return getRole() == RoleType.RESPONSABLE;
    }

    public boolean isEnseignant() {
        return getRole() == RoleType.ENSEIGNANT;
    }

    public boolean isEtudiant() {
        return getRole() == RoleType.ETUDIANT;
    }
}