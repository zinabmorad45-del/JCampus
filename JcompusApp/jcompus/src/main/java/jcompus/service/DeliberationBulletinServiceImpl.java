package jcompus.service;

import jcompus.annotation.Auditable;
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
import jcompus.model.Etudiant;
import jcompus.model.Evaluation;
import jcompus.model.Module;
import jcompus.model.Note;
import jcompus.model.ResultatModule;
import jcompus.model.ResultatSemestre;
import jcompus.model.ResultatUE;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;
import jcompus.model.Utilisateur;
import jcompus.model.enums.DecisionAcademique;
import jcompus.model.enums.DecisionJury;
import jcompus.model.enums.TypeModalite;
import jcompus.model.enums.TypeSession;
import jcompus.pattern.factory.DocumentExportFactory;
import jcompus.pattern.factory.DonneesBulletin;
import jcompus.pattern.strategy.CalculMoyenneStrategy;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
            List<Module> modules = moduleDAO.findByUniteEnseignement(ueId);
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

    // ================= Résultat d'un semestre (avec compensation) =================

    @Override
    public ResultatSemestre calculerResultatSemestre(Long etudiantId, Long semestreId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        exiger(semestreId, "Le semestre");
        try {
            semestreDAO.findById(semestreId)
                    .orElseThrow(() -> new JcompusException("Semestre introuvable (id=" + semestreId + ")."));
            List<UniteEnseignement> ues = uniteEnseignementDAO.findBySemestre(semestreId);
            if (ues.isEmpty()) {
                throw new JcompusException("Le semestre ne contient aucune UE.");
            }

            // 1. Résultat de chaque UE et moyenne du semestre pondérée par le coefficient d'UE
            List<ResultatUE> resultatsUE = new ArrayList<>();
            double somme = 0.0;
            double sommeCoefficients = 0.0;
            for (UniteEnseignement ue : ues) {
                ResultatUE ru = calculerResultatUE(etudiantId, ue.getId());
                resultatsUE.add(ru);
                somme += ru.getMoyenne() * ue.getCoefficient();
                sommeCoefficients += ue.getCoefficient();
            }
            double moyenne = (sommeCoefficients > 0) ? arrondir(somme / sommeCoefficients) : 0.0;

            // 2. Compensation entre UE (règle de la Strategy : moyenne >= 10 et aucune UE < 7)
            List<Double> moyennesUE = resultatsUE.stream().map(ResultatUE::getMoyenne).toList();
            boolean compensationPossible = strategie.verifierCompensation(moyenne, moyennesUE);

            boolean aucuneUEManquante = true;
            boolean auMoinsUneCompensation = false;
            int credits = 0;
            for (int i = 0; i < ues.size(); i++) {
                ResultatUE ru = resultatsUE.get(i);
                if (!ru.isValide() && compensationPossible) {
                    ru.setCompense(true);
                    ru.calculer();                                   // valide = compense || moyenne >= 10
                    ru.setCreditsAcquis(ues.get(i).getCreditsECTS());
                    resultatDAO.update(ru);
                    auMoinsUneCompensation = true;
                }
                aucuneUEManquante &= ru.isValide();
                credits += ru.getCreditsAcquis();
            }

            // 3. Décision : elle dépend de la validité des UE (note éliminatoire), pas de la seule moyenne
            DecisionAcademique decision;
            if (!aucuneUEManquante) {
                decision = DecisionAcademique.NON_VALIDE;
            } else if (auMoinsUneCompensation) {
                decision = DecisionAcademique.VALIDE_PAR_COMPENSATION;
            } else {
                decision = DecisionAcademique.VALIDE;
            }

            ResultatSemestre resultat = new ResultatSemestre(null, etudiantId, moyenne,
                    aucuneUEManquante, credits, semestreId, decision);
            Optional<ResultatSemestre> existant = resultatDAO.findResultatSemestre(etudiantId, semestreId);
            if (existant.isPresent()) {
                resultat.setId(existant.get().getId());
                resultatDAO.update(resultat);
            } else {
                resultatDAO.save(resultat);
            }
            return resultat;
        } catch (SQLException e) {
            throw erreurBD("le calcul du résultat du semestre", e);
        }
    }

    // ================= Délibération annuelle =================

    @Override
    @Auditable(action = "VALIDATION_DELIBERATION_ANNUELLE")
    public Deliberation validerDeliberationAnnuelle(Long etudiantId, String anneeUniversitaire)
            throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        if (anneeUniversitaire == null || anneeUniversitaire.isBlank()) {
            throw new JcompusException("L'année universitaire est obligatoire.");
        }
        try {
            List<Semestre> semestres = semestreDAO.findByAnneeUniversitaire(anneeUniversitaire);
            if (semestres.isEmpty()) {
                throw new JcompusException("Aucun semestre pour l'année " + anneeUniversitaire + ".");
            }

            double sommeMoyennes = 0.0;
            int credits = 0;
            boolean toutesValides = true;
            boolean compensation = false;
            List<UniteEnseignement> toutesUE = new ArrayList<>();
            for (Semestre s : semestres) {
                ResultatSemestre rs = calculerResultatSemestre(etudiantId, s.getId());
                sommeMoyennes += rs.getMoyenne();
                credits += rs.getCreditsAcquis();
                toutesValides &= rs.isValide();
                compensation |= (rs.getDecision() == DecisionAcademique.VALIDE_PAR_COMPENSATION);
                toutesUE.addAll(uniteEnseignementDAO.findBySemestre(s.getId()));
            }
            double moyenneGenerale = arrondir(sommeMoyennes / semestres.size());
            List<Module> dettes = determinerDettes(etudiantId, toutesUE);
            DecisionJury decision = proposerDecision(etudiantId, toutesValides, compensation, dettes);

            Optional<Deliberation> existante = deliberationDAO.findByEtudiantAndAnnee(etudiantId, anneeUniversitaire);
            Deliberation d = existante.orElseGet(Deliberation::new);
            d.setEtudiantId(etudiantId);
            d.setAnneeUniversitaire(anneeUniversitaire);
            d.setMoyenneGenerale(moyenneGenerale);
            d.setTotalCreditsAcquis(credits);
            d.setDettesPedagogiques(dettes);
            d.setDecisionJury(decision);
            if (existante.isPresent()) {
                deliberationDAO.update(d);   // transaction deliberation + deliberation_dette
            } else {
                deliberationDAO.save(d);
            }
            publier("DELIBERATION_VALIDEE", "Délibération " + anneeUniversitaire + " : " + decision, d.getId());
            return d;
        } catch (SQLException e) {
            throw erreurBD("la validation de la délibération", e);
        }
    }

    /** Modules sans résultat validé, dans les UE qui ne sont pas validées. */
    private List<Module> determinerDettes(Long etudiantId, List<UniteEnseignement> ues) throws SQLException {
        Set<Long> uesValidees = new HashSet<>();
        for (ResultatUE ru : resultatDAO.findResultatsUEByEtudiant(etudiantId)) {
            if (ru.isValide()) {
                uesValidees.add(ru.getUeId());
            }
        }
        Set<Long> modulesValides = new HashSet<>();
        for (ResultatModule rm : resultatDAO.findResultatsModulesByEtudiant(etudiantId)) {
            if (rm.isValide()) {
                modulesValides.add(rm.getModuleId());
            }
        }
        List<Module> dettes = new ArrayList<>();
        for (UniteEnseignement ue : ues) {
            if (uesValidees.contains(ue.getId())) {
                continue; // UE validée : ses modules sont capitalisés
            }
            for (Module m : moduleDAO.findByUniteEnseignement(ue.getId())) {
                if (!modulesValides.contains(m.getId())) {
                    dettes.add(m);
                }
            }
        }
        return dettes;
    }

    private DecisionJury proposerDecision(Long etudiantId, boolean toutesValides, boolean compensation,
                                          List<Module> dettes) throws SQLException {
        if (toutesValides) {
            return compensation ? DecisionJury.ADMIS_COMPENSATION : DecisionJury.ADMIS;
        }
        for (Module m : dettes) {
            if (!rattrapageDejaPasse(etudiantId, m.getId())) {
                return DecisionJury.RATTRAPAGE;
            }
        }
        return DecisionJury.REDOUBLEMENT;
    }

    /** Vrai si l'étudiant a déjà une note validée dans une évaluation de rattrapage de ce module. */
    private boolean rattrapageDejaPasse(Long etudiantId, Long moduleId) throws SQLException {
        Set<Long> evaluationsRattrapage = new HashSet<>();
        for (Evaluation ev : evaluationDAO.findByModuleId(moduleId)) {
            if (ev.getTypeModalite() == TypeModalite.RATTRAPAGE) {
                evaluationsRattrapage.add(ev.getId());
            }
        }
        if (evaluationsRattrapage.isEmpty()) {
            return false;
        }
        return noteDAO.findByEtudiantId(etudiantId).stream()
                .anyMatch(n -> n.isValidee() && evaluationsRattrapage.contains(n.getEvaluationId()));
    }

    // ================= Bulletin de semestre =================

    @Override
    public Bulletin genererBulletinSemestre(Long etudiantId, Long semestreId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        exiger(semestreId, "Le semestre");
        ResultatSemestre rs = calculerResultatSemestre(etudiantId, semestreId);
        try {
            Optional<Bulletin> existant = bulletinDAO.findByEtudiantAndSemestre(etudiantId, semestreId);
            Bulletin b = existant.orElseGet(Bulletin::new);
            b.setEtudiantId(etudiantId);
            b.setSemestreId(semestreId);
            b.setDateGeneration(LocalDate.now());
            b.setMoyenneGenerale(rs.getMoyenne());
            b.setDecision(rs.getDecision().name());
            if (existant.isPresent()) {
                bulletinDAO.update(b);     // un seul bulletin par (étudiant, semestre) : UNIQUE en base
            } else {
                bulletinDAO.save(b);
            }
            publier("BULLETIN_GENERE", "Bulletin généré (semestre " + semestreId + ")", b.getIdBulletin());
            return b;
        } catch (SQLException e) {
            throw erreurBD("la génération du bulletin", e);
        }
    }

    @Override
    public List<Bulletin> getBulletinsEtudiant(Long etudiantId) throws JcompusException {
        exiger(etudiantId, "L'étudiant");
        try {
            return bulletinDAO.findByEtudiantId(etudiantId);
        } catch (SQLException e) {
            throw erreurBD("la lecture des bulletins de l'étudiant", e);
        }
    }

    // ================= Export PDF du bulletin =================

    @Override
    public File exporterBulletinPDF(Long bulletinId, String cheminDestination) throws JcompusException {
        exiger(bulletinId, "Le bulletin");
        if (cheminDestination == null || cheminDestination.isBlank()) {
            throw new JcompusException("Le chemin de destination est obligatoire.");
        }
        try {
            Bulletin b = bulletinDAO.findById(bulletinId)
                    .orElseThrow(() -> new JcompusException("Bulletin introuvable (id=" + bulletinId + ")."));
            Semestre semestre = semestreDAO.findById(b.getSemestreId())
                    .orElseThrow(() -> new JcompusException("Semestre introuvable."));
            Utilisateur utilisateur = utilisateurDAO.findById(b.getEtudiantId())
                    .orElseThrow(() -> new JcompusException("Étudiant introuvable."));
            String numero = (utilisateur instanceof Etudiant etud) ? etud.getNumeroEtudiant() : "";

            // Résultats déjà calculés : un par UE, et le meilleur par module
            Map<Long, ResultatUE> resultatsUE = new HashMap<>();
            for (ResultatUE ru : resultatDAO.findResultatsUEByEtudiant(b.getEtudiantId())) {
                resultatsUE.put(ru.getUeId(), ru);
            }
            Map<Long, ResultatModule> resultatsModules = new HashMap<>();
            for (ResultatModule rm : resultatDAO.findResultatsModulesByEtudiant(b.getEtudiantId())) {
                resultatsModules.merge(rm.getModuleId(), rm,
                        (a, c) -> a.getMoyenne() >= c.getMoyenne() ? a : c);
            }

            List<DonneesBulletin.LigneUE> lignes = new ArrayList<>();
            for (UniteEnseignement ue : uniteEnseignementDAO.findBySemestre(semestre.getId())) {
                ResultatUE ru = resultatsUE.get(ue.getId());
                List<DonneesBulletin.LigneModule> modules = new ArrayList<>();
                for (Module m : moduleDAO.findByUniteEnseignement(ue.getId())) {
                    ResultatModule rm = resultatsModules.get(m.getId());
                    modules.add(new DonneesBulletin.LigneModule(m.getCode(), m.getIntitule(),
                            rm == null ? 0.0 : rm.getMoyenne(),
                            rm != null && rm.isValide(),
                            rm == null ? 0 : rm.getCreditsAcquis()));
                }
                lignes.add(new DonneesBulletin.LigneUE(ue.getCode(), ue.getIntitule(),
                        ru == null ? 0.0 : ru.getMoyenne(),
                        ru != null && ru.isValide(),
                        ru != null && ru.isCompense(),
                        ru == null ? 0 : ru.getCreditsAcquis(),
                        modules));
            }
            int credits = lignes.stream().mapToInt(DonneesBulletin.LigneUE::credits).sum();

            DonneesBulletin donnees = new DonneesBulletin(utilisateur.getNomComplet(), numero,
                    "Semestre " + semestre.getNumero(), semestre.getAnneeUniversitaire(),
                    b.getDateGeneration(), b.getMoyenneGenerale(), b.getDecision(), credits, lignes);

            File destination = new File(cheminDestination);
            if (destination.isDirectory()) {
                destination = new File(destination, "bulletin_" + bulletinId + ".pdf");
            }
            // Factory : le service ignore comment le PDF est fabriqué
            return DocumentExportFactory.getExporter(DocumentExportFactory.TypeDocument.BULLETIN_PDF)
                    .exporter(donnees, destination.getPath());
        } catch (SQLException e) {
            throw erreurBD("l'export du bulletin", e);
        }
    }

    // ================= Statistiques du département =================

    @Override
    public Map<String, Object> genererStatistiquesDepartement(String anneeUniversitaire) throws JcompusException {
        if (anneeUniversitaire == null || anneeUniversitaire.isBlank()) {
            throw new JcompusException("L'année universitaire est obligatoire.");
        }
        try {
            List<Deliberation> delibs = deliberationDAO.findAll().stream()
                    .filter(d -> anneeUniversitaire.equals(d.getAnneeUniversitaire()))
                    .toList();

            Map<String, Long> repartition = new LinkedHashMap<>();
            for (DecisionJury dj : DecisionJury.values()) {
                repartition.put(dj.name(), delibs.stream().filter(d -> d.getDecisionJury() == dj).count());
            }

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("anneeUniversitaire", anneeUniversitaire);
            stats.put("nombreEtudiants", delibs.size());
            if (delibs.isEmpty()) {
                stats.put("moyenneGenerale", 0.0);
                stats.put("meilleureMoyenne", 0.0);
                stats.put("moyenneMinimale", 0.0);
                stats.put("creditsMoyens", 0.0);
                stats.put("tauxReussite", 0.0);
            } else {
                DoubleSummaryStatistics moyennes = delibs.stream()
                        .mapToDouble(Deliberation::getMoyenneGenerale).summaryStatistics();
                double creditsMoyens = delibs.stream()
                        .mapToInt(Deliberation::getTotalCreditsAcquis).average().orElse(0.0);
                long reussis = delibs.stream()
                        .filter(d -> d.getDecisionJury() == DecisionJury.ADMIS
                                || d.getDecisionJury() == DecisionJury.ADMIS_COMPENSATION
                                || d.getDecisionJury() == DecisionJury.DIPLOME)
                        .count();
                stats.put("moyenneGenerale", arrondir(moyennes.getAverage()));
                stats.put("meilleureMoyenne", arrondir(moyennes.getMax()));
                stats.put("moyenneMinimale", arrondir(moyennes.getMin()));
                stats.put("creditsMoyens", arrondir(creditsMoyens));
                stats.put("tauxReussite", arrondir(100.0 * reussis / delibs.size()));
            }
            stats.put("repartitionDecisions", repartition);
            return stats;
        } catch (SQLException e) {
            throw erreurBD("le calcul des statistiques", e);
        }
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

    private static void publier(String type, String message, Long cibleId) {
        JcompusEventBus.getInstance().publish(new JcompusEvent(type, message, cibleId));
    }
    // ================= Export CSV des statistiques =================

    @Override
    public File exporterStatistiquesCSV(String anneeUniversitaire, String cheminDestination)
            throws JcompusException {
        if (cheminDestination == null || cheminDestination.isBlank()) {
            throw new JcompusException("Le chemin de destination est obligatoire.");
        }
        // Les statistiques sont calculées par le service ; la Factory fabrique le fichier
        Map<String, Object> stats = genererStatistiquesDepartement(anneeUniversitaire);
        File destination = new File(cheminDestination);
        if (destination.isDirectory()) {
            destination = new File(destination, "statistiques_" + anneeUniversitaire + ".csv");
        }
        return DocumentExportFactory.getExporter(DocumentExportFactory.TypeDocument.STATISTIQUES_CSV)
                .exporter(stats, destination.getPath());
    }
}