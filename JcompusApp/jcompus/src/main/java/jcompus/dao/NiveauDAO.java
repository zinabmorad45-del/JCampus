package jcompus.dao;

import jcompus.model.Niveau;
import java.sql.SQLException;
import java.util.List;

public interface NiveauDAO extends GenericDAO<Niveau, Long> {
    List<Niveau> findByFormationId(Long formationId) throws SQLException;
}