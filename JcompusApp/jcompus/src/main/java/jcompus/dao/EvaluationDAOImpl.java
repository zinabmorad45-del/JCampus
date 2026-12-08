package jcompus.dao;

import jcompus.model.Evaluation;
import jcompus.model.enums.TypeModalite;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class EvaluationDAOImpl extends AbstractJdbcDAO<Evaluation, Long> implements EvaluationDAO {

    private static final String SELECT_BASE =
            "SELECT id, module_id, intitule, type_modalite, date_evaluation, "
                    + "coefficient, note_maximale, verrouillee FROM evaluation";

    @Override
    protected Evaluation mapRow(ResultSet rs) throws SQLException {
        return new Evaluation(
                rs.getLong("id"),
                rs.getLong("module_id"),
                rs.getString("intitule"),
                TypeModalite.valueOf(rs.getString("type_modalite")),
                rs.getObject("date_evaluation", LocalDate.class),
                rs.getDouble("coefficient"),
                rs.getDouble("note_maximale"),
                rs.getBoolean("verrouillee"));
    }

    @Override
    public Evaluation save(Evaluation e) throws SQLException {
        Long id = executeInsertAndReturnId(
                "INSERT INTO evaluation (module_id, intitule, type_modalite, date_evaluation, "
                        + "coefficient, note_maximale, verrouillee) VALUES (?, ?, ?, ?, ?, ?, ?)",
                e.getModuleId(), e.getIntitule(), e.getTypeModalite().name(), e.getDateEvaluation(),
                e.getCoefficient(), e.getNoteMaximale(), e.isVerrouillee());
        e.setId(id);
        return e;
    }

    @Override
    public void update(Evaluation e) throws SQLException {
        executeUpdate(
                "UPDATE evaluation SET module_id = ?, intitule = ?, type_modalite = ?, "
                        + "date_evaluation = ?, coefficient = ?, note_maximale = ?, verrouillee = ? WHERE id = ?",
                e.getModuleId(), e.getIntitule(), e.getTypeModalite().name(), e.getDateEvaluation(),
                e.getCoefficient(), e.getNoteMaximale(), e.isVerrouillee(), e.getId());
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM evaluation WHERE id = ?", id);
    }

    @Override
    public Optional<Evaluation> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<Evaluation> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY id");
    }

    @Override
    public List<Evaluation> findByModuleId(Long moduleId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE module_id = ? ORDER BY date_evaluation", moduleId);
    }

    @Override
    public void verrouiller(Long evaluationId, boolean verrouillee) throws SQLException {
        executeUpdate("UPDATE evaluation SET verrouillee = ? WHERE id = ?", verrouillee, evaluationId);
    }
}