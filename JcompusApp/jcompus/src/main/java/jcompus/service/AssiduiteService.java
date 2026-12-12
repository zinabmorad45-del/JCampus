package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.Absence;
import jcompus.model.JustificatifAbsence;
import jcompus.model.enums.StatutDemande;

import java.util.List;
import java.util.Optional;

public interface AssiduiteService {

    @Auditable(action = "ENREGISTREMENT_ABSENCE")
    Absence enregistrerAbsence(Long etudiantId, Long seanceId) throws JcompusException;

    List<Absence> getAbsencesEtudiant(Long etudiantId) throws JcompusException;

    List<Absence> getAbsencesSeance(Long seanceId) throws JcompusException;

    // Justificatifs
    JustificatifAbsence deposerJustificatif(Long absenceId, String cheminDocument, String commentaire) throws JcompusException;

    @Auditable(action = "TRAITEMENT_JUSTIFICATIF")
    void traiterJustificatif(Long justificatifId, StatutDemande decision) throws JcompusException;

    List<JustificatifAbsence> getJustificatifsEnAttente() throws JcompusException;

    Optional<JustificatifAbsence> getJustificatifParAbsence(Long absenceId) throws JcompusException;

    // Règles d'assiduité & Statistiques
    long compterAbsencesNonJustifiees(Long etudiantId) throws JcompusException;

    boolean estEligibleExamen(Long etudiantId, Long moduleId, int seuilMaxAbsencesNonJustifiees) throws JcompusException;

    boolean estEligibleExamen(Long etudiantId, Long moduleId) throws JcompusException;
}