package jcompus.ui;

import jcompus.dao.*;
import jcompus.annotation.AuditProxyFactory;
import jcompus.service.*;
import jcompus.pattern.strategy.MoyennePondereeLmdStrategy;


// Importez ici vos DAOs, implémentations de services et votre AuditProxyFactory "lbnaate brojoola li d5late tinstancier ga3 les services o les doas li kaynin mafiaaxe o ththoome hna "

public class ServiceLocator {
    // --- Partie Amal (membre 1) ---
    // --- DAOs partagés (instanciés une seule fois) ---
    private static UtilisateurDAO utilisateurDAO;
    private static RoleDAO roleDAO;
    private static NotificationDAO notificationDAO;
    // --- Services ---
    private static AuthService authService;
    private static InscriptionService inscriptionService;
    private static UtilisateurService utilisateurService;


    //----------------------Partie de Zineb Assuidite Serivice + planning service ----------------------------//
    // --- DAOs partagés (instanciés une seule fois) ---
    private static SeanceDAO seanceDAO;

    // --- Services ---
    private static PlanningService planningService;
    private static AssiduiteService assiduiteService;

    private static FormationService formationService;
    private static ModuleService moduleService;
    private static SupportCoursService supportCoursService;
    // --- Tranche 4 (Hajar) ---
    private static EvaluationService evaluationService;
    private static DeliberationBulletinService deliberationBulletinService;

    private ServiceLocator() {}

    // --- Helper DAO partagé ---
    private static SeanceDAO getSeanceDAO() {
        if (seanceDAO == null) {
            seanceDAO = new SeanceDAOImpl();
        }
        return seanceDAO;
    }

    public static FormationService getFormationService() {
        if (formationService == null) {
            formationService = AuditProxyFactory.createProxy(new FormationServiceImpl(), FormationService.class);
        }
        return formationService;
    }

    public static ModuleService getModuleService() {
        if (moduleService == null) {
            moduleService = AuditProxyFactory.createProxy(
                    new ModuleServiceImpl(
                            new ModuleDAOImpl(),
                            new UniteEnseignementDAOImpl(),
                            new SemestreDAOImpl(),
                            new NiveauDAOImpl(),
                            new HistoriqueProgrammeDAOImpl()),
                    ModuleService.class);
        }
        return moduleService;
    }

    public static SupportCoursService getSupportCoursService() {
        if (supportCoursService == null) {
            supportCoursService = AuditProxyFactory.createProxy(new SupportCoursServiceImpl(), SupportCoursService.class);
        }
        return supportCoursService;
    }

    // --- PlanningService (avec AuditProxy) ---
    public static PlanningService getPlanningService() {
        if (planningService == null) {
            CalendrierUniversitaireDAO calendrierDAO = new CalendrierUniversitaireDAOImpl();
            SalleDAO salleDAO = new SalleDAOImpl();
            GroupeDAO groupeDAO = new GroupeDAOImpl();

            PlanningService realService = new PlanningServiceImpl(
                    calendrierDAO,
                    salleDAO,
                    getSeanceDAO(),
                    groupeDAO
            );
            planningService = AuditProxyFactory.createProxy(realService, PlanningService.class);
        }
        return planningService;
    }

    // --- AssiduiteService (avec AuditProxy) ---
    public static AssiduiteService getAssiduiteService() {
        if (assiduiteService == null) {
            AbsenceDAO absenceDAO = new AbsenceDAOImpl();
            JustificatifAbsenceDAO justificatifAbsenceDAO = new JustificatifAbsenceDAOImpl();

            AssiduiteService realService = new AssiduiteServiceImpl(
                    absenceDAO,
                    justificatifAbsenceDAO,
                    getSeanceDAO()
            );
            assiduiteService = AuditProxyFactory.createProxy(realService, AssiduiteService.class);
        }
        return assiduiteService;
    }

    //---------------------- Partie de Amal (membre 1) : Auth, Inscription et Utilisateur ----------------------------//

    // --- Helpers DAO partagés (utilisés par plusieurs services) ---
    private static UtilisateurDAO getUtilisateurDAO() {
        if (utilisateurDAO == null) {
            utilisateurDAO = new UtilisateurDAOImpl();
        }
        return utilisateurDAO;
    }

    private static RoleDAO getRoleDAO() {
        if (roleDAO == null) {
            roleDAO = new RoleDAOImpl();
        }
        return roleDAO;
    }

    private static NotificationDAO getNotificationDAO() {
        if (notificationDAO == null) {
            notificationDAO = new NotificationDAOImpl();
        }
        return notificationDAO;
    }

    // --- AuthService (avec AuditProxy) : connexion, profil et mot de passe ---
    public static AuthService getAuthService() {
        if (authService == null) {
            AuthService realService = new AuthServiceImpl(
                    getUtilisateurDAO(),
                    getRoleDAO()
            );
            authService = AuditProxyFactory.createProxy(realService, AuthService.class);
        }
        return authService;
    }

    // --- InscriptionService (avec AuditProxy) : inscriptions et demandes de changement de module ---
    public static InscriptionService getInscriptionService() {
        if (inscriptionService == null) {
            InscriptionService realService = new InscriptionServiceImpl(
                    new InscriptionAdministrativeDAOImpl(),
                    new ModuleDAOImpl(),
                    new DemandeModificationChoixDAOImpl(),
                    getUtilisateurDAO(),
                    getNotificationDAO()
            );
            inscriptionService = AuditProxyFactory.createProxy(realService, InscriptionService.class);
        }
        return inscriptionService;
    }

    // --- UtilisateurService (avec AuditProxy) : comptes, rôles et permissions ---
    public static UtilisateurService getUtilisateurService() {
        if (utilisateurService == null) {
            UtilisateurService realService = new UtilisateurServiceImpl(
                    getUtilisateurDAO(),
                    getRoleDAO(),
                    getNotificationDAO()
            );
            utilisateurService = AuditProxyFactory.createProxy(realService, UtilisateurService.class);
        }
        return utilisateurService;
    }

    // ---------------------- Partie :Évaluations, Délibérations & Reporting ----------------------//
    public static EvaluationService getEvaluationService() {
        if (evaluationService == null) {
            EvaluationService realService = new EvaluationServiceImpl(
                    new EvaluationDAOImpl(),
                    new NoteDAOImpl(),
                    new HistoriqueNoteDAOImpl(),
                    new ReclamationNoteDAOImpl());
            evaluationService = AuditProxyFactory.createProxy(realService, EvaluationService.class);
        }
        return evaluationService;
    }

    public static DeliberationBulletinService getDeliberationBulletinService() {
        if (deliberationBulletinService == null) {
            DeliberationBulletinService realService = new DeliberationBulletinServiceImpl(
                    new NoteDAOImpl(),
                    new EvaluationDAOImpl(),
                    new ResultatDAOImpl(),
                    new DeliberationDAOImpl(),
                    new BulletinDAOImpl(),
                    new ModuleDAOImpl(),
                    new UniteEnseignementDAOImpl(),
                    new SemestreDAOImpl(),
                    new UtilisateurDAOImpl(),
                    new MoyennePondereeLmdStrategy());
            deliberationBulletinService = AuditProxyFactory.createProxy(realService, DeliberationBulletinService.class);
        }
        return deliberationBulletinService;
    }
}