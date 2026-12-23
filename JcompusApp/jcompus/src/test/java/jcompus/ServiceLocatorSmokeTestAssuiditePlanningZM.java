package jcompus;

import jcompus.service.AssiduiteService;
import jcompus.service.PlanningService;
import jcompus.ui.ServiceLocator;
public class ServiceLocatorSmokeTestAssuiditePlanningZM {
    public static void main(String[] args) {
        try {
            PlanningService planningService = ServiceLocator.getPlanningService();
            AssiduiteService assiduiteService = ServiceLocator.getAssiduiteService();

            System.out.println("Salles en base : " + planningService.listerSalles().size());
            System.out.println("Justificatifs en attente : " + assiduiteService.getJustificatifsEnAttente().size());
            System.out.println("ServiceLocator OK !");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
