package jcompus.dao;

import jcompus.model.Bulletin;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface BulletinDAO extends GenericDAO<Bulletin, Long> {
    Optional<Bulletin> findByEtudiantAndSemestre(Long etudiantId, Long semestreId) throws SQLException;
    List<Bulletin> findByEtudiantId(Long etudiantId) throws SQLException;
}