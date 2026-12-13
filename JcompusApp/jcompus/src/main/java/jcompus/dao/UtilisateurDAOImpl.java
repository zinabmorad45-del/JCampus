package jcompus.dao;

import jcompus.model.Administrateur;
import jcompus.model.Enseignant;
import jcompus.model.Etudiant;
import jcompus.model.Responsable;
import jcompus.model.Role;
import jcompus.model.Utilisateur;
import jcompus.model.enums.RoleType;
import jcompus.model.enums.StatutParcours;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Implémentation JDBC de UtilisateurDAO.
 * Tous les types d'utilisateurs sont dans la table "utilisateur",
 * distingués par la colonne type_utilisateur (ADMIN, ETUDIANT, ENSEIGNANT, RESPONSABLE).
 * Aucune règle métier ici : uniquement de la lecture / écriture SQL.
 */
public class UtilisateurDAOImpl extends AbstractJdbcDAO<Utilisateur, Long> implements UtilisateurDAO {

    /** Jointure avec role pour récupérer le nom du rôle (colonne role_nom). */
    private static final String SELECT_BASE =
            "SELECT u.*, r.nom AS role_nom FROM utilisateur u JOIN role r ON u.role_id = r.id";

    private static final String INSERT_SQL =
            "INSERT INTO utilisateur (type_utilisateur, nom, prenom, date_naissance, adresse, email, "
                    + "telephone, mot_de_passe_hash, role_id, actif, niveau_acces, numero_etudiant, "
                    + "statut_academique, grade, specialite, domaine_expertise, fonction) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_SQL =
            "UPDATE utilisateur SET nom = ?, prenom = ?, date_naissance = ?, adresse = ?, email = ?, "
                    + "telephone = ?, mot_de_passe_hash = ?, role_id = ?, actif = ?, niveau_acces = ?, "
                    + "numero_etudiant = ?, statut_academique = ?, grade = ?, specialite = ?, "
                    + "domaine_expertise = ?, fonction = ? WHERE id = ?";

    // ------------------------------------------------------------------
    // GenericDAO
    // ------------------------------------------------------------------

    @Override
    public Utilisateur save(Utilisateur utilisateur) throws SQLException {
        Object[] params = concat(
                new Object[]{typeDe(utilisateur)},
                champsCommuns(utilisateur),
                champsSpecifiques(utilisateur));
        Long id = executeInsertAndReturnId(INSERT_SQL, params);
        utilisateur.setId(id);
        return utilisateur;
    }

    @Override
    public void update(Utilisateur utilisateur) throws SQLException {
        Object[] params = concat(
                champsCommuns(utilisateur),
                champsSpecifiques(utilisateur),
                new Object[]{utilisateur.getId()});
        executeUpdate(UPDATE_SQL, params);
    }

    @Override
    public void delete(Long id) throws SQLException {
        executeUpdate("DELETE FROM utilisateur WHERE id = ?", id);
    }

    @Override
    public Optional<Utilisateur> findById(Long id) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE u.id = ?", id);
    }

    @Override
    public List<Utilisateur> findAll() throws SQLException {
        return queryForList(SELECT_BASE + " ORDER BY u.id");
    }

    // ------------------------------------------------------------------
    // Méthodes spécifiques à UtilisateurDAO
    // ------------------------------------------------------------------

    @Override
    public Optional<Utilisateur> findByEmail(String email) throws SQLException {
        return queryForObject(SELECT_BASE + " WHERE u.email = ?", email);
    }

    @Override
    public List<Utilisateur> findByRole(RoleType roleType) throws SQLException {
        return queryForList(SELECT_BASE + " WHERE r.nom = ? ORDER BY u.id", roleType.name());
    }

    @Override
    public void setActif(Long utilisateurId, boolean actif) throws SQLException {
        executeUpdate("UPDATE utilisateur SET actif = ? WHERE id = ?", actif, utilisateurId);
    }

    // ------------------------------------------------------------------
    // Conversion ligne SQL -> objet Java
    // ------------------------------------------------------------------

    @Override
    protected Utilisateur mapRow(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        String nom = rs.getString("nom");
        String prenom = rs.getString("prenom");
        Date dateSql = rs.getDate("date_naissance");
        LocalDate dateNaissance = (dateSql != null) ? dateSql.toLocalDate() : null;
        String adresse = rs.getString("adresse");
        String email = rs.getString("email");
        String telephone = rs.getString("telephone");
        String hash = rs.getString("mot_de_passe_hash");
        boolean actif = rs.getBoolean("actif");

        // Rôle (sans les permissions : elles sont chargées par RoleDAO si besoin)
        Role role = new Role(rs.getLong("role_id"), RoleType.valueOf(rs.getString("role_nom")));

        String type = rs.getString("type_utilisateur");
        switch (type) {
            case "ETUDIANT": {
                String statut = rs.getString("statut_academique");
                StatutParcours statutParcours = (statut != null) ? StatutParcours.valueOf(statut) : null;
                return new Etudiant(id, nom, prenom, dateNaissance, adresse, email, telephone,
                        hash, role, actif, rs.getString("numero_etudiant"), statutParcours);
            }
            case "ENSEIGNANT":
                return new Enseignant(id, nom, prenom, dateNaissance, adresse, email, telephone,
                        hash, role, actif, rs.getString("grade"), rs.getString("specialite"),
                        rs.getString("domaine_expertise"));
            case "RESPONSABLE":
                return new Responsable(id, nom, prenom, dateNaissance, adresse, email, telephone,
                        hash, role, actif, rs.getString("fonction"));
            case "ADMIN":
                return new Administrateur(id, nom, prenom, dateNaissance, adresse, email, telephone,
                        hash, role, actif, lireNiveauAcces(rs.getString("niveau_acces")));
            default:
                throw new SQLException("Type d'utilisateur inconnu : " + type);
        }
    }

    // ------------------------------------------------------------------
    // Utilitaires privés
    // ------------------------------------------------------------------

    /** La colonne niveau_acces est un VARCHAR en base, mais un int dans Administrateur. */
    private int lireNiveauAcces(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(valeur.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String typeDe(Utilisateur u) {
        if (u instanceof Etudiant) return "ETUDIANT";
        if (u instanceof Enseignant) return "ENSEIGNANT";
        if (u instanceof Responsable) return "RESPONSABLE";
        if (u instanceof Administrateur) return "ADMIN";
        throw new IllegalArgumentException("Type d'utilisateur non géré : " + u.getClass().getName());
    }

    /** Champs présents dans tous les types, dans l'ordre des colonnes SQL. */
    private Object[] champsCommuns(Utilisateur u) {
        Long roleId = (u.getRole() != null) ? u.getRole().getIdRole() : null;
        return new Object[]{
                u.getNom(), u.getPrenom(), u.getDateNaissance(), u.getAdresse(), u.getEmail(),
                u.getTelephone(), u.getMotDePasseHash(), roleId, u.isActif()
        };
    }

    /**
     * Champs propres à chaque sous-classe, dans l'ordre :
     * niveau_acces, numero_etudiant, statut_academique, grade, specialite, domaine_expertise, fonction.
     * Les colonnes qui ne concernent pas le type restent à NULL.
     */
    private Object[] champsSpecifiques(Utilisateur u) {
        String niveauAcces = null;
        String numeroEtudiant = null;
        String statutAcademique = null;
        String grade = null;
        String specialite = null;
        String domaineExpertise = null;
        String fonction = null;

        if (u instanceof Administrateur) {
            niveauAcces = String.valueOf(((Administrateur) u).getNiveauAcces());
        } else if (u instanceof Etudiant) {
            Etudiant e = (Etudiant) u;
            numeroEtudiant = e.getNumeroEtudiant();
            statutAcademique = (e.getStatutAcademique() != null) ? e.getStatutAcademique().name() : null;
        } else if (u instanceof Enseignant) {
            Enseignant ens = (Enseignant) u;
            grade = ens.getGrade();
            specialite = ens.getSpecialite();
            domaineExpertise = ens.getDomaineExpertise();
        } else if (u instanceof Responsable) {
            fonction = ((Responsable) u).getFonction();
        }

        return new Object[]{niveauAcces, numeroEtudiant, statutAcademique, grade,
                specialite, domaineExpertise, fonction};
    }

    private Object[] concat(Object[]... parts) {
        return Stream.of(parts).flatMap(Arrays::stream).toArray();
    }
}
