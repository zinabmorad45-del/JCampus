package jcompus.service;

import jcompus.exception.AuthentificationException;
import jcompus.exception.JcompusException;
import jcompus.model.Utilisateur;
import java.util.Optional;

public interface AuthService {
    Utilisateur authentifier(String email, String motDePasseClair) throws AuthentificationException;
    void mettreAJourProfil(Utilisateur utilisateur) throws JcompusException;
    Optional<Utilisateur> getUtilisateurParId(Long id) ;
    void changerMotDePasse(Long utilisateurId, String ancienMdp, String nouveauMdp) throws JcompusException;
}