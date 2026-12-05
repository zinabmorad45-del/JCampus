package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.DemandeModificationChoix;
import jcompus.model.InscriptionAdministrative;
import jcompus.model.Module;
import jcompus.model.enums.StatutDemande;
import java.util.List;

public interface InscriptionService {
    InscriptionAdministrative enregistrerInscriptionAdmin(InscriptionAdministrative inscription) throws JcompusException;
    List<InscriptionAdministrative> getHistoriqueParcours(Long etudiantId) throws JcompusException;

    // Inscription pédagogique (vérification prérequis, capacité, filière)
    void soumettreInscriptionPedagogique(Long etudiantId, List<Long> moduleIds, String anneeUniversitaire) throws JcompusException;
    List<Module> getModulesInscrits(Long etudiantId, String anneeUniversitaire) throws JcompusException;

    // Demandes de modification de choix
    DemandeModificationChoix demanderModificationChoix(Long etudiantId, Long ancienModuleId, Long nouveauModuleId, String motif) throws JcompusException;
    void traiterDemandeModification(Long demandeId, StatutDemande decision) throws JcompusException;
    List<DemandeModificationChoix> getDemandesEnAttente() throws JcompusException;
}