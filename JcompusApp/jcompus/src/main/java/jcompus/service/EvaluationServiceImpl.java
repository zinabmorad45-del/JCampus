package jcompus.service;

import jcompus.dao.EvaluationDAO;
import jcompus.dao.HistoriqueNoteDAO;
import jcompus.dao.NoteDAO;
import jcompus.dao.ReclamationNoteDAO;
import jcompus.exception.JcompusException;
import jcompus.model.Evaluation;
import jcompus.model.HistoriqueNote;
import jcompus.model.Note;
import jcompus.model.ReclamationNote;
import jcompus.model.enums.StatutDemande;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;
import jcompus.annotation.Auditable;
import jcompus.exception.DelaiDepotDepasseException;
import jcompus.exception.NoteInvalideException;
import jcompus.exception.NoteVerrouilleeException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

import java.sql.SQLException;
import java.util.List;

public class EvaluationServiceImpl implements EvaluationService {

    private final EvaluationDAO evaluationDAO;
    private final NoteDAO noteDAO;
    private final HistoriqueNoteDAO historiqueNoteDAO;
    private final ReclamationNoteDAO reclamationNoteDAO;

    public EvaluationServiceImpl(EvaluationDAO evaluationDAO, NoteDAO noteDAO,
                                 HistoriqueNoteDAO historiqueNoteDAO,
                                 ReclamationNoteDAO reclamationNoteDAO) {
        this.evaluationDAO = evaluationDAO;
        this.noteDAO = noteDAO;
        this.historiqueNoteDAO = historiqueNoteDAO;
        this.reclamationNoteDAO = reclamationNoteDAO;
    }

    // ---------- Évaluations ----------

    @Override
    public Evaluation creerEvaluation(Evaluation evaluation) throws JcompusException {
        if (evaluation == null) {
            throw new JcompusException("L'évaluation est obligatoire.");
        }
        exiger(evaluation.getModuleId(), "Le module");
        if (evaluation.getIntitule() == null || evaluation.getIntitule().isBlank()) {
            throw new JcompusException("L'intitulé de l'évaluation est obligatoire.");
        }
        if (evaluation.getTypeModalite() == null) {
            throw new JcompusException("Le type de modalité est obligatoire.");
        }
        if (evaluation.getCoefficient() <= 0) {
            throw new JcompusException("Le coefficient doit être strictement positif.");
        }
        if (evaluation.getNoteMaximale() <= 0) {
            throw new JcompusException("La note maximale doit être strictement positive.");
        }
        evaluation.setVerrouillee(false); // une évaluation neuve n'est jamais verrouillée
        try {
            Evaluation creee = evaluationDAO.save(evaluation);
            publier("EVALUATION_CREEE", "Évaluation créée : " + creee.getIntitule(), creee.getId());
            return creee;
        } catch (SQLException e) {
            throw erreurBD("la création de l'évaluation", e);
        }
    }

    @Override
    public List<Evaluation> getEvaluationsParModule(Long moduleId) throws JcompusException {
        exiger(moduleId, "Le module");
        try {
            return evaluationDAO.findByModuleId(moduleId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des évaluations du module", e);
        }
    }

    @Override
    public void verrouillerEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            Evaluation ev = evaluationDAO.findById(evaluationId)
                    .orElseThrow(() -> new JcompusException("Évaluation introuvable (id=" + evaluationId + ")."));
            if (ev.isVerrouillee()) {
                return; // déjà verrouillée : opération idempotente
            }
            evaluationDAO.verrouiller(evaluationId, true);
            publier("EVALUATION_VERROUILLEE", "Évaluation verrouillée : " + ev.getIntitule(), evaluationId);
        } catch (SQLException e) {
            throw erreurBD("le verrouillage de l'évaluation", e);
        }
    }

    // ---------- Notes : lectures ----------

    @Override
    public List<Note> getNotesEtudiant(Long etudiantId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        try {
            // Un étudiant ne voit que les notes validées (publiées), jamais les brouillons
            return noteDAO.findByEtudiantId(etudiantId).stream()
                    .filter(Note::isValidee)
                    .toList();
        } catch (SQLException e) {
            throw erreurBD("la lecture des notes de l'étudiant", e);
        }
    }

    @Override
    public List<Note> getNotesEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            return noteDAO.findByEvaluationId(evaluationId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des notes de l'évaluation", e);
        }
    }

    // ---------- Réclamations & historique : lectures ----------

    @Override
    public List<ReclamationNote> getReclamationsEnAttente() throws JcompusException {
        try {
            return reclamationNoteDAO.findByStatut(StatutDemande.EN_ATTENTE);
        } catch (SQLException e) {
            throw erreurBD("la lecture des réclamations en attente", e);
        }
    }

    @Override
    public List<HistoriqueNote> getHistoriqueModificationsNote(Long noteId) throws JcompusException {
        exiger(noteId, "La note");
        try {
            return historiqueNoteDAO.findByNoteId(noteId);
        } catch (SQLException e) {
            throw erreurBD("la lecture de l'historique de la note", e);
        }
    }

    // ---------- À implémenter dans les étapes suivantes ----------

    @Override
    @Auditable(action = "SAISIE_OU_MODIFICATION_NOTE")
    public Note saisirOuModifierNote(Long evaluationId, Long etudiantId, double valeur, String appreciation,
                                     String motifModification, Long auteurId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        exiger(etudiantId, "L'étudiant");
        try {
            Evaluation ev = evaluationDAO.findById(evaluationId)
                    .orElseThrow(() -> new JcompusException("Évaluation introuvable (id=" + evaluationId + ")."));

            // Règle 1 : une évaluation verrouillée n'accepte plus aucune saisie
            if (ev.isVerrouillee()) {
                throw new NoteVerrouilleeException(
                        "L'évaluation « " + ev.getIntitule() + " » est verrouillée : saisie impossible.");
            }

            // Règle 2 : 0 <= valeur <= note maximale
            if (Double.isNaN(valeur) || Double.isInfinite(valeur) || valeur < 0 || valeur > ev.getNoteMaximale()) {
                throw new NoteInvalideException(
                        "La note doit être comprise entre 0 et " + ev.getNoteMaximale() + ".");
            }

            // Règle 3 : date limite de dépôt des notes (si le calendrier en définit une)
            Optional<LocalDate> limite = evaluationDAO.findDateLimiteDepotNotes(evaluationId);
            if (limite.isPresent() && LocalDate.now().isAfter(limite.get())) {
                throw new DelaiDepotDepasseException(
                        "La date limite de dépôt des notes (" + limite.get() + ") est dépassée.");
            }

            Optional<Note> existante = noteDAO.findByEvaluationAndEtudiant(evaluationId, etudiantId);

            // Cas A : première saisie
            if (existante.isEmpty()) {
                Note creee = noteDAO.save(new Note(evaluationId, etudiantId, valeur, appreciation));
                publier("NOTE_SAISIE", "Note saisie pour l'évaluation " + ev.getIntitule(), creee.getId());
                return creee;
            }

            Note note = existante.get();

            // Cas B : note encore à l'état de brouillon (non validée) : mise à jour simple
            if (!note.isValidee()) {
                note.setValeur(valeur);
                note.setAppreciation(appreciation);
                noteDAO.update(note);
                publier("NOTE_MODIFIEE", "Note modifiée pour l'évaluation " + ev.getIntitule(), note.getId());
                return note;
            }

            // Cas C : note déjà validée : toute modification doit être justifiée et tracée
            boolean identique = Double.compare(note.getValeur(), valeur) == 0
                    && Objects.equals(note.getAppreciation(), appreciation);
            if (identique) {
                return note; // rien à modifier, rien à tracer
            }
            if (motifModification == null || motifModification.isBlank()) {
                throw new NoteInvalideException(
                        "Un motif de justification est obligatoire pour modifier une note déjà validée.");
            }
            exiger(auteurId, "L'auteur de la modification");

            // L'historique doit capturer l'ANCIENNE valeur : on le construit avant de modifier la note
            HistoriqueNote historique = new HistoriqueNote(
                    note.getId(), note.getValeur(), valeur, motifModification.trim(), auteurId);
            note.setValeur(valeur);
            note.setAppreciation(appreciation);
            noteDAO.modifierNoteAvecHistorique(note, historique); // une seule transaction
            publier("NOTE_CORRIGEE", "Note validée corrigée (évaluation " + ev.getIntitule() + ")", note.getId());
            return note;
        } catch (SQLException e) {
            throw erreurBD("la saisie de la note", e);
        }
    }

    @Override
    @Auditable(action = "VALIDATION_NOTES_EVALUATION")
    public void validerNotesEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            Evaluation ev = evaluationDAO.findById(evaluationId)
                    .orElseThrow(() -> new JcompusException("Évaluation introuvable (id=" + evaluationId + ")."));
            if (noteDAO.findByEvaluationId(evaluationId).isEmpty()) {
                throw new JcompusException("Aucune note à valider pour l'évaluation « " + ev.getIntitule() + " ».");
            }
            noteDAO.validerNotesEvaluation(evaluationId);
            publier("NOTES_VALIDEES", "Notes validées : " + ev.getIntitule(), evaluationId);
        } catch (SQLException e) {
            throw erreurBD("la validation des notes", e);
        }
    }

    @Override
    public ReclamationNote deposerReclamation(Long noteId, Long etudiantId, String motif) throws JcompusException {
        exiger(noteId, "La note");
        exiger(etudiantId, "L'étudiant");
        if (motif == null || motif.isBlank()) {
            throw new JcompusException("Le motif de la réclamation est obligatoire.");
        }
        try {
            Note note = noteDAO.findById(noteId)
                    .orElseThrow(() -> new JcompusException("Note introuvable (id=" + noteId + ")."));
            if (!note.getEtudiantId().equals(etudiantId)) {
                throw new JcompusException("Vous ne pouvez réclamer que sur vos propres notes.");
            }
            if (!note.isValidee()) {
                throw new JcompusException("Cette note n'est pas encore publiée : réclamation impossible.");
            }
            boolean dejaEnAttente = reclamationNoteDAO.findByEtudiantId(etudiantId).stream()
                    .anyMatch(r -> r.getNoteId().equals(noteId) && r.getStatut() == StatutDemande.EN_ATTENTE);
            if (dejaEnAttente) {
                throw new JcompusException("Une réclamation est déjà en attente pour cette note.");
            }
            ReclamationNote creee = reclamationNoteDAO.save(new ReclamationNote(noteId, etudiantId, motif.trim()));
            publier("RECLAMATION_DEPOSEE", "Nouvelle réclamation sur une note", creee.getId());
            return creee;
        } catch (SQLException e) {
            throw erreurBD("le dépôt de la réclamation", e);
        }
    }

    @Override
    @Auditable(action = "TRAITEMENT_RECLAMATION")
    public void traiterReclamation(Long reclamationId, StatutDemande decision, Double nouvelleNote,
                                   String motifDecision, Long responsableId) throws JcompusException {
        exiger(reclamationId, "La réclamation");
        exiger(responsableId, "Le responsable");
        if (decision != StatutDemande.ACCEPTEE && decision != StatutDemande.REFUSEE) {
            throw new JcompusException("La décision doit être ACCEPTEE ou REFUSEE.");
        }
        if (motifDecision == null || motifDecision.isBlank()) {
            throw new JcompusException("La justification de la décision est obligatoire.");
        }
        try {
            ReclamationNote reclamation = reclamationNoteDAO.findById(reclamationId)
                    .orElseThrow(() -> new JcompusException("Réclamation introuvable (id=" + reclamationId + ")."));
            if (reclamation.getStatut() != StatutDemande.EN_ATTENTE) {
                throw new JcompusException("Cette réclamation a déjà été traitée.");
            }
            Note note = noteDAO.findById(reclamation.getNoteId())
                    .orElseThrow(() -> new JcompusException("Note introuvable (id=" + reclamation.getNoteId() + ")."));

            Note noteModifiee = null;
            HistoriqueNote historique = null;
            if (decision == StatutDemande.ACCEPTEE) {
                if (nouvelleNote == null) {
                    throw new NoteInvalideException("Une nouvelle note est obligatoire pour accepter la réclamation.");
                }
                Evaluation ev = evaluationDAO.findById(note.getEvaluationId())
                        .orElseThrow(() -> new JcompusException("Évaluation introuvable."));
                if (Double.isNaN(nouvelleNote) || nouvelleNote < 0 || nouvelleNote > ev.getNoteMaximale()) {
                    throw new NoteInvalideException(
                            "La nouvelle note doit être comprise entre 0 et " + ev.getNoteMaximale() + ".");
                }
                if (Double.compare(note.getValeur(), nouvelleNote) == 0) {
                    throw new NoteInvalideException(
                            "La nouvelle note est identique à l'ancienne : refusez plutôt la réclamation.");
                }
                // L'historique capture l'ANCIENNE valeur : on le construit avant de modifier la note
                historique = new HistoriqueNote(note.getId(), note.getValeur(), nouvelleNote,
                        "Réclamation n°" + reclamationId + " acceptée : " + motifDecision.trim(), responsableId);
                note.setValeur(nouvelleNote);
                noteModifiee = note;
            }

            reclamation.setStatut(decision);
            reclamation.setDecisionResponsable(motifDecision.trim());
            reclamationNoteDAO.traiterReclamation(reclamation, responsableId, noteModifiee, historique);

            publier("RECLAMATION_TRAITEE", "Réclamation " + decision.name().toLowerCase(), reclamationId);
            if (noteModifiee != null) {
                publier("NOTE_CORRIGEE", "Note corrigée suite à une réclamation", note.getId());
            }
        } catch (SQLException e) {
            throw erreurBD("le traitement de la réclamation", e);
        }
    }
    // ---------- Outils internes ----------
    @Override
    public Evaluation getEvaluation(Long evaluationId) throws JcompusException {
        exiger(evaluationId, "L'évaluation");
        try {
            return evaluationDAO.findById(evaluationId)
                    .orElseThrow(() -> new JcompusException("Évaluation introuvable (id=" + evaluationId + ")."));
        } catch (SQLException e) {
            throw erreurBD("la lecture de l'évaluation", e);
        }
    }

    @Override
    public Note getNote(Long noteId) throws JcompusException {
        exiger(noteId, "La note");
        try {
            return noteDAO.findById(noteId)
                    .orElseThrow(() -> new JcompusException("Note introuvable (id=" + noteId + ")."));
        } catch (SQLException e) {
            throw erreurBD("la lecture de la note", e);
        }
    }

    @Override
    public List<ReclamationNote> getReclamationsEtudiant(Long etudiantId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        try {
            return reclamationNoteDAO.findByEtudiantId(etudiantId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des réclamations de l'étudiant", e);
        }
    }
    /** Vérifie qu'un identifiant est fourni. */
    private static void exiger(Long id, String objet) throws JcompusException {
        if (id == null) {
            throw new JcompusException(objet + " est obligatoire.");
        }
    }

    /** Transforme une SQLException en exception métier : le Controller ne voit jamais java.sql. */
    private static JcompusException erreurBD(String action, SQLException e) {
        return new JcompusException("Erreur d'accès aux données lors de " + action + ".", e);
    }

    /** Publie un événement sur le bus (Observer) pour que les écrans se rafraîchissent. */
    private static void publier(String type, String message, Long cibleId) {
        JcompusEventBus.getInstance().publish(new JcompusEvent(type, message, cibleId));
    }
}