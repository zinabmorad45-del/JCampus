package jcompus.service;

import jcompus.dao.CalendrierUniversitaireDAO;
import jcompus.dao.GroupeDAO;
import jcompus.dao.SalleDAO;
import jcompus.dao.SeanceDAO;
import jcompus.exception.ConflitHoraireException;
import jcompus.exception.JcompusException;
import jcompus.exception.PlacesEpuiseesException;
import jcompus.model.CalendrierUniversitaire;
import jcompus.model.Groupe;
import jcompus.model.Salle;
import jcompus.model.Seance;
import jcompus.model.enums.TypeActivite;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;
import jcompus.service.PlanningService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class PlanningServiceImpl implements PlanningService {

    private static final Comparator<Seance> CHRONOLOGICAL_ORDER = Comparator
            .comparing(Seance::getDate, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Seance::getHeureDebut, Comparator.nullsLast(Comparator.naturalOrder()));

    private final CalendrierUniversitaireDAO calendrierDAO;
    private final SalleDAO salleDAO;
    private final SeanceDAO seanceDAO;
    private final GroupeDAO groupeDAO;
    private final JcompusEventBus eventBus;

    public PlanningServiceImpl(CalendrierUniversitaireDAO calendrierDAO,
                               SalleDAO salleDAO,
                               SeanceDAO seanceDAO,
                               GroupeDAO groupeDAO) {
        this.calendrierDAO = calendrierDAO;
        this.salleDAO = salleDAO;
        this.seanceDAO = seanceDAO;
        this.groupeDAO = groupeDAO;
        this.eventBus = JcompusEventBus.getInstance();
    }

    @Override
    public CalendrierUniversitaire enregistrerCalendrier(CalendrierUniversitaire calendrier) throws JcompusException {
        if (calendrier == null) {
            throw new JcompusException("Les informations du calendrier universitaire sont obligatoires.");
        }
        if (calendrier.getAnneeUniversitaire() == null || calendrier.getAnneeUniversitaire().isBlank()) {
            throw new JcompusException("L'année universitaire est obligatoire (ex: 2026/2027).");
        }
        if (calendrier.getDebutInscriptions() == null || calendrier.getFinInscriptions() == null
                || calendrier.getDateLimiteDepotNotes() == null) {
            throw new JcompusException("Toutes les dates clés du calendrier universitaire sont obligatoires.");
        }
        if (calendrier.getFinInscriptions().isBefore(calendrier.getDebutInscriptions())) {
            throw new JcompusException("La date de fin des inscriptions doit être postérieure ou égale à la date de début.");
        }

        try {
            Optional<CalendrierUniversitaire> existant =
                    calendrierDAO.findByAnneeUniversitaire(calendrier.getAnneeUniversitaire().trim());

            if (calendrier.getId() == null) {
                if (existant.isPresent()) {
                    throw new JcompusException("Un calendrier existe déjà pour l'année universitaire "
                            + calendrier.getAnneeUniversitaire() + ".");
                }
                calendrier.setAnneeUniversitaire(calendrier.getAnneeUniversitaire().trim());
                return calendrierDAO.save(calendrier);
            } else {
                if (existant.isPresent() && !existant.get().getId().equals(calendrier.getId())) {
                    throw new JcompusException("Conflit : un autre calendrier utilise déjà l'année "
                            + calendrier.getAnneeUniversitaire() + ".");
                }
                calendrier.setAnneeUniversitaire(calendrier.getAnneeUniversitaire().trim());
                calendrierDAO.update(calendrier);
                return calendrier;
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors de l'enregistrement du calendrier universitaire.", e);
        }
    }

    @Override
    public CalendrierUniversitaire getCalendrierParAnnee(String anneeUniversitaire) throws JcompusException {
        if (anneeUniversitaire == null || anneeUniversitaire.isBlank()) {
            throw new JcompusException("L'année universitaire est obligatoire.");
        }

        try {
            return calendrierDAO.findByAnneeUniversitaire(anneeUniversitaire.trim())
                    .orElseThrow(() -> new JcompusException("Aucun calendrier trouvé pour l'année : " + anneeUniversitaire));
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération du calendrier universitaire.", e);
        }
    }

    @Override
    public Salle creerSalle(Salle salle) throws JcompusException {
        if (salle == null || salle.getCodeSalle() == null || salle.getCodeSalle().isBlank()) {
            throw new JcompusException("Le code de la salle est obligatoire.");
        }
        if (salle.getCapaciteAccueil() <= 0) {
            throw new JcompusException("La capacité d'accueil de la salle doit être strictement positive.");
        }

        try {
            String codeNettoye = salle.getCodeSalle().trim();
            if (salleDAO.findByCodeSalle(codeNettoye).isPresent()) {
                throw new JcompusException("Une salle avec le code '" + codeNettoye + "' existe déjà.");
            }
            salle.setCodeSalle(codeNettoye);
            return salleDAO.save(salle);
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors de la création de la salle.", e);
        }
    }

    @Override
    public List<Salle> listerSalles() throws JcompusException {
        try {
            return salleDAO.findAll();
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération de la liste des salles.", e);
        }
    }

    @Override
    public List<Salle> getSallesDisponibles(LocalDate date, LocalTime heureDebut, LocalTime heureFin, int capaciteMin)
            throws JcompusException {
        if (date == null || heureDebut == null || heureFin == null) {
            throw new JcompusException("La date, l'heure de début et l'heure de fin sont obligatoires.");
        }
        if (!heureFin.isAfter(heureDebut)) {
            throw new JcompusException("L'heure de fin doit être strictement postérieure à l'heure de début.");
        }

        try {
            // 1. Identifier les IDs des salles déjà occupées sur ce créneau via Stream
            Set<Long> sallesOccupeesIds = seanceDAO.findAll().stream()
                    .filter(s -> date.equals(s.getDate()))
                    .filter(s -> s.getHeureDebut().isBefore(heureFin) && s.getHeureFin().isAfter(heureDebut))
                    .map(Seance::getSalleId)
                    .collect(Collectors.toSet());

            // 2. Filtrer les salles libres ayant une capacité suffisante via Stream
            return salleDAO.findAll().stream()
                    .filter(salle -> salle.getCapaciteAccueil() >= capaciteMin)
                    .filter(salle -> !sallesOccupeesIds.contains(salle.getId()))
                    .sorted(Comparator.comparingInt(Salle::getCapaciteAccueil))
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la recherche des salles disponibles.", e);
        }
    }

    @Override
    public Seance planifierOuModifierSeance(Seance seance) throws JcompusException {
        validerChampsSeance(seance);

        try {
            // 1. Vérifier que la salle et le groupe existent
            Salle salle = salleDAO.findById(seance.getSalleId())
                    .orElseThrow(() -> new JcompusException("Salle introuvable avec l'ID : " + seance.getSalleId()));

            Groupe groupe = groupeDAO.findById(seance.getGroupeId())
                    .orElseThrow(() -> new JcompusException("Groupe introuvable avec l'ID : " + seance.getGroupeId()));

            // 2. Vérifier la cohérence Groupe <-> Module
            if (!seance.getModuleId().equals(groupe.getModuleId())) {
                throw new JcompusException("Incohérence pédagogique : le groupe " + groupe.getCodeGroupe()
                        + " n'appartient pas au module sélectionné (ID : " + seance.getModuleId() + ").");
            }

            // 3. Vérifier la cohérence Enseignant <-> Groupe (hors examens/soutenances)
            boolean estEvaluationSpeciale = (seance.getTypeActivite() == TypeActivite.EXAMEN
                    || seance.getTypeActivite() == TypeActivite.SOUTENANCE);
            if (!estEvaluationSpeciale
                    && groupe.getEnseignantId() != null
                    && !groupe.getEnseignantId().equals(seance.getEnseignantId())) {
                throw new JcompusException("Incohérence d'affectation : le groupe " + groupe.getCodeGroupe()
                        + " est attribué à un autre enseignant (ID : " + groupe.getEnseignantId() + ").");
            }

            // 4. Vérifier que la capacité de la salle couvre le groupe et ses inscrits
            int nbInscrits = groupeDAO.countEtudiantsInGroupe(groupe.getId());
            if (salle.getCapaciteAccueil() < groupe.getCapaciteAccueil()
                    || salle.getCapaciteAccueil() < nbInscrits) {
                throw new PlacesEpuiseesException("Capacité insuffisante : la salle " + salle.getCodeSalle()
                        + " (" + salle.getCapaciteAccueil() + " places) ne peut pas accueillir le groupe "
                        + groupe.getCodeGroupe() + " (capacité " + groupe.getCapaciteAccueil()
                        + ", inscrits " + nbInscrits + ").");
            }

            // 5. Vérifier l'absence de conflit horaire (salle, enseignant ou groupe)
            boolean conflit = seanceDAO.existeConflitHoraire(
                    seance.getSalleId(),
                    seance.getEnseignantId(),
                    seance.getGroupeId(),
                    seance.getDate(),
                    seance.getHeureDebut(),
                    seance.getHeureFin(),
                    seance.getId()
            );

            if (conflit) {
                throw new ConflitHoraireException("Conflit horaire détecté le " + seance.getDate()
                        + " entre " + seance.getHeureDebut() + " et " + seance.getHeureFin()
                        + " : la salle, l'enseignant ou le groupe est déjà occupé.");
            }

            // 6. Création ou mise à jour + publication d'événement réactif
            boolean estCreation = (seance.getId() == null);
            Seance resultat;
            if (estCreation) {
                resultat = seanceDAO.save(seance);
            } else {
                seanceDAO.findById(seance.getId())
                        .orElseThrow(() -> new JcompusException("Séance introuvable pour modification (ID : " + seance.getId() + ")"));
                seanceDAO.update(seance);
                resultat = seance;
            }

            eventBus.publish(new JcompusEvent(
                    estCreation ? "SEANCE_PLANIFIEE" : "SEANCE_MODIFIEE",
                    "Séance " + resultat.getTypeActivite() + " du " + resultat.getDate()
                            + " (" + resultat.getHeureDebut() + "-" + resultat.getHeureFin() + ") "
                            + (estCreation ? "planifiée." : "modifiée."),
                    resultat.getGroupeId()
            ));

            return resultat;
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors de la planification de la séance.", e);
        }
    }

    @Override
    public void annulerSeance(Long seanceId) throws JcompusException {
        if (seanceId == null) {
            throw new JcompusException("L'identifiant de la séance est obligatoire.");
        }

        try {
            Seance seance = seanceDAO.findById(seanceId)
                    .orElseThrow(() -> new JcompusException("Séance introuvable avec l'ID : " + seanceId));

            seanceDAO.delete(seanceId);

            eventBus.publish(new JcompusEvent(
                    "SEANCE_ANNULEE",
                    "La séance " + seance.getTypeActivite() + " prévue le " + seance.getDate()
                            + " (" + seance.getHeureDebut() + "-" + seance.getHeureFin() + ") a été annulée.",
                    seance.getGroupeId()
            ));
        } catch (SQLException e) {
            throw new JcompusException("Erreur technique lors de l'annulation de la séance.", e);
        }
    }

    @Override
    public List<Seance> getEmploiDuTempsEtudiant(Long etudiantId) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("L'identifiant de l'étudiant est obligatoire.");
        }

        try {
            return seanceDAO.findByEtudiantId(etudiantId).stream()
                    .sorted(CHRONOLOGICAL_ORDER)
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération de l'emploi du temps de l'étudiant.", e);
        }
    }

    @Override
    public List<Seance> getEmploiDuTempsEnseignant(Long enseignantId) throws JcompusException {
        if (enseignantId == null) {
            throw new JcompusException("L'identifiant de l'enseignant est obligatoire.");
        }

        try {
            return seanceDAO.findByEnseignantId(enseignantId).stream()
                    .sorted(CHRONOLOGICAL_ORDER)
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération de l'emploi du temps de l'enseignant.", e);
        }
    }

    @Override
    public List<Seance> getSeancesParGroupe(Long groupeId) throws JcompusException {
        if (groupeId == null) {
            throw new JcompusException("L'identifiant du groupe est obligatoire.");
        }

        try {
            return seanceDAO.findByGroupeId(groupeId).stream()
                    .sorted(CHRONOLOGICAL_ORDER)
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des séances du groupe.", e);
        }
    }

    @Override
    public List<Seance> getSeancesParModule(Long moduleId) throws JcompusException {
        if (moduleId == null) {
            throw new JcompusException("L'identifiant du module est obligatoire.");
        }

        try {
            return seanceDAO.findByModuleId(moduleId).stream()
                    .sorted(CHRONOLOGICAL_ORDER)
                    .collect(Collectors.toList());
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des séances du module.", e);
        }
    }

    @Override
    public List<Seance> getSeancesParSalle(Long salleId) throws JcompusException {
        if (salleId == null) {
            throw new JcompusException("L'identifiant de la salle est obligatoire.");
        }

        try {
            return seanceDAO.findBySalleId(salleId); // Note : ajoute findBySalleId(Long salleId) ou utilise le Stream ci-dessous
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des séances de la salle.", e);
        }
    }

    private void validerChampsSeance(Seance seance) throws JcompusException {
        if (seance == null) {
            throw new JcompusException("Les informations de la séance sont obligatoires.");
        }
        if (seance.getModuleId() == null || seance.getGroupeId() == null
                || seance.getSalleId() == null || seance.getEnseignantId() == null) {
            throw new JcompusException("Le module, le groupe, la salle et l'enseignant sont obligatoires.");
        }
        if (seance.getTypeActivite() == null) {
            throw new JcompusException("Le type d'activité de la séance est obligatoire (CM, TD, TP, EXAMEN, SOUTENANCE).");
        }
        if (seance.getDate() == null || seance.getHeureDebut() == null || seance.getHeureFin() == null) {
            throw new JcompusException("La date, l'heure de début et l'heure de fin de la séance sont obligatoires.");
        }
        if (!seance.getHeureFin().isAfter(seance.getHeureDebut())) {
            throw new JcompusException("L'heure de fin doit être strictement postérieure à l'heure de début.");
        }
    }
}