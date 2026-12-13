package jcompus.dao;

import jcompus.model.Formation;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface FormationDAO extends GenericDAO<Formation, Long> {
    Optional<Formation> findByCode(String code) throws SQLException;
}
