package jcompus.pattern.factory;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jcompus.exception.JcompusException;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/** Exporter PDF (OpenPDF) d'un bulletin de semestre. */
public class BulletinPdfExporter implements DocumentExporter {

    private static final Font TITRE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font GRAS = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);

    @Override
    public File exporter(Object donnees, String cheminDestination) throws JcompusException {
        if (!(donnees instanceof DonneesBulletin d)) {
            throw new JcompusException("Les données du bulletin sont invalides.");
        }
        File fichier = new File(cheminDestination);
        File dossier = fichier.getAbsoluteFile().getParentFile();
        if (dossier != null) {
            dossier.mkdirs();
        }

        Document document = new Document(PageSize.A4, 40, 40, 50, 50);
        try (FileOutputStream sortie = new FileOutputStream(fichier)) {
            PdfWriter.getInstance(document, sortie);
            document.open();

            Paragraph titre = new Paragraph("Bulletin de notes", TITRE);
            titre.setAlignment(Element.ALIGN_CENTER);
            titre.setSpacingAfter(15);
            document.add(titre);

            document.add(new Paragraph("Étudiant : " + d.nomEtudiant(), GRAS));
            document.add(new Paragraph("N° étudiant : " + d.numeroEtudiant(), NORMAL));
            document.add(new Paragraph(d.libelleSemestre() + " - Année " + d.anneeUniversitaire(), NORMAL));
            document.add(new Paragraph("Édité le : " + d.dateGeneration(), NORMAL));

            document.add(construireTableau(d));

            Paragraph bilan = new Paragraph();
            bilan.setSpacingBefore(15);
            bilan.add(new Phrase("Moyenne générale : " + formater(d.moyenneGenerale()) + " / 20\n", GRAS));
            bilan.add(new Phrase("Crédits acquis : " + d.creditsAcquis() + "\n", GRAS));
            bilan.add(new Phrase("Décision : " + d.decision().replace('_', ' '), GRAS));
            document.add(bilan);

            document.close();   // doit être fermé AVANT la fermeture du flux
        } catch (DocumentException | IOException e) {
            throw new JcompusException("Erreur lors de la génération du PDF du bulletin.", e);
        }
        return fichier;
    }

    private PdfPTable construireTableau(DonneesBulletin d) {
        PdfPTable table = new PdfPTable(new float[]{5f, 1.6f, 1.4f, 2.6f});
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);

        for (String entete : new String[]{"Élément", "Moyenne /20", "Crédits", "Résultat"}) {
            PdfPCell cellule = new PdfPCell(new Phrase(entete, GRAS));
            cellule.setBackgroundColor(Color.LIGHT_GRAY);
            cellule.setHorizontalAlignment(Element.ALIGN_CENTER);
            cellule.setPadding(4);
            table.addCell(cellule);
        }
        for (DonneesBulletin.LigneUE ue : d.unites()) {
            ajouterLigne(table, ue.code() + " - " + ue.intitule(), ue.moyenne(), ue.credits(),
                    libelleUE(ue), GRAS, new Color(225, 235, 250));
            for (DonneesBulletin.LigneModule m : ue.modules()) {
                ajouterLigne(table, "    " + m.code() + " - " + m.intitule(), m.moyenne(), m.credits(),
                        m.valide() ? "Validé" : "Non validé", NORMAL, null);
            }
        }
        return table;
    }

    private void ajouterLigne(PdfPTable table, String libelle, double moyenne, int credits,
                              String resultat, Font police, Color fond) {
        String[] valeurs = {libelle, formater(moyenne), String.valueOf(credits), resultat};
        for (int i = 0; i < valeurs.length; i++) {
            PdfPCell cellule = new PdfPCell(new Phrase(valeurs[i], police));
            if (i > 0) {
                cellule.setHorizontalAlignment(Element.ALIGN_CENTER);
            }
            if (fond != null) {
                cellule.setBackgroundColor(fond);
            }
            cellule.setPadding(4);
            table.addCell(cellule);
        }
    }

    private String libelleUE(DonneesBulletin.LigneUE ue) {
        if (ue.compense()) {
            return "Validé par compensation";
        }
        return ue.valide() ? "Validé" : "Non validé";
    }

    private String formater(double valeur) {
        return String.format(Locale.FRANCE, "%.2f", valeur);
    }
}