package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.SupportCours;
import java.util.List;

public interface SupportCoursService {
    SupportCours publierSupport(SupportCours support) throws JcompusException;
    void supprimerSupport(Long supportId) throws JcompusException;
    List<SupportCours> getSupportsParModule(Long moduleId) throws JcompusException;
    List<SupportCours> getSupportsParEnseignant(Long enseignantId) throws JcompusException;
}