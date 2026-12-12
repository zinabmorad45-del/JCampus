package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.CalendrierUniversitaire;
import jcompus.model.Salle;
import jcompus.model.Seance;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface PlanningService {

    @Auditable(action = "ENREGISTREMENT_CALENDRIER")
    CalendrierUniversitaire enregistrerCalendrier(CalendrierUniversitaire calendrier) throws JcompusException;

    CalendrierUniversitaire getCalendrierParAnnee(String anneeUniversitaire) throws JcompusException;

    // Salles
    @Auditable(action = "CREATION_SALLE")
    Salle creerSalle(Salle salle) throws JcompusException;

    List<Salle> listerSalles() throws JcompusException;

    List<Salle> getSallesDisponibles(LocalDate date, LocalTime heureDebut, LocalTime heureFin, int capaciteMin) throws JcompusException;

    // Séances (vérification de conflits salle/prof/groupe + capacité + notification réactive)
    @Auditable(action = "PLANIFICATION_SEANCE")
    Seance planifierOuModifierSeance(Seance seance) throws JcompusException;

    @Auditable(action = "ANNULATION_SEANCE")
    void annulerSeance(Long seanceId) throws JcompusException;

    List<Seance> getEmploiDuTempsEtudiant(Long etudiantId) throws JcompusException;

    List<Seance> getEmploiDuTempsEnseignant(Long enseignantId) throws JcompusException;

    List<Seance> getSeancesParGroupe(Long groupeId) throws JcompusException;

    List<Seance> getSeancesParModule(Long moduleId) throws JcompusException;

    List<Seance> getSeancesParSalle(Long salleId) throws JcompusException;
}