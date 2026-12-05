package jcompus.dao;

import jcompus.model.Salle;
import java.sql.SQLException;
import java.util.Optional;

public interface SalleDAO extends GenericDAO<Salle, Long> {
    Optional<Salle> findByCodeSalle(String codeSalle) throws SQLException;
}