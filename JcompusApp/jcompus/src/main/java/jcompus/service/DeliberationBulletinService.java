package jcompus.service;

import jcompus.exception.JcompusException;
import jcompus.model.Bulletin;
import jcompus.model.Deliberation;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import jcompus.model.enums.TypeSession;
import java.io.File;
import java.util.List;
import java.util.Map;

public interface DeliberationBulletinService {
    ResultatModule calculerResultatModule(Long etudiantId, Long moduleId, TypeSession session) throws JcompusException;
    ResultatUE calculerResultatUE(Long etudiantId, Long ueId) throws JcompusException;
    ResultatSemestre calculerResultatSemestre(Long etudiantId, Long semestreId) throws JcompusException;

    Deliberation validerDeliberationAnnuelle(Long etudiantId, String anneeUniversitaire) throws JcompusException;
    Bulletin genererBulletinSemestre(Long etudiantId, Long semestreId) throws JcompusException;
    List<Bulletin> getBulletinsEtudiant(Long etudiantId) throws JcompusException;

    // Export PDF & Statistiques
    File exporterBulletinPDF(Long bulletinId, String cheminDestination) throws JcompusException;
    Map<String, Object> genererStatistiquesDepartement(String anneeUniversitaire) throws JcompusException;
    File exporterStatistiquesCSV(String anneeUniversitaire, String cheminDestination) throws JcompusException;
}