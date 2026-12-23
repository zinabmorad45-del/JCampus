package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import java.util.List;

public interface FormationService {
    @Auditable(action = "CREER_FORMATION")
    Formation creerFormation(Formation formation) throws JcompusException;

    @Auditable(action = "MODIFIER_FORMATION")
    void modifierFormation(Formation formation, String anneeUniversitaire, String descriptionModif) throws JcompusException;
    List<Formation> listerFormations() throws JcompusException;

    @Auditable(action = "AJOUTER_NIVEAU")
    Niveau ajouterNiveau(Niveau niveau) throws JcompusException;
    List<Niveau> getNiveauxParFormation(Long formationId) throws JcompusException;

    @Auditable(action = "AJOUTER_SEMESTRE")
    Semestre ajouterSemestre(Semestre semestre) throws JcompusException;
    List<Semestre> getSemestresParNiveau(Long niveauId) throws JcompusException;

    @Auditable(action = "AJOUTER_UE")
    UniteEnseignement ajouterUE(UniteEnseignement ue) throws JcompusException;
    List<UniteEnseignement> getUEsParSemestre(Long semestreId) throws JcompusException;
   
    @Auditable(action = "SUPPRIMER_FORMATION")
     void supprimerFormation(Long formationId) throws JcompusException;

    @Auditable(action = "SUPPRIMER_NIVEAU")
    void supprimerNiveau(Long niveauId) throws JcompusException;

    @Auditable(action = "SUPPRIMER_SEMESTRE")
    void supprimerSemestre(Long semestreId) throws JcompusException;

    @Auditable(action = "SUPPRIMER_UE")
     void supprimerUE(Long ueId) throws JcompusException;

    List<HistoriqueProgramme> getHistoriqueProgramme(Long formationId) throws JcompusException;
}