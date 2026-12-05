package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.CalendrierUniversitaire;
import jcompus.model.Salle;
import jcompus.model.Seance;
import java.util.List;

public interface PlanningService {
    CalendrierUniversitaire enregistrerCalendrier(CalendrierUniversitaire calendrier) throws JcompusException;
    CalendrierUniversitaire getCalendrierParAnnee(String anneeUniversitaire) throws JcompusException;

    // Salles
    Salle creerSalle(Salle salle) throws JcompusException;
    List<Salle> listerSalles() throws JcompusException;

    // Séances (vérification de conflits salle/prof/groupe + notification réactive)
    Seance planifierOuModifierSeance(Seance seance) throws JcompusException;
    void annulerSeance(Long seanceId) throws JcompusException;
    List<Seance> getEmploiDuTempsEtudiant(Long etudiantId) throws JcompusException;
    List<Seance> getEmploiDuTempsEnseignant(Long enseignantId) throws JcompusException;
    List<Seance> getSeancesParGroupe(Long groupeId) throws JcompusException;
}