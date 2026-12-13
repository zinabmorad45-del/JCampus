package jcompus.service;

import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class FormationServiceImpl implements FormationService {

    private final FormationDAO formationDAO;
    private final NiveauDAO niveauDAO;
    private final SemestreDAO semestreDAO;
    private final UniteEnseignementDAO ueDAO;
    private final HistoriqueProgrammeDAO historiqueDAO;

    // Constructeur sans argument - instancie de vraies implémentations
    public FormationServiceImpl() {
        this(new FormationDAOImpl(), new NiveauDAOImpl(), new SemestreDAOImpl(),
             new UniteEnseignementDAOImpl(), new HistoriqueProgrammeDAOImpl());
    }

    // Constructeur complet pour injection de dépendances (tests)
    FormationServiceImpl(FormationDAO formationDAO, NiveauDAO niveauDAO,
                         SemestreDAO semestreDAO, UniteEnseignementDAO ueDAO,
                         HistoriqueProgrammeDAO historiqueDAO) {
        this.formationDAO = formationDAO;
        this.niveauDAO = niveauDAO;
        this.semestreDAO = semestreDAO;
        this.ueDAO = ueDAO;
        this.historiqueDAO = historiqueDAO;
    }

    @Override
    public Formation creerFormation(Formation formation) throws JcompusException {
        validerFormation(formation, true);
        try {
            if (formationDAO.findByCode(formation.getCode()).isPresent()) {
                throw new JcompusException("Le code formation '" + formation.getCode() + "' existe déjà.");
            }
            Formation saved = formationDAO.save(formation);
            try {
                enregistrerHistorique(saved.getId(), saved.getCode(), "FORMATION",
                    "Création de la formation " + saved.getCode() + " (" + saved.getIntitule() + ")");
            } catch (JcompusException e) {
                throw new JcompusException("Formation enregistrée, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création de la formation : " + e.getMessage(), e);
        }
    }

    @Override
    public void modifierFormation(Formation formation, String anneeUniversitaire, String descriptionModif) throws JcompusException {
        if (formation == null) throw new JcompusException("La formation ne peut pas être null.");
        if (formation.getId() == null) throw new JcompusException("L'ID de la formation est obligatoire pour la modification.");
        if (anneeUniversitaire == null || anneeUniversitaire.isBlank())
            throw new JcompusException("L'année universitaire est obligatoire pour l'historique.");
        if (descriptionModif == null || descriptionModif.isBlank())
            throw new JcompusException("La description de la modification est obligatoire.");

        validerFormation(formation, false);
        try {
            if (formationDAO.findById(formation.getId()).isEmpty()) {
                throw new JcompusException("La formation avec l'ID " + formation.getId() + " n'existe pas.");
            }
            Optional<Formation> sameCode = formationDAO.findByCode(formation.getCode());
            if (sameCode.isPresent() && !sameCode.get().getId().equals(formation.getId())) {
                throw new JcompusException("Le code formation '" + formation.getCode() + "' est déjà utilisé par une autre formation.");
            }
            formationDAO.update(formation);
            try {
                enregistrerHistorique(formation.getId(), formation.getCode(), "FORMATION", descriptionModif, anneeUniversitaire);
            } catch (JcompusException e) {
                throw new JcompusException("Formation modifiée, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la modification de la formation : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Formation> listerFormations() throws JcompusException {
        try {
            return formationDAO.findAll();
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des formations : " + e.getMessage(), e);
        }
    }

    @Override
    public Niveau ajouterNiveau(Niveau niveau) throws JcompusException {
        validerNiveau(niveau, true);
        try {
            // Vérifier que la formation parente existe
            if (formationDAO.findById(niveau.getFormationId()).isEmpty()) {
                throw new JcompusException("La formation parente (ID: " + niveau.getFormationId() + ") n'existe pas.");
            }
            // Vérifier unicité du numéro au sein de la formation
            List<Niveau> existants = niveauDAO.findByFormation(niveau.getFormationId());
            for (Niveau n : existants) {
                if (n.getNumero() == niveau.getNumero()) {
                    throw new JcompusException("Un niveau avec le numéro " + niveau.getNumero() + " existe déjà pour cette formation.");
                }
            }
            Niveau saved = niveauDAO.save(niveau);
            try {
                Formation f = formationDAO.findById(niveau.getFormationId()).orElseThrow();
                enregistrerHistorique(f.getId(), f.getCode(), "NIVEAU",
                    "Création du niveau " + saved.getNumero() + " (" + saved.getIntitule() + ") pour la formation " + f.getCode());
            } catch (JcompusException e) {
                throw new JcompusException("Niveau enregistré, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création du niveau : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Niveau> getNiveauxParFormation(Long formationId) throws JcompusException {
        if (formationId == null) throw new JcompusException("L'ID de la formation est obligatoire.");
        try {
            if (formationDAO.findById(formationId).isEmpty()) {
                throw new JcompusException("Formation inexistante : " + formationId);
            }
            return niveauDAO.findByFormation(formationId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des niveaux : " + e.getMessage(), e);
        }
    }

    @Override
    public Semestre ajouterSemestre(Semestre semestre) throws JcompusException {
        validerSemestre(semestre, true);
        try {
            // Vérifier que le niveau parent existe
            Optional<Niveau> niveauOpt = niveauDAO.findById(semestre.getNiveauId());
            if (niveauOpt.isEmpty()) {
                throw new JcompusException("Le niveau parent (ID: " + semestre.getNiveauId() + ") n'existe pas.");
            }
            Niveau niveau = niveauOpt.get();
            // Vérifier unicité du numéro au sein du niveau
            List<Semestre> existants = semestreDAO.findByNiveau(semestre.getNiveauId());
            for (Semestre s : existants) {
                if (s.getNumero() == semestre.getNumero()) {
                    throw new JcompusException("Un semestre avec le numéro " + semestre.getNumero() + " existe déjà pour ce niveau.");
                }
            }
            Semestre saved = semestreDAO.save(semestre);
            try {
                Formation f = formationDAO.findById(niveau.getFormationId()).orElseThrow();
                enregistrerHistorique(f.getId(), f.getCode(), "SEMESTRE",
                    "Création du semestre " + saved.getNumero() + " (" + saved.getAnneeUniversitaire() + ") pour le niveau " + niveau.getNumero(),
                    saved.getAnneeUniversitaire());
            } catch (JcompusException e) {
                throw new JcompusException("Semestre enregistré, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création du semestre : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Semestre> getSemestresParNiveau(Long niveauId) throws JcompusException {
        if (niveauId == null) throw new JcompusException("L'ID du niveau est obligatoire.");
        try {
            if (niveauDAO.findById(niveauId).isEmpty()) {
                throw new JcompusException("Niveau inexistant : " + niveauId);
            }
            return semestreDAO.findByNiveau(niveauId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des semestres : " + e.getMessage(), e);
        }
    }

    @Override
    public UniteEnseignement ajouterUE(UniteEnseignement ue) throws JcompusException {
        validerUE(ue, true);
        try {
            // Vérifier que le semestre parent existe
            Optional<Semestre> semestreOpt = semestreDAO.findById(ue.getSemestreId());
            if (semestreOpt.isEmpty()) {
                throw new JcompusException("Le semestre parent (ID: " + ue.getSemestreId() + ") n'existe pas.");
            }
            Semestre semestre = semestreOpt.get();
            // Vérifier unicité du code d'UE (globalement unique en base)
            if (ueDAO.findByCode(ue.getCode()).isPresent()) {
                throw new JcompusException("Le code UE '" + ue.getCode() + "' existe déjà.");
            }
            UniteEnseignement saved = ueDAO.save(ue);
            try {
                Niveau niveau = niveauDAO.findById(semestre.getNiveauId()).orElseThrow();
                Formation f = formationDAO.findById(niveau.getFormationId()).orElseThrow();
                enregistrerHistorique(f.getId(), f.getCode(), "UE",
                    "Création de l'UE " + saved.getCode() + " (" + saved.getIntitule() + ") pour le semestre " + semestre.getNumero(),
                    semestre.getAnneeUniversitaire());
            } catch (JcompusException e) {
                throw new JcompusException("UE enregistrée, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création de l'UE : " + e.getMessage(), e);
        }
    }

    @Override
    public List<UniteEnseignement> getUEsParSemestre(Long semestreId) throws JcompusException {
        if (semestreId == null) throw new JcompusException("L'ID du semestre est obligatoire.");
        try {
            if (semestreDAO.findById(semestreId).isEmpty()) {
                throw new JcompusException("Semestre inexistant : " + semestreId);
            }
            return ueDAO.findBySemestre(semestreId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des UE : " + e.getMessage(), e);
        }
    }

    @Override
    public List<HistoriqueProgramme> getHistoriqueProgramme(Long formationId) throws JcompusException {
        if (formationId == null) throw new JcompusException("L'ID de la formation est obligatoire.");
        try {
            if (formationDAO.findById(formationId).isEmpty()) {
                throw new JcompusException("Formation inexistante : " + formationId);
            }
            return historiqueDAO.findByFormation(formationId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération de l'historique : " + e.getMessage(), e);
        }
    }

    // ==================== MÉTHODES DE SUPPRESSION (non dans l'interface, mais utiles pour tests) ====================

    /**
     * Supprime une formation si elle n'a pas d'enfants (niveaux).
     * Ne fait PAS partie de l'interface FormationService.
     */
    public void supprimerFormation(Long formationId) throws JcompusException {
        if (formationId == null) throw new JcompusException("L'ID de la formation est obligatoire.");
        try {
            Formation formation = formationDAO.findById(formationId)
                .orElseThrow(() -> new JcompusException("Formation inexistante : " + formationId));
            // Vérifier s'il y a des niveaux enfants
            List<Niveau> niveaux = niveauDAO.findByFormation(formationId);
            if (!niveaux.isEmpty()) {
                throw new JcompusException("Impossible de supprimer la formation : elle contient " + niveaux.size() + " niveau(x).");
            }
            formationDAO.delete(formationId);
            try {
                enregistrerHistorique(formationId, formation.getCode(), "FORMATION",
                    "Suppression de la formation " + formation.getCode());
            } catch (JcompusException e) {
                throw new JcompusException("Formation supprimée, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la suppression de la formation : " + e.getMessage(), e);
        }
    }

    /**
     * Supprime un niveau s'il n'a pas d'enfants (semestres).
     */
    public void supprimerNiveau(Long niveauId) throws JcompusException {
        if (niveauId == null) throw new JcompusException("L'ID du niveau est obligatoire.");
        try {
            Niveau niveau = niveauDAO.findById(niveauId)
                .orElseThrow(() -> new JcompusException("Niveau inexistant : " + niveauId));
            List<Semestre> semestres = semestreDAO.findByNiveau(niveauId);
            if (!semestres.isEmpty()) {
                throw new JcompusException("Impossible de supprimer le niveau : il contient " + semestres.size() + " semestre(s).");
            }
            Long formationId = niveau.getFormationId();
            String formationCode = formationDAO.findById(formationId).map(Formation::getCode).orElse("?");
            niveauDAO.delete(niveauId);
            try {
                enregistrerHistorique(formationId, formationCode, "NIVEAU",
                    "Suppression du niveau " + niveau.getNumero() + " (" + niveau.getIntitule() + ")");
            } catch (JcompusException e) {
                throw new JcompusException("Niveau supprimé, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la suppression du niveau : " + e.getMessage(), e);
        }
    }

    /**
     * Supprime un semestre s'il n'a pas d'enfants (UE).
     */
    public void supprimerSemestre(Long semestreId) throws JcompusException {
        if (semestreId == null) throw new JcompusException("L'ID du semestre est obligatoire.");
        try {
            Semestre semestre = semestreDAO.findById(semestreId)
                .orElseThrow(() -> new JcompusException("Semestre inexistant : " + semestreId));
            List<UniteEnseignement> ues = ueDAO.findBySemestre(semestreId);
            if (!ues.isEmpty()) {
                throw new JcompusException("Impossible de supprimer le semestre : il contient " + ues.size() + " UE(s).");
            }
            Long niveauId = semestre.getNiveauId();
            Niveau niveau = niveauDAO.findById(niveauId).orElseThrow();
            Long formationId = niveau.getFormationId();
            String formationCode = formationDAO.findById(formationId).map(Formation::getCode).orElse("?");
            semestreDAO.delete(semestreId);
            try {
                enregistrerHistorique(formationId, formationCode, "SEMESTRE",
                    "Suppression du semestre " + semestre.getNumero() + " (" + semestre.getAnneeUniversitaire() + ")");
            } catch (JcompusException e) {
                throw new JcompusException("Semestre supprimé, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la suppression du semestre : " + e.getMessage(), e);
        }
    }

    /**
     * Supprime une UE si elle n'a pas d'enfants (modules - vérifié via DAO futur).
     * Pour l'instant, on refuse si des modules existent (à implémenter quand ModuleDAO aura findByUE).
     */
    public void supprimerUE(Long ueId) throws JcompusException {
        if (ueId == null) throw new JcompusException("L'ID de l'UE est obligatoire.");
        try {
            UniteEnseignement ue = ueDAO.findById(ueId)
                .orElseThrow(() -> new JcompusException("UE inexistante : " + ueId));
            // TODO: vérifier modules quand le DAO sera disponible
            // Pour l'instant on autorise la suppression
            Long semestreId = ue.getSemestreId();
            Semestre semestre = semestreDAO.findById(semestreId).orElseThrow();
            Long niveauId = semestre.getNiveauId();
            Niveau niveau = niveauDAO.findById(niveauId).orElseThrow();
            Long formationId = niveau.getFormationId();
            String formationCode = formationDAO.findById(formationId).map(Formation::getCode).orElse("?");
            ueDAO.delete(ueId);
            try {
                enregistrerHistorique(formationId, formationCode, "UE",
                    "Suppression de l'UE " + ue.getCode() + " (" + ue.getIntitule() + ")");
            } catch (JcompusException e) {
                throw new JcompusException("UE supprimée, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la suppression de l'UE : " + e.getMessage(), e);
        }
    }

    // ==================== VALIDATIONS ====================

    private void validerFormation(Formation formation, boolean creation) throws JcompusException {
        if (formation == null) throw new JcompusException("La formation ne peut pas être null.");
        if (formation.getCode() == null || formation.getCode().isBlank())
            throw new JcompusException("Le code de la formation est obligatoire.");
        if (formation.getIntitule() == null || formation.getIntitule().isBlank())
            throw new JcompusException("L'intitulé de la formation est obligatoire.");
        if (formation.getDiplome() == null || formation.getDiplome().isBlank())
            throw new JcompusException("Le diplôme de la formation est obligatoire.");
        // regleCompensation peut être null
    }

    private void validerNiveau(Niveau niveau, boolean creation) throws JcompusException {
        if (niveau == null) throw new JcompusException("Le niveau ne peut pas être null.");
        if (niveau.getFormationId() == null)
            throw new JcompusException("L'ID de la formation parente est obligatoire.");
        if (niveau.getNumero() <= 0)
            throw new JcompusException("Le numéro du niveau doit être supérieur à 0.");
        if (niveau.getIntitule() == null || niveau.getIntitule().isBlank())
            throw new JcompusException("L'intitulé du niveau est obligatoire.");
    }

    private void validerSemestre(Semestre semestre, boolean creation) throws JcompusException {
        if (semestre == null) throw new JcompusException("Le semestre ne peut pas être null.");
        if (semestre.getNiveauId() == null)
            throw new JcompusException("L'ID du niveau parent est obligatoire.");
        if (semestre.getNumero() <= 0)
            throw new JcompusException("Le numéro du semestre doit être supérieur à 0.");
        if (semestre.getDateDebut() == null)
            throw new JcompusException("La date de début du semestre est obligatoire.");
        if (semestre.getDateFin() == null)
            throw new JcompusException("La date de fin du semestre est obligatoire.");
        if (semestre.getDateFin().isBefore(semestre.getDateDebut()))
            throw new JcompusException("La date de fin doit être postérieure ou égale à la date de début.");
        if (semestre.getAnneeUniversitaire() == null || semestre.getAnneeUniversitaire().isBlank())
            throw new JcompusException("L'année universitaire du semestre est obligatoire.");
    }

    private void validerUE(UniteEnseignement ue, boolean creation) throws JcompusException {
        if (ue == null) throw new JcompusException("L'UE ne peut pas être null.");
        if (ue.getSemestreId() == null)
            throw new JcompusException("L'ID du semestre parent est obligatoire.");
        if (ue.getCode() == null || ue.getCode().isBlank())
            throw new JcompusException("Le code de l'UE est obligatoire.");
        if (ue.getIntitule() == null || ue.getIntitule().isBlank())
            throw new JcompusException("L'intitulé de l'UE est obligatoire.");
        if (ue.getCreditsECTS() <= 0)
            throw new JcompusException("Les crédits ECTS doivent être supérieurs à 0.");
        if (ue.getCoefficient() <= 0)
            throw new JcompusException("Le coefficient doit être supérieur à 0.");
    }

    // ==================== HISTORIQUE ====================

    private void enregistrerHistorique(Long formationId, String formationCode, String entite, String description) throws JcompusException {
        enregistrerHistorique(formationId, formationCode, entite, description, "2026-2027");
    }

    private void enregistrerHistorique(Long formationId, String formationCode, String entite, String description, String anneeUniversitaire) throws JcompusException {
        try {
            historiqueDAO.save(new HistoriqueProgramme(formationId, anneeUniversitaire, entite, description));
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de l'enregistrement de l'historique : " + e.getMessage(), e);
        }
    }
}