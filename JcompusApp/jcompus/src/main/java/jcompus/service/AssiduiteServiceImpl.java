package jcompus.service;

import jcompus.dao.AbsenceDAO;
import jcompus.dao.JustificatifAbsenceDAO;
import jcompus.dao.SeanceDAO;
import jcompus.exception.JcompusException;
import jcompus.model.Absence;
import jcompus.model.JustificatifAbsence;
import jcompus.model.Seance;
import jcompus.model.enums.StatutDemande;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;
import jcompus.service.AssiduiteService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class AssiduiteServiceImpl implements AssiduiteService {

    public static final int SEUIL_DEFAUT_ABSENCES_NON_JUSTIFIEES = 3;

    private final AbsenceDAO absenceDAO;
    private final JustificatifAbsenceDAO justificatifAbsenceDAO;
    private final SeanceDAO seanceDAO;
    private final JcompusEventBus eventBus;

    public AssiduiteServiceImpl(AbsenceDAO absenceDAO,
                                JustificatifAbsenceDAO justificatifAbsenceDAO,
                                SeanceDAO seanceDAO) {
        this.absenceDAO = absenceDAO;
        this.justificatifAbsenceDAO = justificatifAbsenceDAO;
        this.seanceDAO = seanceDAO;
        this.eventBus = JcompusEventBus.getInstance();
    }

    @Override
    public Absence enregistrerAbsence(Long etudiantId, Long seanceId) throws JcompusException {
        if (etudiantId == null || seanceId == null) {
            throw new JcompusException("L'identifiant de l'étudiant et celui de la séance sont obligatoires.");
        }

        try {
            // 1. Vérifier que la séance existe et récupérer sa date exacte
            Seance seance = seanceDAO.findById(seanceId)
                    .orElseThrow(() -> new JcompusException("Séance introuvable avec l'ID : " + seanceId));

            // 2. Empêcher les doublons d'absence pour (etudiantId, seanceId) via Stream
            boolean dejaEnregistree = absenceDAO.findBySeanceId(seanceId).stream()
                    .anyMatch(a -> etudiantId.equals(a.getEtudiantId()));

            if (dejaEnregistree) {
                throw new JcompusException("Cet étudiant est déjà marqué absent pour cette séance.");
            }

            LocalDate dateAbsence = seance.getDate() != null ? seance.getDate() : LocalDate.now();
            Absence nouvelleAbsence = new Absence(null, etudiantId, seanceId, dateAbsence, false);
            Absence saved = absenceDAO.save(nouvelleAbsence);

            // 3. Notification réactive
            eventBus.publish(new JcompusEvent(
                    "ABSENCE_ENREGISTREE",
                    "Nouvelle absence enregistrée pour l'étudiant #" + etudiantId + " (séance #" + seanceId + ")",
                    etudiantId
            ));

            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors de l'enregistrement de l'absence.", e);
        }
    }

    @Override
    public List<Absence> getAbsencesEtudiant(Long etudiantId) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("L'identifiant de l'étudiant est obligatoire.");
        }

        try {
            return absenceDAO.findByEtudiantId(etudiantId).stream()
                    .sorted(Comparator.comparing(
                            Absence::getDateAbsence,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ))
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des absences de l'étudiant.", e);
        }
    }

    @Override
    public List<Absence> getAbsencesSeance(Long seanceId) throws JcompusException {
        if (seanceId == null) {
            throw new JcompusException("L'identifiant de la séance est obligatoire.");
        }

        try {
            return absenceDAO.findBySeanceId(seanceId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des absences de la séance.", e);
        }
    }

    @Override
    public JustificatifAbsence deposerJustificatif(Long absenceId, String cheminDocument, String commentaire) throws JcompusException {
        if (absenceId == null) {
            throw new JcompusException("L'identifiant de l'absence est obligatoire.");
        }
        if (cheminDocument == null || cheminDocument.isBlank()) {
            throw new JcompusException("Le chemin du document justificatif est obligatoire.");
        }

        try {
            // 1. Vérifier l'existence de l'absence
            Absence absence = absenceDAO.findById(absenceId)
                    .orElseThrow(() -> new JcompusException("Absence introuvable avec l'ID : " + absenceId));

            if (absence.isJustifiee()) {
                throw new JcompusException("Cette absence est déjà marquée comme justifiée.");
            }

            // 2. Vérifier qu'un justificatif n'a pas déjà été déposé pour cette absence
            Optional<JustificatifAbsence> existant = justificatifAbsenceDAO.findByAbsenceId(absenceId);
            if (existant.isPresent()) {
                throw new JcompusException("Un justificatif a déjà été déposé pour cette absence (statut : "
                        + existant.get().getStatut() + ").");
            }

            JustificatifAbsence justificatif = new JustificatifAbsence(absenceId, cheminDocument.trim(), commentaire);
            JustificatifAbsence saved = justificatifAbsenceDAO.save(justificatif);

            eventBus.publish(new JcompusEvent(
                    "JUSTIFICATIF_DEPOSE",
                    "Nouveau justificatif déposé pour l'absence #" + absenceId,
                    saved.getId()
            ));

            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors du dépôt du justificatif d'absence.", e);
        }
    }

    @Override
    public void traiterJustificatif(Long justificatifId, StatutDemande decision) throws JcompusException {
        if (justificatifId == null || decision == null) {
            throw new JcompusException("L'identifiant du justificatif et la décision sont obligatoires.");
        }
        if (decision == StatutDemande.EN_ATTENTE) {
            throw new JcompusException("La décision doit être ACCEPTEE ou REFUSEE.");
        }

        try {
            JustificatifAbsence justificatif = justificatifAbsenceDAO.findById(justificatifId)
                    .orElseThrow(() -> new JcompusException("Justificatif introuvable avec l'ID : " + justificatifId));

            if (justificatif.getStatut() != StatutDemande.EN_ATTENTE) {
                throw new JcompusException("Ce justificatif a déjà été traité (statut actuel : "
                        + justificatif.getStatut() + ").");
            }

            // Mise à jour via les DAOs
            justificatifAbsenceDAO.updateStatut(justificatifId, decision);
            boolean estJustifiee = (decision == StatutDemande.ACCEPTEE);
            absenceDAO.marquerJustifiee(justificatif.getAbsenceId(), estJustifiee);

            // Récupérer l'absence pour cibler l'étudiant dans la notification réactive
            Long cibleId = absenceDAO.findById(justificatif.getAbsenceId())
                    .map(Absence::getEtudiantId)
                    .orElse(justificatifId);

            eventBus.publish(new JcompusEvent(
                    "JUSTIFICATIF_TRAITE",
                    "Votre justificatif d'absence #" + justificatifId + " a été "
                            + (estJustifiee ? "accepté." : "refusé."),
                    cibleId
            ));
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors du traitement du justificatif.", e);
        }
    }

    @Override
    public List<JustificatifAbsence> getJustificatifsEnAttente() throws JcompusException {
        try {
            return justificatifAbsenceDAO.findByStatut(StatutDemande.EN_ATTENTE);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des justificatifs en attente.", e);
        }
    }

    @Override
    public Optional<JustificatifAbsence> getJustificatifParAbsence(Long absenceId) throws JcompusException {
        if (absenceId == null) {
            throw new JcompusException("L'identifiant de l'absence est obligatoire.");
        }

        try {
            return justificatifAbsenceDAO.findByAbsenceId(absenceId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération du justificatif.", e);
        }
    }

    @Override
    public long compterAbsencesNonJustifiees(Long etudiantId) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("L'identifiant de l'étudiant est obligatoire.");
        }

        try {
            return absenceDAO.findByEtudiantId(etudiantId).stream()
                    .filter(absence -> !absence.isJustifiee())
                    .count();
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors du calcul des absences non justifiées.", e);
        }
    }

    @Override
    public boolean estEligibleExamen(Long etudiantId, Long moduleId, int seuilMaxAbsencesNonJustifiees) throws JcompusException {
        if (etudiantId == null || moduleId == null) {
            throw new JcompusException("L'identifiant de l'étudiant et celui du module sont obligatoires.");
        }
        if (seuilMaxAbsencesNonJustifiees < 0) {
            throw new JcompusException("Le seuil maximal d'absences ne peut pas être négatif.");
        }

        try {
            // Récupération des IDs des séances du module via Stream
            Set<Long> seanceIdsDuModule = seanceDAO.findByModuleId(moduleId).stream()
                    .map(Seance::getId)
                    .collect(Collectors.toSet());

            // Comptage des absences non justifiées de l'étudiant sur ces séances via Stream
            long absencesNonJustifieesModule = absenceDAO.findByEtudiantId(etudiantId).stream()
                    .filter(absence -> !absence.isJustifiee())
                    .filter(absence -> seanceIdsDuModule.contains(absence.getSeanceId()))
                    .count();

            return absencesNonJustifieesModule <= seuilMaxAbsencesNonJustifiees;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification d'éligibilité à l'examen.", e);
        }
    }

    @Override
    public boolean estEligibleExamen(Long etudiantId, Long moduleId) throws JcompusException {
        return estEligibleExamen(etudiantId, moduleId, SEUIL_DEFAUT_ABSENCES_NON_JUSTIFIEES);
    }
}