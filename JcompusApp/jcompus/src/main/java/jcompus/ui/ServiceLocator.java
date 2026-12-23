package jcompus.ui;

import jcompus.dao.AbsenceDAO;
import jcompus.dao.AbsenceDAOImpl;
import jcompus.dao.CalendrierUniversitaireDAO;
import jcompus.dao.CalendrierUniversitaireDAOImpl;
import jcompus.dao.GroupeDAO;
import jcompus.dao.GroupeDAOImpl;
import jcompus.dao.JustificatifAbsenceDAO;
import jcompus.dao.JustificatifAbsenceDAOImpl;
import jcompus.dao.SalleDAO;
import jcompus.dao.SalleDAOImpl;
import jcompus.dao.SeanceDAO;
import jcompus.dao.SeanceDAOImpl;
import jcompus.annotation.AuditProxyFactory;
import jcompus.service.AssiduiteService;
import jcompus.service.AssiduiteServiceImpl;
import jcompus.service.AuthService;
import jcompus.service.PlanningService;
import jcompus.service.PlanningServiceImpl;


// Importez ici vos DAOs, implémentations de services et votre AuditProxyFactory "lbnaate brojoola li d5late tinstancier ga3 les services o les doas li kaynin mafiaaxe o ththoome hna "

public class ServiceLocator {



    //----------------------Partie de Zineb Assuidite Serivice + planning service ----------------------------//
    // --- DAOs partagés (instanciés une seule fois) ---
    private static SeanceDAO seanceDAO;

    // --- Services ---
    private static AuthService authService;
    private static PlanningService planningService;
    private static AssiduiteService assiduiteService;

    private ServiceLocator() {}

    // --- Helper DAO partagé ---
    private static SeanceDAO getSeanceDAO() {
        if (seanceDAO == null) {
            seanceDAO = new SeanceDAOImpl();
        }
        return seanceDAO;
    }

    // Exemple d'instance unique (à dupliquer pour chaque service de votre projet)
    public static AuthService getAuthService() {
        if (authService == null) {
            // Exemple :
            // authService = AuditProxyFactory.createProxy(AuthService.class, new AuthServiceImpl(...));
        }
        return authService;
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
}