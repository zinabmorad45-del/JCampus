package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.dao.RoleDAO;
import jcompus.dao.UtilisateurDAO;
import jcompus.exception.AuthentificationException;
import jcompus.exception.JcompusException;
import jcompus.model.Utilisateur;

import java.sql.SQLException;
import java.util.Optional;

import static jcompus.service.Verifications.emailValide;
import static jcompus.service.Verifications.estVide;
import static jcompus.service.Verifications.normaliserEmail;

/**
 * Connexion, profil et mot de passe.
 * Ce service applique les règles ; il lit et écrit uniquement via les DAO.
 *
 * Attention : ne PAS mettre @Auditable sur authentifier() ni changerMotDePasse() :
 * AuditProxyFactory affiche les arguments (donc les mots de passe en clair) dans la console.
 */
public class AuthServiceImpl implements AuthService {

    private static final int LONGUEUR_MIN_MDP = 8;
    private static final String ECHEC_CONNEXION = "Email ou mot de passe incorrect.";

    private final UtilisateurDAO utilisateurDAO;
    private final RoleDAO roleDAO;

    public AuthServiceImpl(UtilisateurDAO utilisateurDAO, RoleDAO roleDAO) {
        this.utilisateurDAO = utilisateurDAO;
        this.roleDAO = roleDAO;
    }

    // ------------------------------------------------------------------
    // Connexion
    // ------------------------------------------------------------------

    @Override
    public Utilisateur authentifier(String email, String motDePasseClair) throws AuthentificationException {
        if (estVide(email) || estVide(motDePasseClair)) {
            throw new AuthentificationException("L'email et le mot de passe sont obligatoires.");
        }
        try {
            Optional<Utilisateur> trouve = utilisateurDAO.findByEmail(normaliserEmail(email));

            // Même message si l'email n'existe pas ou si le mot de passe est faux :
            // on ne révèle pas quels emails ont un compte.
            if (trouve.isEmpty() || !PasswordHasher.verifier(motDePasseClair, trouve.get().getMotDePasseHash())) {
                throw new AuthentificationException(ECHEC_CONNEXION);
            }

            Utilisateur utilisateur = trouve.get();
            if (!utilisateur.isActif()) {
                throw new AuthentificationException("Ce compte est désactivé. Contactez l'administrateur.");
            }

            chargerPermissions(utilisateur);
            return utilisateur;
        } catch (SQLException e) {
            // AuthentificationException n'a pas de constructeur avec cause : on utilise initCause (cours 3)
            AuthentificationException erreur =
                    new AuthentificationException("Erreur technique lors de la connexion. Réessayez plus tard.");
            erreur.initCause(e);
            throw erreur;
        }
    }

    // ------------------------------------------------------------------
    // Profil
    // ------------------------------------------------------------------

    @Auditable(action = "MISE_A_JOUR_PROFIL")
    @Override
    public void mettreAJourProfil(Utilisateur utilisateur) throws JcompusException {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new JcompusException("Utilisateur invalide : identifiant manquant.");
        }
        if (estVide(utilisateur.getNom()) || estVide(utilisateur.getPrenom())) {
            throw new JcompusException("Le nom et le prénom sont obligatoires.");
        }
        if (!emailValide(utilisateur.getEmail())) {
            throw new JcompusException("L'adresse email est invalide.");
        }
        try {
            // On recharge le compte stocké et on ne copie que les champs de profil :
            // un écran de profil ne doit jamais pouvoir changer le mot de passe, le rôle ou l'état du compte.
            Utilisateur existant = utilisateurDAO.findById(utilisateur.getId())
                    .orElseThrow(() -> new JcompusException(
                            "Utilisateur introuvable (id=" + utilisateur.getId() + ")."));

            String email = normaliserEmail(utilisateur.getEmail());
            Optional<Utilisateur> autre = utilisateurDAO.findByEmail(email);
            if (autre.isPresent() && !autre.get().getId().equals(existant.getId())) {
                throw new JcompusException("Cet email est déjà utilisé par un autre compte.");
            }

            existant.setNom(utilisateur.getNom().trim());
            existant.setPrenom(utilisateur.getPrenom().trim());
            existant.setEmail(email);
            existant.setDateNaissance(utilisateur.getDateNaissance());
            existant.setAdresse(utilisateur.getAdresse());
            existant.setTelephone(utilisateur.getTelephone());
            utilisateurDAO.update(existant);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public Optional<Utilisateur> getUtilisateurParId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        try {
            return utilisateurDAO.findById(id);
        } catch (SQLException e) {
            // L'interface ne déclare pas d'exception contrôlée pour cette méthode : on remonte une exception non contrôlée.
            throw new IllegalStateException("Erreur d'accès aux données (utilisateur " + id + ").", e);
        }
    }

    // ------------------------------------------------------------------
    // Mot de passe
    // ------------------------------------------------------------------

    @Override
    public void changerMotDePasse(Long utilisateurId, String ancienMdp, String nouveauMdp) throws JcompusException {
        if (utilisateurId == null) {
            throw new JcompusException("Utilisateur invalide : identifiant manquant.");
        }
        if (estVide(ancienMdp) || estVide(nouveauMdp)) {
            throw new JcompusException("L'ancien et le nouveau mot de passe sont obligatoires.");
        }
        if (nouveauMdp.length() < LONGUEUR_MIN_MDP) {
            throw new JcompusException("Le nouveau mot de passe doit contenir au moins "
                    + LONGUEUR_MIN_MDP + " caractères.");
        }
        if (nouveauMdp.equals(ancienMdp)) {
            throw new JcompusException("Le nouveau mot de passe doit être différent de l'ancien.");
        }
        try {
            Utilisateur utilisateur = utilisateurDAO.findById(utilisateurId)
                    .orElseThrow(() -> new JcompusException("Utilisateur introuvable (id=" + utilisateurId + ")."));

            if (!PasswordHasher.verifier(ancienMdp, utilisateur.getMotDePasseHash())) {
                throw new AuthentificationException("L'ancien mot de passe est incorrect.");
            }

            utilisateur.setMotDePasseHash(PasswordHasher.hash(nouveauMdp));
            utilisateurDAO.update(utilisateur);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Utilitaires privés
    // ------------------------------------------------------------------

    /** Le DAO utilisateur ne charge pas les permissions : on les ajoute au rôle après la connexion. */
    private void chargerPermissions(Utilisateur utilisateur) throws SQLException {
        if (utilisateur.getRole() == null || utilisateur.getRole().getIdRole() == null) {
            return;
        }
        roleDAO.findById(utilisateur.getRole().getIdRole()).ifPresent(utilisateur::setRole);
    }

    private JcompusException erreurTechnique(SQLException e) {
        return new JcompusException("Erreur technique lors de l'accès aux données.", e);
    }
}