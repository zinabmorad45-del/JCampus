package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.Groupe;
import jcompus.model.Module;
import java.util.List;

public interface ModuleService {
    @Auditable(action = "CREER_MODULE")
    Module creerModule(Module module) throws JcompusException;

    @Auditable(action = "MODIFIER_MODULE")
    void modifierModule(Module module) throws JcompusException;
    List<Module> getModulesParUE(Long ueId) throws JcompusException;

    @Auditable(action = "AJOUTER_PREREQUIS")
    void ajouterPrerequis(Long moduleId, Long prerequisId) throws JcompusException;
    List<Module> getPrerequis(Long moduleId) throws JcompusException;

    // Groupes TD/TP & Affectations
    @Auditable(action = "CREER_GROUPE")
    Groupe creerGroupe(Groupe groupe) throws JcompusException;
    List<Groupe> getGroupesParModule(Long moduleId) throws JcompusException;

    @Auditable(action = "AFFECTER_ENSEIGNANT_GROUPE")
    void affecterEnseignantGroupe(Long groupeId, Long enseignantId) throws JcompusException;

    @Auditable(action = "AFFECTER_ETUDIANT_GROUPE")
    void affecterEtudiantGroupe(Long groupeId, Long etudiantId) throws JcompusException;
}