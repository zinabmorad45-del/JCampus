package jcompus.pattern.factory;

import jcompus.exception.JcompusException;

public final class DocumentExportFactory {

    public enum TypeDocument {
        BULLETIN_PDF,
        LISTE_EMARGEMENT_PDF,
        STATISTIQUES_CSV
    }

    private DocumentExportFactory() {
    }

    public static DocumentExporter getExporter(TypeDocument type) throws JcompusException {
        return switch (type) {
            case BULLETIN_PDF -> new BulletinPdfExporter();
            case LISTE_EMARGEMENT_PDF -> (donnees, chemin) -> {
                // TODO (Membre 3 ou 4) : Implémenter la liste d'émargement PDF
                throw new UnsupportedOperationException("Export Émargement PDF à implémenter");
            };
            case STATISTIQUES_CSV -> (donnees, chemin) -> {
                // TODO (Membre 4) : Implémenter l'export CSV avec java.nio.file.Files
                throw new UnsupportedOperationException("Export Statistiques CSV à implémenter");
            };
        };
    }
}