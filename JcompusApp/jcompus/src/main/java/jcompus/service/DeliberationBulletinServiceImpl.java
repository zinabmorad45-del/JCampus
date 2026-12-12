package jcompus.service;

import jcompus.dao.BulletinDAO;
import jcompus.dao.DeliberationDAO;
import jcompus.dao.EvaluationDAO;
import jcompus.dao.ModuleDAO;
import jcompus.dao.NoteDAO;
import jcompus.dao.ResultatDAO;
import jcompus.dao.SemestreDAO;
import jcompus.dao.UniteEnseignementDAO;
import jcompus.dao.UtilisateurDAO;
import jcompus.exception.JcompusException;
import jcompus.model.Bulletin;
import jcompus.model.Deliberation;
import jcompus.model.Evaluation;
import jcompus.model.Module;
import jcompus.model.Note;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import jcompus.model.UniteEnseignement;
import jcompus.model.enums.TypeModalite;
import jcompus.model.enums.TypeSession;
import jcompus.pattern.strategy.CalculMoyenneStrategy;

import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class DeliberationBulletinServiceImpl implements DeliberationBulletinService {

    private final NoteDAO noteDAO;
    private final EvaluationDAO evaluationDAO;
    private final ResultatDAO resultatDAO;
    private final DeliberationDAO deliberationDAO;
    private final BulletinDAO bulletinDAO;
    private final ModuleDAO moduleDAO;
    private final UniteEnseignementDAO uniteEnseignementDAO;
    private final SemestreDAO semestreDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final CalculMoyenneStrategy strategie; // Strategy : règle de calcul interchangeable

    public DeliberationBulletinServiceImpl(NoteDAO noteDAO, EvaluationDAO evaluationDAO,
                                           ResultatDAO resultatDAO, DeliberationDAO deliberationDAO,
                                           BulletinDAO bulletinDAO, ModuleDAO moduleDAO,
                                           UniteEnseignementDAO uniteEnseignementDAO,
                                           SemestreDAO semestreDAO, UtilisateurDAO utilisateurDAO,
                                           CalculMoyenneStrategy strategie) {
        this.noteDAO = noteDAO;
        this.evaluationDAO = evaluationDAO;
        this.resultatDAO = resultatDAO;
        this.deliberationDAO = deliberationDAO;
        this.bulletinDAO = bulletinDAO;
        this.moduleDAO = moduleDAO;
        this.uniteEnseignementDAO = uniteEnseignementDAO;
        this.semestreDAO = semestreDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.strategie = strategie;
    }

    // ================= Résultat d'un module =================

    @Override
    public ResultatModule calculerResultatModule(Long etudiantId, Long moduleId, TypeSession session)
            throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        exiger(moduleId, "Le module");
        TypeSession sessionEffective = (session == null) ? TypeSession.NORMALE : session;
        try {
            Module module = moduleDAO.findById(moduleId)
                    .orElseThrow(() -> new JcompusException("Module introuvable (id=" + moduleId + ")."));
            return sauvegarderResultatModule(construireResultatModule(etudiantId, module, sessionEffective));
        } catch (SQLException e) {
            throw erreurBD("le calcul du résultat du module", e);
        }
    }

    /** Calcule le résultat en mémoire (rien n'est écrit en base). */
    private ResultatModule construireResultatModule(Long etudiantId, Module module, TypeSession session)
            throws JcompusException, SQLException {
        Map<Long, Evaluation> evaluationsParId = new HashMap<>();
        for (Evaluation ev : evaluationDAO.findByModuleId(module.getId())) {
            evaluationsParId.put(ev.getId(), ev);
        }
        // Seules les notes VALIDÉES de cet étudiant, pour les évaluations de ce module
        List<Note> notesValidees = noteDAO.findByEtudiantId(etudiantId).stream()
                .filter(Note::isValidee)
                .filter(n -> evaluationsParId.containsKey(n.getEvaluationId()))
                .toList();
        List<Note> retenues = selectionnerNotes(notesValidees, evaluationsParId, session);
        if (retenues.isEmpty()) {
            throw new JcompusException("Aucune note validée pour le module " + module.getCode() + ".");
        }
        double moyenne = strategie.calculerMoyenneModule(retenues, evaluationsParId);

        ResultatModule resultat = new ResultatModule(null, etudiantId, moyenne, false, 0,
                module.getId(), session);
        resultat.calculer();                                  // règle locale : moyenne >= 10
        if (resultat.isValide()) {
            resultat.setCreditsAcquis(module.getCredits());   // crédits connus du Service
        }
        return resultat;
    }

    /**
     * NORMALE : on exclut les évaluations de rattrapage.
     * RATTRAPAGE : la note de rattrapage remplace l'examen final (s'il y en a une).
     */
    private List<Note> selectionnerNotes(List<Note> notes, Map<Long, Evaluation> evaluationsParId,
                                         TypeSession session) {
        List<Note> normales = notes.stream()
                .filter(n -> evaluationsParId.get(n.getEvaluationId()).getTypeModalite() != TypeModalite.RATTRAPAGE)
                .toList();
        if (session == TypeSession.NORMALE) {
            return normales;
        }
        List<Note> rattrapage = notes.stream()
                .filter(n -> evaluationsParId.get(n.getEvaluationId()).getTypeModalite() == TypeModalite.RATTRAPAGE)
                .toList();
        if (rattrapage.isEmpty()) {
            return normales;
        }
        List<Note> retenues = new ArrayList<>(normales.stream()
                .filter(n -> evaluationsParId.get(n.getEvaluationId()).getTypeModalite() != TypeModalite.EXAMEN_FINAL)
                .toList());
        retenues.addAll(rattrapage);
        return retenues;
    }

    /** Insère le résultat, ou met à jour celui qui existe déjà (même étudiant, module, session). */
    private ResultatModule sauvegarderResultatModule(ResultatModule r) throws SQLException {
        Optional<ResultatModule> existant = resultatDAO.findResultatsModulesByEtudiant(r.getEtudiantId()).stream()
                .filter(x -> x.getModuleId().equals(r.getModuleId()) && x.getSession() == r.getSession())
                .findFirst();
        if (existant.isPresent()) {
            r.setId(existant.get().getId());
            resultatDAO.update(r);
        } else {
            resultatDAO.save(r);
        }
        return r;
    }

    // ================= Résultat d'une UE =================

    @Override
    public ResultatUE calculerResultatUE(Long etudiantId, Long ueId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        exiger(ueId, "L'unité d'enseignement");
        try {
            UniteEnseignement ue = uniteEnseignementDAO.findById(ueId)
                    .orElseThrow(() -> new JcompusException("UE introuvable (id=" + ueId + ")."));
            List<Module> modules = moduleDAO.findByUEId(ueId);
            if (modules.isEmpty()) {
                throw new JcompusException("L'UE " + ue.getCode() + " ne contient aucun module.");
            }
            double somme = 0.0;
            double sommeCoefficients = 0.0;
            for (Module m : modules) {
                ResultatModule rm = meilleurResultatModule(etudiantId, m);
                somme += rm.getMoyenne() * m.getCoefficient();
                sommeCoefficients += m.getCoefficient();
            }
            double moyenne = (sommeCoefficients > 0) ? arrondir(somme / sommeCoefficients) : 0.0;

            ResultatUE resultat = new ResultatUE(null, etudiantId, moyenne, false, 0, ueId, false);
            resultat.calculer(); // ici sans compensation : elle est décidée au niveau du semestre
            if (resultat.isValide()) {
                resultat.setCreditsAcquis(ue.getCreditsECTS());
            }
            return sauvegarderResultatUE(resultat);
        } catch (SQLException e) {
            throw erreurBD("le calcul du résultat de l'UE", e);
        }
    }

    /** Résultat de session normale, remplacé par celui du rattrapage s'il est meilleur. */
    private ResultatModule meilleurResultatModule(Long etudiantId, Module module)
            throws JcompusException, SQLException {
        ResultatModule normal = sauvegarderResultatModule(
                construireResultatModule(etudiantId, module, TypeSession.NORMALE));
        ResultatModule rattrapage = construireResultatModule(etudiantId, module, TypeSession.RATTRAPAGE);
        if (rattrapage.getMoyenne() > normal.getMoyenne()) {
            return sauvegarderResultatModule(rattrapage);
        }
        return normal;
    }

    private ResultatUE sauvegarderResultatUE(ResultatUE r) throws SQLException {
        Optional<ResultatUE> existant = resultatDAO.findResultatsUEByEtudiant(r.getEtudiantId()).stream()
                .filter(x -> x.getUeId().equals(r.getUeId()))
                .findFirst();
        if (existant.isPresent()) {
            r.setId(existant.get().getId());
            resultatDAO.update(r);
        } else {
            resultatDAO.save(r);
        }
        return r;
    }

    // ================= Lecture simple =================

    @Override
    public List<Bulletin> getBulletinsEtudiant(Long etudiantId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        try {
            return bulletinDAO.findByEtudiantId(etudiantId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des bulletins de l'étudiant", e);
        }
    }

    // ================= À implémenter dans les étapes suivantes =================

    @Override
    public ResultatSemestre calculerResultatSemestre(Long etudiantId, Long semestreId) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 12)");
    }

    @Override
    public Deliberation validerDeliberationAnnuelle(Long etudiantId, String anneeUniversitaire)
            throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 13)");
    }

    @Override
    public Bulletin genererBulletinSemestre(Long etudiantId, Long semestreId) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 14)");
    }

    @Override
    public File exporterBulletinPDF(Long bulletinId, String cheminDestination) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 15)");
    }

    @Override
    public Map<String, Object> genererStatistiquesDepartement(String anneeUniversitaire) throws JcompusException {
        throw new UnsupportedOperationException("À implémenter (étape 16)");
    }

    // ================= Outils internes =================

    private static void exiger(Long id, String objet) throws JcompusException {
        if (id == null) {
            throw new JcompusException(objet + " est obligatoire.");
        }
    }

    private static JcompusException erreurBD(String action, SQLException e) {
        return new JcompusException("Erreur d'accès aux données lors de " + action + ".", e);
    }

    private static double arrondir(double valeur) {
        return Math.round(valeur * 100.0) / 100.0;
    }
}