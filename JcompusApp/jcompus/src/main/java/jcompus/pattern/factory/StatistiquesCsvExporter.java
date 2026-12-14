package jcompus.pattern.factory;

import com.opencsv.CSVWriter;
import jcompus.exception.JcompusException;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Map;

/** Exporter CSV (opencsv) des statistiques du département : séparateur ';', encodage UTF-8. */
public class StatistiquesCsvExporter implements DocumentExporter {

    private static final char SEPARATEUR = ';';

    @Override
    public File exporter(Object donnees, String cheminDestination) throws JcompusException {
        if (!(donnees instanceof Map<?, ?> stats)) {
            throw new JcompusException("Les statistiques à exporter sont invalides.");
        }
        File fichier = new File(cheminDestination);
        File dossier = fichier.getAbsoluteFile().getParentFile();
        if (dossier != null) {
            dossier.mkdirs();
        }

        try (Writer flux = new OutputStreamWriter(Files.newOutputStream(fichier.toPath()), StandardCharsets.UTF_8);
             CSVWriter csv = new CSVWriter(flux, SEPARATEUR, CSVWriter.DEFAULT_QUOTE_CHARACTER,
                     CSVWriter.DEFAULT_ESCAPE_CHARACTER, CSVWriter.DEFAULT_LINE_END)) {
            flux.write('\uFEFF'); // BOM UTF-8 : Excel affiche correctement les accents

            csv.writeNext(new String[]{"Indicateur", "Valeur"});
            for (Map.Entry<?, ?> e : stats.entrySet()) {
                if (!(e.getValue() instanceof Map)) {
                    csv.writeNext(new String[]{String.valueOf(e.getKey()), formater(e.getValue())});
                }
            }

            csv.writeNext(new String[]{});
            csv.writeNext(new String[]{"Décision du jury", "Nombre d'étudiants"});
            for (Map.Entry<?, ?> e : stats.entrySet()) {
                if (e.getValue() instanceof Map<?, ?> repartition) {
                    for (Map.Entry<?, ?> d : repartition.entrySet()) {
                        csv.writeNext(new String[]{String.valueOf(d.getKey()), formater(d.getValue())});
                    }
                }
            }
        } catch (IOException e) {
            throw new JcompusException("Erreur lors de la génération du CSV des statistiques.", e);
        }
        return fichier;
    }

    /** Décimales avec une virgule (Excel français), entiers tels quels. */
    private String formater(Object valeur) {
        if (valeur instanceof Double || valeur instanceof Float) {
            return String.format(Locale.FRANCE, "%.2f", ((Number) valeur).doubleValue());
        }
        return String.valueOf(valeur);
    }
}