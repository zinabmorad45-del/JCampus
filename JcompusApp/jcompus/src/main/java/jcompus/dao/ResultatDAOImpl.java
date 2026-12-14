package jcompus.dao;

import jcompus.model.Resultat;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import jcompus.model.enums.DecisionAcademique;
import jcompus.model.enums.TypeSession;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ResultatDAOImpl extends AbstractJdbcDAO<Resultat, Long> implements ResultatDAO {

    private static final String SELECT_BASE =
            "SELECT id, type_resultat, etudiant_id, moyenne, valide, credits_acquis, "
                    + "module_id, session_examen, ue_id, compense, semestre_id, decision_academique FROM resultat";

    /** Crée la bonne sous-classe selon la colonne type_resultat (polymorphisme). */
    @Override
    protected Resultat mapRow(ResultSet rs) throws SQLException {
        String type = rs.getString("type_resultat");
        Long id = rs.getLong("id");
        Long etudiantId = rs.getLong("etudiant_id");
        double moyenne = rs.getDouble("moyenne");
        boolean valide = rs.getBoolean("valide");
        int credits = rs.getInt("credits_acquis");

        return switch (type) {
            case "MODULE" -> new ResultatModule(id, etudiantId, moyenne, valide, credits,
                    rs.getLong("module_id"), lireSession(rs.getString("session_examen")));
            case "UE" -> new ResultatUE(id, etudiantId, moyenne, valide, credits,
                    rs.getLong("ue_id"), rs.getBoolean("compense"));
            case "SEMESTRE" -> new ResultatSemestre(id, etudiantId, moyenne, valide, credits,
                    rs.getLong("semestre_id"), lireDecision(rs.getString("decision_academique")));
            default -> throw new SQLException("Type de résultat inconnu : " + type);
        };
    }

    private TypeSession lireSession(String valeur) {
        return (valeur == null) ? null : TypeSession.valueOf(valeur);
    }

    private DecisionAcademique lireDecision(String valeur) {
        return (valeur == null) ? null : DecisionAcademique.valueOf(valeur);
    }

    // ---------- Écriture : une requête par sous-classe ----------

    @Override
    public Resultat save(Resultat r) throws SQLException {
        Long id;
        if (r instanceof ResultatModule rm) {
            id = executeInsertAndReturnId(
                    "INSERT INTO resultat (type_resultat, etudiant_id, moyenne, valide, credits_acquis, "
                            + "module_id, session_examen) VALUES ('MODULE', ?, ?, ?, ?, ?, ?)",
                    rm.getEtudiantId(), rm.getMoyenne(), rm.isValide(), rm.getCreditsAcquis(),
                    rm.getModuleId(), (rm.getSession() == null) ? null : rm.getSession().name());
        } else if (r instanceof ResultatUE ru) {
            id = executeInsertAndReturnId(
                    "INSERT INTO resultat (type_resultat, etudiant_id, moyenne, valide, credits_acquis, "
                            + "ue_id, compense) VALUES ('UE', ?, ?, ?, ?, ?, ?)",
                    ru.getEtudiantId(), ru.getMoyenne(), ru.isValide(), ru.getCreditsAcquis(),
                    ru.getUeId(), ru.isCompense());
        } else if (r instanceof ResultatSemestre rsem) {
            id = executeInsertAndReturnId(
                    "INSERT INTO resultat (type_resultat, etudiant_id, moyenne, valide, credits_acquis, "
                            + "semestre_id, decision_academique) VALUES ('SEMESTRE', ?, ?, ?, ?, ?, ?)",
                    rsem.getEtudiantId(), rsem.getMoyenne(), rsem.isValide(), rsem.getCreditsAcquis(),
                    rsem.getSemestreId(), (rsem.getDecision() == null) ? null : rsem.getDecision().name());
        } else {
            throw new IllegalArgumentException("Type de résultat non géré : " + r.getClass().getName());
        }
        r.setId(id);
        return r;
    }

    @Override
    public void update(Resultat r) throws SQLException {
        if (r instanceof ResultatModule rm) {
            executeUpdate(
                    "UPDATE resultat SET etudiant_id = ?, moyenne = ?, valide = ?, credits_acquis = ?, "
                            + "module_id = ?, session_examen = ? WHERE id = ?",
                    rm.getEtudiantId(), rm.getMoyenne(), rm.isValide(), rm.getCreditsAcquis(),
                    rm.getModuleId(), (rm.getSession() == null) ? null : rm.getSession().name(), rm.getId());
        } else if (r instanceof ResultatUE ru) {
            executeUpdate(
                    "UPDATE resultat SET etudiant_id = ?, moyenne = ?, valide = ?, credits_acquis = ?, "
                            + "ue_id = ?, compense = ? WHERE id = ?",
                    ru.getEtudiantId(), ru.getMoyenne(), ru.isValide(), ru.getCreditsAcquis(),
                    ru.getUeId(), ru.isCompense(), ru.getId());
        } else if (r instanceof ResultatSemestre rsem) {
            executeUpdate(
                    "UPDATE resultat SET etudiant_id = ?, moyenne = ?, valide = ?, credits_acquis = ?, "
                            + "semestre_id = ?, decision_academique = ? WHERE id = ?",
                    rsem.getEtudiantId(), rsem.getMoyenne(), rsem.isValide(), rsem.getCreditsAcquis(),
                    rsem.getSemestreId(), (rsem.getDecision() == null) ? null : rsem.getDecision().name(),
                    rsem.getId());
        } else {
            throw new IllegalArgumentException("Type de résultat non géré : " + r.getClass().getName());
        }
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM resultat WHERE id = ?", id);
    }

    // ---------- Lecture ----------

    @Override
    public Optional<Resultat> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE id = ?", id);
    }

    @Override
    public List<Resultat> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY id");
    }

    @Override
    public List<ResultatModule> findResultatsModulesByEtudiant(Long etudiantId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE etudiant_id = ? AND type_resultat = 'MODULE' ORDER BY id",
                etudiantId)
                .stream().map(r -> (ResultatModule) r).toList();
    }

    @Override
    public List<ResultatUE> findResultatsUEByEtudiant(Long etudiantId) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE etudiant_id = ? AND type_resultat = 'UE' ORDER BY id",
                etudiantId)
                .stream().map(r -> (ResultatUE) r).toList();
    }

    @Override
    public Optional<ResultatSemestre> findResultatSemestre(Long etudiantId, Long semestreId) throws SQLException {
        return queryForObject(
                SELECT_BASE + " WHERE etudiant_id = ? AND semestre_id = ? AND type_resultat = 'SEMESTRE'",
                etudiantId, semestreId)
                .map(r -> (ResultatSemestre) r);
    }
}