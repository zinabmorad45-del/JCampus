package jcompus.dao;

import jcompus.config.DatabaseConfig;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class GroupeEtudiantDAOImpl implements GroupeEtudiantDAO {

    protected Connection getConnection() throws SQLException {
        return DatabaseConfig.getInstance().getConnection();
    }

    @Override
    public void addEtudiant(Long idGroupe, Long idEtudiant) throws SQLException {
        String sql = "INSERT INTO groupe_etudiant (groupe_id, etudiant_id) VALUES (?, ?) ON CONFLICT DO NOTHING";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idGroupe);
            ps.setLong(2, idEtudiant);
            ps.executeUpdate();
        }
    }

    @Override
    public void removeEtudiant(Long idGroupe, Long idEtudiant) throws SQLException {
        String sql = "DELETE FROM groupe_etudiant WHERE groupe_id = ? AND etudiant_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idGroupe);
            ps.setLong(2, idEtudiant);
            ps.executeUpdate();
        }
    }

    @Override
    public List<Long> findEtudiantIdsByGroupe(Long idGroupe) throws SQLException {
        List<Long> etudiantIds = new ArrayList<>();
        String sql = "SELECT etudiant_id FROM groupe_etudiant WHERE groupe_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idGroupe);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    etudiantIds.add(rs.getLong("etudiant_id"));
                }
            }
        }
        return etudiantIds;
    }

    @Override
    public boolean existsEtudiantInGroupe(Long idGroupe, Long idEtudiant) throws SQLException {
        String sql = "SELECT 1 FROM groupe_etudiant WHERE groupe_id = ? AND etudiant_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idGroupe);
            ps.setLong(2, idEtudiant);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
