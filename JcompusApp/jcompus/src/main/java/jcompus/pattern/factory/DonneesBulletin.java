package jcompus.pattern.factory;

import java.time.LocalDate;
import java.util.List;

/** Données d'un bulletin, prêtes à être mises en page par un exporter. */
public record DonneesBulletin(
        String nomEtudiant,
        String numeroEtudiant,
        String libelleSemestre,
        String anneeUniversitaire,
        LocalDate dateGeneration,
        double moyenneGenerale,
        String decision,
        int creditsAcquis,
        List<LigneUE> unites) {

    public record LigneUE(String code, String intitule, double moyenne, boolean valide,
                          boolean compense, int credits, List<LigneModule> modules) {
    }

    public record LigneModule(String code, String intitule, double moyenne, boolean valide, int credits) {
    }
}