package jcompus.ui;

import jcompus.service.AuthService;
// Importez ici vos DAOs, implémentations de services et votre AuditProxyFactory "lbnaate brojoola li d5late tinstancier ga3 les services o les doas li kaynin mafiaaxe o ththoome hna "

public class ServiceLocator {

    // Exemple d'instance unique (à dupliquer pour chaque service de votre projet)
    private static AuthService authService;

    private ServiceLocator() {}

    public static AuthService getAuthService() {
        if (authService == null) {
            // Exemple :
            // authService = AuditProxyFactory.createProxy(AuthService.class, new AuthServiceImpl(...));
        }
        return authService;
    }
}