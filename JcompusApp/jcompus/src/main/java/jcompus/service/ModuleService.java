package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.Groupe;
import jcompus.model.Module;
import java.util.List;

public interface ModuleService {
    Module creerModule(Module module) throws JcompusException;
    void modifierModule(Module module) throws JcompusException;
    List<Module> getModulesParUE(Long ueId) throws JcompusException;
    void ajouterPrerequis(Long moduleId, Long prerequisId) throws JcompusException;
    List<Module> getPrerequis(Long moduleId) throws JcompusException;

    // Groupes TD/TP & Affectations
    Groupe creerGroupe(Groupe groupe) throws JcompusException;
    List<Groupe> getGroupesParModule(Long moduleId) throws JcompusException;
    void affecterEnseignantGroupe(Long groupeId, Long enseignantId) throws JcompusException;
    void affecterEtudiantGroupe(Long groupeId, Long etudiantId) throws JcompusException;
}