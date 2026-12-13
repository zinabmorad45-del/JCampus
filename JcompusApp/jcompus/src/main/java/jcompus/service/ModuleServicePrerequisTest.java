package jcompus.service;

import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.Formation;
import jcompus.model.HistoriqueProgramme;
import jcompus.model.Module;
import jcompus.model.Niveau;
import jcompus.model.Semestre;
import jcompus.model.UniteEnseignement;

import java.sql.SQLException;
import java.util.*;

public class ModuleServicePrerequisTest {

    private static int total = 0;
    private static int reussis = 0;

    private static final ModuleDAO moduleDAO = new ModuleDAOImpl();
    private static final UniteEnseignementDAO ueDAO = new UniteEnseignementDAOImpl();
    private static final SemestreDAO semestreDAO = new SemestreDAOImpl();
    private static final NiveauDAO niveauDAO = new NiveauDAOImpl();
    private static final FormationDAO formationDAO = new FormationDAOImpl();
    private static final HistoriqueProgrammeDAO historiqueDAO = new HistoriqueProgrammeDAOImpl();

    private static final ModuleService service = new ModuleServiceImpl(
            moduleDAO, ueDAO, semestreDAO, niveauDAO, historiqueDAO);

    // Ce que le test crée (et supprimera à la fin)
    private static final List<Long> modulesCrees = new ArrayList<>();
    private static Long formationId, niveauId, semestreId, ueId;

    interface Action {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TESTS DES PRÉREQUIS ===");

        for (Module m : moduleDAO.findAll()) {
            if (m.getCode().startsWith("TST_")) {
                System.out.println("Base non propre : le module " + m.getCode() + " existe déjà. Nettoyez puis relancez.");
                System.exit(1);
            }
        }

        Set<Long> historiqueAvant = new HashSet<>();
        for (HistoriqueProgramme h : historiqueDAO.findAll()) historiqueAvant.add(h.getId());
        String avant = comptage();
        System.out.println("Avant : " + avant);

        try {
            Long a = creerModule(1L, "TST_A");
            Long b = creerModule(1L, "TST_B");
            Long c = creerModule(1L, "TST_C");
            Long d = creerModule(1L, "TST_D");

            // 1. Ajout valide
            accepte("Ajout A exige B", () -> service.ajouterPrerequis(a, b));
            verifie("getPrerequis(A) contient B", exige(a, b));

            // 2. Refus simples
            refuse("Refus A exige A", "propre prérequis", () -> service.ajouterPrerequis(a, a));
            refuse("Refus du doublon", "existe déjà", () -> service.ajouterPrerequis(a, b));
            refuse("Refus module inexistant", "inexistant", () -> service.ajouterPrerequis(Long.MAX_VALUE, b));
            refuse("Refus prérequis inexistant", "inexistant", () -> service.ajouterPrerequis(a, Long.MAX_VALUE));

            // 3. Cycle direct : A exige B est déjà posé
            refuse("Refus cycle direct", "TST_B -> TST_A -> TST_B", () -> service.ajouterPrerequis(b, a));

            // 4. Cycle long : A exige B, B exige C, puis C exige A
            viderPrerequis();
            accepte("Chaîne : A exige B", () -> service.ajouterPrerequis(a, b));
            accepte("Chaîne : B exige C", () -> service.ajouterPrerequis(b, c));
            refuse("Refus cycle long", "TST_C -> TST_A -> TST_B -> TST_C", () -> service.ajouterPrerequis(c, a));

            // 5. Losange : deux chemins vers A, sans cycle
            viderPrerequis();
            accepte("Losange : D exige B", () -> service.ajouterPrerequis(d, b));
            accepte("Losange : D exige C", () -> service.ajouterPrerequis(d, c));
            accepte("Losange : B exige A", () -> service.ajouterPrerequis(b, a));
            accepte("Losange : C exige A", () -> service.ajouterPrerequis(c, a));
            verifie("Losange bien enregistré", exige(d, b) && exige(d, c) && exige(b, a) && exige(c, a));

            // 6. Une ligne d'historique par ajout réussi (1 + 2 + 4 = 7 ajouts)
            long ajouts = historiqueDAO.findByFormation(1L).stream()
                    .filter(h -> !historiqueAvant.contains(h.getId()))
                    .filter(h -> "MODULE".equals(h.getEntiteModifiee()))
                    .filter(h -> h.getDescriptionModif().startsWith("Ajout de prérequis"))
                    .count();
            verifie("7 lignes d'historique pour 7 ajouts (obtenu " + ajouts + ")", ajouts == 7);

            // 7. Prérequis d'une autre formation
            Long x = creerModuleAutreFormation();
            refuse("Refus autre formation", "même formation", () -> service.ajouterPrerequis(a, x));

        } catch (Exception e) {
            total++;
            System.out.println("  [ECHEC] Test interrompu : " + e);
        } finally {
            nettoyer(historiqueAvant);
        }

        String apres = comptage();
        System.out.println("Après : " + apres);
        verifie("La base est revenue à son état de départ", avant.equals(apres));

        System.out.println("=== RÉSULTAT : " + reussis + " / " + total + " réussis ===");
        if (reussis < total) System.exit(1);
    }

    private static void verifie(String nom, boolean ok) {
        total++;
        if (ok) reussis++;
        System.out.println((ok ? "  [OK] " : "  [ECHEC] ") + nom);
    }

    private static void accepte(String nom, Action action) {
        try {
            action.run();
            verifie(nom, true);
        } catch (Exception e) {
            verifie(nom + " (refusé : " + e.getMessage() + ")", false);
        }
    }

    private static void refuse(String nom, String messageAttendu, Action action) {
        try {
            action.run();
            verifie(nom + " (aucune exception)", false);
        } catch (JcompusException e) {
            verifie(nom + " : " + e.getMessage(), e.getMessage().contains(messageAttendu));
        } catch (Exception e) {
            verifie(nom + " (erreur inattendue : " + e + ")", false);
        }
    }

    private static boolean exige(Long moduleId, Long prerequisId) throws SQLException {
        return moduleDAO.findPrerequisByModuleId(moduleId).stream()
                .anyMatch(m -> m.getId().equals(prerequisId));
    }

    private static Long creerModule(Long ue, String code) throws JcompusException {
        Module m = new Module(null, ue, code, "Module " + code, 3, 2, 1, 5, 1.0, 30, "CC");
        Long id = service.creerModule(m).getId();
        modulesCrees.add(id);
        return id;
    }

    // Les niveau, semestre et UE sont copiés depuis ceux du seed (qui ne sont pas modifiés)
    private static Long creerModuleAutreFormation() throws Exception {
        formationId = formationDAO.save(new Formation(null, "TST_FORM", "Formation de test",
                "Master", "MOYENNE_SEMESTRE_10_NOTE_ELIMINATOIRE_7")).getId();

        Niveau n = niveauDAO.findById(1L).orElseThrow();
        n.setId(null);
        n.setFormationId(formationId);
        niveauId = niveauDAO.save(n).getId();

        Semestre s = semestreDAO.findById(1L).orElseThrow();
        s.setId(null);
        s.setNiveauId(niveauId);
        semestreId = semestreDAO.save(s).getId();

        UniteEnseignement ue = ueDAO.findById(1L).orElseThrow();
        ue.setId(null);
        ue.setSemestreId(semestreId);
        ue.setCode("UE_TST");
        ueId = ueDAO.save(ue).getId();

        return creerModule(ueId, "TST_X");
    }

    private static void viderPrerequis() throws SQLException {
        for (Long id : modulesCrees) moduleDAO.deletePrerequisByModuleId(id);
    }

    // Supprime uniquement ce que ce test a créé
    private static void nettoyer(Set<Long> historiqueAvant) {
        essayer(() -> viderPrerequis());
        essayer(() -> {
            for (HistoriqueProgramme h : historiqueDAO.findAll()) {
                if (!historiqueAvant.contains(h.getId()) && h.getDescriptionModif().contains("TST_")) {
                    historiqueDAO.delete(h.getId());
                }
            }
        });
        for (Long id : modulesCrees) essayer(() -> moduleDAO.delete(id));
        essayer(() -> { if (ueId != null) ueDAO.delete(ueId); });
        essayer(() -> { if (semestreId != null) semestreDAO.delete(semestreId); });
        essayer(() -> { if (niveauId != null) niveauDAO.delete(niveauId); });
        essayer(() -> { if (formationId != null) formationDAO.delete(formationId); });
    }

    private static void essayer(Action action) {
        try {
            action.run();
        } catch (Exception e) {
            System.out.println("  [NETTOYAGE] " + e.getMessage());
        }
    }

    private static String comptage() throws SQLException {
        int prerequis = 0;
        for (Module m : moduleDAO.findAll()) prerequis += moduleDAO.findPrerequisByModuleId(m.getId()).size();
        return "modules=" + moduleDAO.findAll().size()
                + " prerequis=" + prerequis
                + " historique=" + historiqueDAO.findAll().size()
                + " formations=" + formationDAO.findAll().size()
                + " niveaux=" + niveauDAO.findAll().size()
                + " semestres=" + semestreDAO.findAll().size()
                + " ue=" + ueDAO.findAll().size();
    }
}
