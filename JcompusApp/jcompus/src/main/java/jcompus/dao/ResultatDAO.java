package jcompus.dao;

import jcompus.model.Resultat;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ResultatDAO extends GenericDAO<Resultat, Long> {
    List<ResultatModule> findResultatsModulesByEtudiant(Long etudiantId) throws SQLException;

    List<ResultatUE> findResultatsUEByEtudiant(Long etudiantId) throws SQLException;

    Optional<ResultatSemestre> findResultatSemestre(Long etudiantId, Long semestreId) throws SQLException;
}