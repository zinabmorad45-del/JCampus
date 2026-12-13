package jcompus.dao;

import jcompus.model.SupportCours;
import java.sql.SQLException;
import java.util.List;

public interface SupportCoursDAO extends GenericDAO<SupportCours, Long> {
    List<SupportCours> findByModule(Long idModule) throws SQLException;
}
