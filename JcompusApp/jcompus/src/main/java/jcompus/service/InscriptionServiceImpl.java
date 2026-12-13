package jcompus.service;

import jcompus.annotation.Auditable;
import jcompus.dao.DemandeModificationChoixDAO;
import jcompus.dao.InscriptionAdministrativeDAO;
import jcompus.dao.ModuleDAO;
import jcompus.dao.NotificationDAO;
import jcompus.dao.UtilisateurDAO;
import jcompus.exception.JcompusException;
import jcompus.exception.PlacesEpuiseesException;
import jcompus.exception.PrerequisNonValideException;
import jcompus.model.DemandeModificationChoix;
import jcompus.model.Etudiant;
import jcompus.model.InscriptionAdministrative;
import jcompus.model.Module;
import jcompus.model.Notification;
import jcompus.model.Utilisateur;
import jcompus.model.enums.StatutDemande;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;

import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static jcompus.service.Verifications.anneeValide;
import static jcompus.service.Verifications.estVide;

/**
 * Cœur du DS 1 : inscriptions administratives, inscriptions pédagogiques
 * (prérequis avec la Stream API, places disponibles) et demandes de modification de choix.
 *
 * Les DAO ne décident de rien : toutes les règles sont ici.
 */
public class InscriptionServiceImpl implements InscriptionService {

    /**
     * Verrou partagé : empêche deux inscriptions simultanées (dans cette application) de dépasser
     * la capacité d'un module entre la vérification des places et l'enregistrement.
     * Il protège un seul processus ; plusieurs applications sur la même base demanderaient un verrou en base.
     */
    private static final Object VERROU_INSCRIPTION = new Object();

    private final InscriptionAdministrativeDAO inscriptionDAO;
    private final ModuleDAO moduleDAO;
    private final DemandeModificationChoixDAO demandeDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final NotificationDAO notificationDAO;

    public InscriptionServiceImpl(InscriptionAdministrativeDAO inscriptionDAO,
                                  ModuleDAO moduleDAO,
                                  DemandeModificationChoixDAO demandeDAO,
                                  UtilisateurDAO utilisateurDAO,
                                  NotificationDAO notificationDAO) {
        this.inscriptionDAO = inscriptionDAO;
        this.moduleDAO = moduleDAO;
        this.demandeDAO = demandeDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.notificationDAO = notificationDAO;
    }

    // ------------------------------------------------------------------
    // Inscription administrative
    // ------------------------------------------------------------------

    @Auditable(action = "INSCRIPTION_ADMINISTRATIVE")
    @Override
    public InscriptionAdministrative enregistrerInscriptionAdmin(InscriptionAdministrative inscription)
            throws JcompusException {
        if (inscription == null) {
            throw new JcompusException("Aucune inscription à enregistrer.");
        }
        if (inscription.getEtudiantId() == null || inscription.getFormationId() == null) {
            throw new JcompusException("L'étudiant et la formation sont obligatoires.");
        }
        if (!anneeValide(inscription.getAnneeUniversitaire())) {
            throw new JcompusException("Année universitaire invalide (format attendu : 2026-2027).");
        }
        if (inscription.getNiveau() < 1) {
            throw new JcompusException("Le niveau doit être supérieur ou égal à 1.");
        }
        if (inscription.getTypeMouvement() == null) {
            throw new JcompusException("Le type de mouvement est obligatoire.");
        }
        try {
            Utilisateur utilisateur = utilisateurDAO.findById(inscription.getEtudiantId())
                    .orElseThrow(() -> new JcompusException(
                            "Étudiant introuvable (id=" + inscription.getEtudiantId() + ")."));
            if (!(utilisateur instanceof Etudiant)) {
                throw new JcompusException("Seul un étudiant peut être inscrit.");
            }
            if (inscriptionDAO.findByEtudiantAndAnnee(
                    inscription.getEtudiantId(), inscription.getAnneeUniversitaire()).isPresent()) {
                throw new JcompusException("L'étudiant est déjà inscrit administrativement pour "
                        + inscription.getAnneeUniversitaire() + ".");
            }
            return inscriptionDAO.save(inscription);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Override
    public List<InscriptionAdministrative> getHistoriqueParcours(Long etudiantId) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("Étudiant invalide : identifiant manquant.");
        }
        try {
            return inscriptionDAO.findByEtudiantId(etudiantId);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Inscription pédagogique
    // ------------------------------------------------------------------

    @Auditable(action = "INSCRIPTION_PEDAGOGIQUE")
    @Override
    public void soumettreInscriptionPedagogique(Long etudiantId, List<Long> moduleIds, String anneeUniversitaire)
            throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("Étudiant invalide : identifiant manquant.");
        }
        if (moduleIds == null || moduleIds.isEmpty()) {
            throw new JcompusException("Sélectionnez au moins un module.");
        }
        if (!anneeValide(anneeUniversitaire)) {
            throw new JcompusException("Année universitaire invalide (format attendu : 2026-2027).");
        }
        List<Long> ids = moduleIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.size() != moduleIds.size()) {
            throw new JcompusException("La sélection contient un module vide ou en double.");
        }

        synchronized (VERROU_INSCRIPTION) {
            try {
                verifierInscriptionAdministrative(etudiantId, anneeUniversitaire);
                Set<Long> dejaInscrits = idsInscrits(etudiantId, anneeUniversitaire);
                Set<Long> valides = idsValides(etudiantId);

                // Toutes les vérifications d'abord : si un seul module est refusé, rien n'est enregistré.
                for (Long moduleId : ids) {
                    Module module = chargerModule(moduleId);
                    if (dejaInscrits.contains(moduleId)) {
                        throw new JcompusException("Vous êtes déjà inscrit au module " + module.getCode() + ".");
                    }
                    verifierPrerequis(module, valides);
                    verifierPlaces(module, anneeUniversitaire);
                }

                inscriptionDAO.inscrireModulesPedagogiques(etudiantId, ids, anneeUniversitaire);
            } catch (SQLException e) {
                throw erreurTechnique(e);
            }
        }

        JcompusEventBus.getInstance().publish(new JcompusEvent("INSCRIPTION_PEDAGOGIQUE",
                "Inscription pédagogique enregistrée (" + ids.size() + " module(s)).", etudiantId));
    }

    @Override
    public List<Module> getModulesInscrits(Long etudiantId, String anneeUniversitaire) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("Étudiant invalide : identifiant manquant.");
        }
        if (!anneeValide(anneeUniversitaire)) {
            throw new JcompusException("Année universitaire invalide (format attendu : 2026-2027).");
        }
        try {
            return inscriptionDAO.getModulesInscrits(etudiantId, anneeUniversitaire);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Demandes de modification de choix
    // ------------------------------------------------------------------

    @Auditable(action = "DEMANDE_MODIFICATION_CHOIX")
    @Override
    public DemandeModificationChoix demanderModificationChoix(Long etudiantId, Long ancienModuleId,
                                                              Long nouveauModuleId, String motif)
            throws JcompusException {
        if (etudiantId == null || ancienModuleId == null || nouveauModuleId == null) {
            throw new JcompusException("L'étudiant, l'ancien module et le nouveau module sont obligatoires.");
        }
        if (ancienModuleId.equals(nouveauModuleId)) {
            throw new JcompusException("Le nouveau module doit être différent de l'ancien.");
        }
        if (estVide(motif)) {
            throw new JcompusException("Le motif de la demande est obligatoire.");
        }
        try {
            String annee = anneeCourante(etudiantId);
            chargerModule(ancienModuleId);
            chargerModule(nouveauModuleId);

            Set<Long> inscrits = idsInscrits(etudiantId, annee);
            if (!inscrits.contains(ancienModuleId)) {
                throw new JcompusException("Vous n'êtes pas inscrit au module à remplacer.");
            }
            if (inscrits.contains(nouveauModuleId)) {
                throw new JcompusException("Vous êtes déjà inscrit au nouveau module.");
            }

            boolean doublon = demandeDAO.findByEtudiantId(etudiantId).stream()
                    .anyMatch(d -> d.getStatut() == StatutDemande.EN_ATTENTE
                            && ancienModuleId.equals(d.getAncienModuleId())
                            && nouveauModuleId.equals(d.getNouveauModuleId()));
            if (doublon) {
                throw new JcompusException("Une demande identique est déjà en attente de traitement.");
            }

            DemandeModificationChoix demande = demandeDAO.save(
                    new DemandeModificationChoix(etudiantId, ancienModuleId, nouveauModuleId, motif.trim()));
            JcompusEventBus.getInstance().publish(new JcompusEvent("DEMANDE_MODIFICATION",
                    "Nouvelle demande de modification de choix.", etudiantId));
            return demande;
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    @Auditable(action = "TRAITEMENT_DEMANDE_MODIFICATION")
    @Override
    public void traiterDemandeModification(Long demandeId, StatutDemande decision) throws JcompusException {
        if (demandeId == null || decision == null) {
            throw new JcompusException("La demande et la décision sont obligatoires.");
        }
        if (decision == StatutDemande.EN_ATTENTE) {
            throw new JcompusException("La décision doit être ACCEPTEE ou REFUSEE.");
        }
        String message;
        Long etudiantId;
        synchronized (VERROU_INSCRIPTION) {
            try {
                DemandeModificationChoix demande = demandeDAO.findById(demandeId)
                        .orElseThrow(() -> new JcompusException("Demande introuvable (id=" + demandeId + ")."));
                if (demande.getStatut() != StatutDemande.EN_ATTENTE) {
                    throw new JcompusException("Cette demande a déjà été traitée (" + demande.getStatut() + ").");
                }
                etudiantId = demande.getEtudiantId();

                if (decision == StatutDemande.ACCEPTEE) {
                    appliquerChangement(demande);
                }
                demandeDAO.updateStatut(demandeId, decision);

                message = "Votre demande de changement du module " + codeModule(demande.getAncienModuleId())
                        + " vers " + codeModule(demande.getNouveauModuleId()) + " a été "
                        + (decision == StatutDemande.ACCEPTEE ? "acceptée." : "refusée.");
                notificationDAO.save(new Notification(etudiantId, message));
            } catch (SQLException e) {
                throw erreurTechnique(e);
            }
        }
        JcompusEventBus.getInstance().publish(new JcompusEvent("DEMANDE_TRAITEE", message, etudiantId));
    }

    @Override
    public List<DemandeModificationChoix> getDemandesEnAttente() throws JcompusException {
        try {
            return demandeDAO.findByStatut(StatutDemande.EN_ATTENTE);
        } catch (SQLException e) {
            throw erreurTechnique(e);
        }
    }

    // ------------------------------------------------------------------
    // Règles métier privées
    // ------------------------------------------------------------------

    /** Accepter une demande = vérifier les mêmes règles qu'une inscription, puis échanger les modules. */
    private void appliquerChangement(DemandeModificationChoix demande) throws SQLException, JcompusException {
        Long etudiantId = demande.getEtudiantId();
        String annee = anneeCourante(etudiantId);

        if (!idsInscrits(etudiantId, annee).contains(demande.getAncienModuleId())) {
            throw new JcompusException("L'étudiant n'est plus inscrit à l'ancien module.");
        }
        Module nouveauModule = chargerModule(demande.getNouveauModuleId());
        verifierPrerequis(nouveauModule, idsValides(etudiantId));
        verifierPlaces(nouveauModule, annee);

        inscriptionDAO.remplacerModulePedagogique(
                etudiantId, demande.getAncienModuleId(), demande.getNouveauModuleId(), annee);
    }

    /** Prérequis : tous les modules prérequis doivent figurer parmi les modules déjà validés (Stream API). */
    private void verifierPrerequis(Module module, Set<Long> modulesValides)
            throws SQLException, PrerequisNonValideException {
        List<String> manquants = moduleDAO.findPrerequisByModuleId(module.getId()).stream()
                .filter(prerequis -> !modulesValides.contains(prerequis.getId()))
                .map(Module::getCode)
                .collect(Collectors.toList());
        if (!manquants.isEmpty()) {
            throw new PrerequisNonValideException("Prérequis non validés pour le module "
                    + module.getCode() + " : " + String.join(", ", manquants) + ".");
        }
    }

    /** Places : le nombre d'inscrits doit rester inférieur à la capacité maximale du module. */
    private void verifierPlaces(Module module, String annee) throws SQLException, PlacesEpuiseesException {
        int inscrits = inscriptionDAO.countInscritsByModule(module.getId(), annee);
        if (inscrits >= module.getCapaciteMax()) {
            throw new PlacesEpuiseesException("Plus de places disponibles dans le module "
                    + module.getCode() + " (" + inscrits + "/" + module.getCapaciteMax() + ").");
        }
    }

    private void verifierInscriptionAdministrative(Long etudiantId, String annee)
            throws SQLException, JcompusException {
        if (inscriptionDAO.findByEtudiantAndAnnee(etudiantId, annee).isEmpty()) {
            throw new JcompusException("L'étudiant doit d'abord avoir une inscription administrative pour "
                    + annee + ".");
        }
    }

    /** L'année courante d'un étudiant = celle de sa plus récente inscription administrative. */
    private String anneeCourante(Long etudiantId) throws SQLException, JcompusException {
        return inscriptionDAO.findByEtudiantId(etudiantId).stream()
                .map(InscriptionAdministrative::getAnneeUniversitaire)
                .max(Comparator.naturalOrder())
                .orElseThrow(() -> new JcompusException("Aucune inscription administrative pour cet étudiant."));
    }

    private Set<Long> idsInscrits(Long etudiantId, String annee) throws SQLException {
        return inscriptionDAO.getModulesInscrits(etudiantId, annee).stream()
                .map(Module::getId)
                .collect(Collectors.toSet());
    }

    private Set<Long> idsValides(Long etudiantId) throws SQLException {
        return inscriptionDAO.getModulesValides(etudiantId).stream()
                .map(Module::getId)
                .collect(Collectors.toSet());
    }

    private Module chargerModule(Long moduleId) throws SQLException, JcompusException {
        return moduleDAO.findById(moduleId)
                .orElseThrow(() -> new JcompusException("Module introuvable (id=" + moduleId + ")."));
    }

    private String codeModule(Long moduleId) throws SQLException {
        return moduleDAO.findById(moduleId).map(Module::getCode).orElse("#" + moduleId);
    }

    private JcompusException erreurTechnique(SQLException e) {
        return new JcompusException("Erreur technique lors de l'accès aux données.", e);
    }
}