package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.Absence;
import jcompus.model.JustificatifAbsence;
import jcompus.model.enums.StatutDemande;
import java.util.List;

public interface AssiduiteService {
    Absence enregistrerAbsence(Long etudiantId, Long seanceId) throws JcompusException;
    List<Absence> getAbsencesEtudiant(Long etudiantId) throws JcompusException;
    List<Absence> getAbsencesSeance(Long seanceId) throws JcompusException;

    // Justificatifs
    JustificatifAbsence deposerJustificatif(Long absenceId, String cheminDocument, String commentaire) throws JcompusException;
    void traiterJustificatif(Long justificatifId, StatutDemande decision) throws JcompusException;
    List<JustificatifAbsence> getJustificatifsEnAttente() throws JcompusException;
}