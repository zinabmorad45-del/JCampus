package jcompus.dao;

import jcompus.dao.AbstractJdbcDAO;
import jcompus.dao.SalleDAO;
import jcompus.model.Salle;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class SalleDAOImpl extends AbstractJdbcDAO<Salle, Long> implements SalleDAO {

    @Override
    protected Salle mapRow(ResultSet rs) throws SQLException {
        String equipementsText = rs.getString("equipements");
        List<String> equipements = parseEquipements(equipementsText);

        return new Salle(
                rs.getLong("id"),
                rs.getString("code_salle"),
                rs.getInt("capacite_accueil"),
                rs.getString("localisation"),
                equipements
        );
    }

    @Override
    public Salle save(Salle salle) throws SQLException {
        String sql = "INSERT INTO salle (code_salle, capacite_accueil, localisation, equipements) VALUES (?, ?, ?, ?)";
        Long generatedId = executeInsertAndReturnId(
                sql,
                salle.getCodeSalle(),
                salle.getCapaciteAccueil(),
                salle.getLocalisation(),
                formatEquipements(salle.getEquipements())
        );
        salle.setId(generatedId);
        return salle;
    }

    @Override
    public void update(Salle salle) throws SQLException {
        String sql = "UPDATE salle SET code_salle = ?, capacite_accueil = ?, localisation = ?, equipements = ? WHERE id = ?";
        executeUpdate(
                sql,
                salle.getCodeSalle(),
                salle.getCapaciteAccueil(),
                salle.getLocalisation(),
                formatEquipements(salle.getEquipements()),
                salle.getId()
        );
    }

    @Override
    public void delete(Long id) throws SQLException {
        String sql = "DELETE FROM salle WHERE id = ?";
        executeUpdate(sql, id);
    }

    @Override
    public Optional<Salle> findById(Long id) throws SQLException {
        String sql = "SELECT id, code_salle, capacite_accueil, localisation, equipements FROM salle WHERE id = ?";
        return queryForObject(sql, id);
    }

    @Override
    public List<Salle> findAll() throws SQLException {
        String sql = "SELECT id, code_salle, capacite_accueil, localisation, equipements FROM salle ORDER BY code_salle ASC";
        return queryForList(sql);
    }

    @Override
    public Optional<Salle> findByCodeSalle(String codeSalle) throws SQLException {
        String sql = "SELECT id, code_salle, capacite_accueil, localisation, equipements FROM salle WHERE code_salle = ?";
        return queryForObject(sql, codeSalle);
    }

    private List<String> parseEquipements(String equipementsText) {
        if (equipementsText == null || equipementsText.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(equipementsText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private String formatEquipements(List<String> equipements) {
        if (equipements == null || equipements.isEmpty()) {
            return null;
        }
        return equipements.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .collect(Collectors.joining(", "));
    }
}