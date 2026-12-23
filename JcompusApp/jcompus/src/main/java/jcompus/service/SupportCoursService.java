package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.exception.JcompusException;
import jcompus.model.SupportCours;
import java.util.List;

public interface SupportCoursService {
    @Auditable(action = "PUBLICATION_SUPPORT")
    SupportCours publierSupport(SupportCours support) throws JcompusException;

    @Auditable(action = "SUPPRESSION_SUPPORT")
    void supprimerSupport(Long supportId) throws JcompusException;

    List<SupportCours> getSupportsParModule(Long moduleId) throws JcompusException;
    List<SupportCours> getSupportsParEnseignant(Long enseignantId) throws JcompusException;
    List<SupportCours> consulterSupportsEtudiant(Long etudiantId, Long moduleId) throws JcompusException;
}