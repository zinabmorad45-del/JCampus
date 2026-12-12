package jcompus.dao;

import jcompus.dao.AbstractJdbcDAO;
import jcompus.dao.CalendrierUniversitaireDAO;
import jcompus.model.CalendrierUniversitaire;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CalendrierUniversitaireDAOImpl extends AbstractJdbcDAO<CalendrierUniversitaire, Long>
        implements CalendrierUniversitaireDAO {

    @Override
    protected CalendrierUniversitaire mapRow(ResultSet rs) throws SQLException {
        Date debutInsc = rs.getDate("debut_inscriptions");
        Date finInsc = rs.getDate("fin_inscriptions");
        Date limiteNotes = rs.getDate("date_limite_depot_notes");
        long respId = rs.getLong("responsable_id");
        Long responsableId = rs.wasNull() ? null : respId;

        return new CalendrierUniversitaire(
                rs.getLong("id"),
                rs.getString("annee_universitaire"),
                debutInsc != null ? debutInsc.toLocalDate() : null,
                finInsc != null ? finInsc.toLocalDate() : null,
                limiteNotes != null ? limiteNotes.toLocalDate() : null,
                responsableId
        );
    }

    @Override
    public CalendrierUniversitaire save(CalendrierUniversitaire calendrier) throws SQLException {
        String sql = "INSERT INTO calendrier_universitaire "
                + "(annee_universitaire, debut_inscriptions, fin_inscriptions, date_limite_depot_notes, responsable_id) "
                + "VALUES (?, ?, ?, ?, ?)";
        Long generatedId = executeInsertAndReturnId(
                sql,
                calendrier.getAnneeUniversitaire(),
                Date.valueOf(calendrier.getDebutInscriptions()),
                Date.valueOf(calendrier.getFinInscriptions()),
                Date.valueOf(calendrier.getDateLimiteDepotNotes()),
                calendrier.getResponsableId()
        );
        calendrier.setId(generatedId);
        return calendrier;
    }

    @Override
    public void update(CalendrierUniversitaire calendrier) throws SQLException {
        String sql = "UPDATE calendrier_universitaire SET "
                + "annee_universitaire = ?, debut_inscriptions = ?, fin_inscriptions = ?, "
                + "date_limite_depot_notes = ?, responsable_id = ? WHERE id = ?";
        executeUpdate(
                sql,
                calendrier.getAnneeUniversitaire(),
                Date.valueOf(calendrier.getDebutInscriptions()),
                Date.valueOf(calendrier.getFinInscriptions()),
                Date.valueOf(calendrier.getDateLimiteDepotNotes()),
                calendrier.getResponsableId(),
                calendrier.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        String sql = "DELETE FROM calendrier_universitaire WHERE id = ?";
        executeUpdate(sql, id);
    }

    @Override
    public Optional<CalendrierUniversitaire> findById(Long id) throws SQLException {
        String sql = "SELECT id, annee_universitaire, debut_inscriptions, fin_inscriptions, "
                + "date_limite_depot_notes, responsable_id FROM calendrier_universitaire WHERE id = ?";
        return queryForObject(sql, id);
    }

    @Override
    public List<CalendrierUniversitaire> findAll() throws SQLException {
        String sql = "SELECT id, annee_universitaire, debut_inscriptions, fin_inscriptions, "
                + "date_limite_depot_notes, responsable_id FROM calendrier_universitaire "
                + "ORDER BY annee_universitaire DESC";
        return queryForList(sql);
    }

    @Override
    public Optional<CalendrierUniversitaire> findByAnneeUniversitaire(String anneeUniversitaire) throws SQLException {
        String sql = "SELECT id, annee_universitaire, debut_inscriptions, fin_inscriptions, "
                + "date_limite_depot_notes, responsable_id FROM calendrier_universitaire "
                + "WHERE annee_universitaire = ?";
        return queryForObject(sql, anneeUniversitaire);
    }
}