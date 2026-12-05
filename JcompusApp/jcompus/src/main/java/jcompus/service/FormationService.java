package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import java.util.List;

public interface FormationService {
    Formation creerFormation(Formation formation) throws JcompusException;
    void modifierFormation(Formation formation, String anneeUniversitaire, String descriptionModif) throws JcompusException;
    List<Formation> listerFormations() throws JcompusException;

    Niveau ajouterNiveau(Niveau niveau) throws JcompusException;
    List<Niveau> getNiveauxParFormation(Long formationId) throws JcompusException;

    Semestre ajouterSemestre(Semestre semestre) throws JcompusException;
    List<Semestre> getSemestresParNiveau(Long niveauId) throws JcompusException;

    UniteEnseignement ajouterUE(UniteEnseignement ue) throws JcompusException;
    List<UniteEnseignement> getUEsParSemestre(Long semestreId) throws JcompusException;

    List<HistoriqueProgramme> getHistoriqueProgramme(Long formationId) throws JcompusException;
}