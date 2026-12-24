package jcompus.controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import jcompus.model.Bulletin;
import jcompus.model.Deliberation;
import jcompus.model.Module;
import jcompus.model.ResultatSemestre;
import jcompus.model.Utilisateur;
import jcompus.service.DeliberationBulletinService;
import jcompus.ui.AlertHelper;
import jcompus.ui.ServiceLocator;
import jcompus.ui.SessionManager;

import java.io.File;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/**
 * Contrôleur des résultats, délibérations, bulletins et statistiques (DeliberationBulletinService).
 * Responsable : calcule, délibère, génère les bulletins, consulte les statistiques.
 * Étudiant : consulte ses bulletins et exporte le PDF.
 *
 * fx:id à prévoir dans DeliberationsView.fxml :
 * - boxResponsable (VBox qui contient tout ce qui est réservé au responsable)
 * - txtEtudiantId, txtSemestreId, txtAnnee, txtResultat (TextArea, lecture seule), txtStatistiques (TextArea, lecture seule)
 * - tblBulletins (colBulId, colBulSemestre, colBulDate, colBulMoyenne, colBulDecision)
 *
 * onAction à prévoir :
 * - #handleCalculerSemestre, #handleValiderDeliberation, #handleGenererBulletin   (responsable)
 * - #handleChargerBulletins, #handleStatistiques, #handleExporterCSV              (responsable)
 * - #handleExporterPDF                                                            (responsable et étudiant)
 */
public class DeliberationBulletinController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Événements du bus qui obligent cet écran à se rafraîchir. */
    private static final Set<String> EVENEMENTS_A_SUIVRE = Set.of("BULLETIN_GENERE", "DELIBERATION_VALIDEE");

    // 1. Composants FXML
    @FXML private VBox boxResponsable;
    @FXML private TextField txtEtudiantId;
    @FXML private TextField txtSemestreId;
    @FXML private TextField txtAnnee;
    @FXML private TextArea txtResultat;
    @FXML private TextArea txtStatistiques;

    @FXML private TableView<Bulletin> tblBulletins;
    @FXML private TableColumn<Bulletin, String> colBulId;
    @FXML private TableColumn<Bulletin, String> colBulSemestre;
    @FXML private TableColumn<Bulletin, String> colBulDate;
    @FXML private TableColumn<Bulletin, String> colBulMoyenne;
    @FXML private TableColumn<Bulletin, String> colBulDecision;

    // 2. Service (via ServiceLocator) et état
    private final DeliberationBulletinService service = ServiceLocator.getDeliberationBulletinService();
    private final ObservableList<Bulletin> bulletinsList = FXCollections.observableArrayList();
    private Long etudiantBulletinsId; // étudiant dont on affiche les bulletins

    // 3. Initialisation
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupTable();
        appliquerPermissions();
        EcouteurEvenements.ecouter(tblBulletins, EVENEMENTS_A_SUIVRE, this::rafraichirEcran);
    }

    private void setupTable() {
        colBulId.setCellValueFactory(c -> txt(c.getValue().getIdBulletin()));
        colBulSemestre.setCellValueFactory(c -> txt("Semestre " + c.getValue().getSemestreId()));
        colBulDate.setCellValueFactory(c -> txt(date(c.getValue().getDateGeneration())));
        colBulMoyenne.setCellValueFactory(c -> txt(fmt(c.getValue().getMoyenneGenerale())));
        colBulDecision.setCellValueFactory(c -> txt(c.getValue().getDecision()));
        tblBulletins.setItems(bulletinsList);
    }

    /** Le responsable voit tout ; l'étudiant ne voit que ses bulletins. */
    private void appliquerPermissions() {
        SessionManager session = SessionManager.getInstance();
        if (!session.isEstConnecte()) {
            return; // mode développement : personne n'est connecté, on laisse tout visible
        }
        boolean responsable = session.isResponsable();
        boxResponsable.setVisible(responsable);
        boxResponsable.setManaged(responsable);
        if (session.isEtudiant()) {
            chargerBulletins(utilisateurConnecteId());
        }
    }

    private void rafraichirEcran() {
        if (etudiantBulletinsId != null) {
            chargerBulletins(etudiantBulletinsId);
        }
    }

    // ===================== Résultats et délibération (Responsable) =====================

    @FXML
    private void handleCalculerSemestre() {
        Long etudiantId = parseLong(txtEtudiantId, "L'étudiant");
        Long semestreId = (etudiantId == null) ? null : parseLong(txtSemestreId, "Le semestre");
        if (etudiantId == null || semestreId == null) {
            return;
        }
        executer(() -> service.calculerResultatSemestre(etudiantId, semestreId),
                rs -> txtResultat.setText(decrireSemestre(etudiantId, semestreId, rs)));
    }

    @FXML
    private void handleValiderDeliberation() {
        Long etudiantId = parseLong(txtEtudiantId, "L'étudiant");
        String annee = (etudiantId == null) ? null : parseAnnee();
        if (etudiantId == null || annee == null) {
            return;
        }
        if (!AlertHelper.showConfirmation("Valider la délibération", "Enregistrer la délibération "
                + annee + " de l'étudiant " + etudiantId + " ? La décision du jury sera calculée et enregistrée.")) {
            return;
        }
        executer(() -> service.validerDeliberationAnnuelle(etudiantId, annee),
                d -> txtResultat.setText(decrireDeliberation(etudiantId, d)));
    }

    @FXML
    private void handleGenererBulletin() {
        Long etudiantId = parseLong(txtEtudiantId, "L'étudiant");
        Long semestreId = (etudiantId == null) ? null : parseLong(txtSemestreId, "Le semestre");
        if (etudiantId == null || semestreId == null) {
            return;
        }
        executer(() -> service.genererBulletinSemestre(etudiantId, semestreId), b -> {
            chargerBulletins(etudiantId);
            AlertHelper.showSuccess("Bulletin généré", "Moyenne " + fmt(b.getMoyenneGenerale())
                    + " / 20 - décision : " + b.getDecision());
        });
    }

    @FXML
    private void handleChargerBulletins() {
        Long etudiantId = parseLong(txtEtudiantId, "L'étudiant");
        if (etudiantId != null) {
            chargerBulletins(etudiantId);
        }
    }

    // ===================== Bulletins (Responsable et Étudiant) =====================

    private void chargerBulletins(Long etudiantId) {
        if (etudiantId == null) {
            bulletinsList.clear();
            return;
        }
        etudiantBulletinsId = etudiantId;
        executer(() -> service.getBulletinsEtudiant(etudiantId), liste -> bulletinsList.setAll(liste));
    }

    @FXML
    private void handleExporterPDF() {
        Bulletin bulletin = tblBulletins.getSelectionModel().getSelectedItem();
        if (bulletin == null) {
            AlertHelper.showWarning("Sélection requise", "Sélectionnez un bulletin dans la liste.");
            return;
        }
        File destination = choisirFichier("Enregistrer le bulletin",
                "bulletin_" + bulletin.getIdBulletin() + ".pdf", "Fichier PDF", "*.pdf");
        if (destination == null) {
            return; // l'utilisateur a annulé
        }
        executer(() -> service.exporterBulletinPDF(bulletin.getIdBulletin(), destination.getPath()),
                fichier -> AlertHelper.showSuccess("Bulletin exporté", "Fichier enregistré :\n" + fichier.getAbsolutePath()));
    }

    // ===================== Statistiques (Responsable) =====================

    @FXML
    private void handleStatistiques() {
        String annee = parseAnnee();
        if (annee == null) {
            return;
        }
        executer(() -> service.genererStatistiquesDepartement(annee),
                stats -> txtStatistiques.setText(decrireStatistiques(stats)));
    }

    @FXML
    private void handleExporterCSV() {
        String annee = parseAnnee();
        if (annee == null) {
            return;
        }
        File destination = choisirFichier("Enregistrer les statistiques",
                "statistiques_" + annee + ".csv", "Fichier CSV", "*.csv");
        if (destination == null) {
            return;
        }
        executer(() -> service.exporterStatistiquesCSV(annee, destination.getPath()),
                fichier -> AlertHelper.showSuccess("Statistiques exportées", "Fichier enregistré :\n" + fichier.getAbsolutePath()));
    }

    // ===================== Affichage des résultats =====================

    private String decrireSemestre(Long etudiantId, Long semestreId, ResultatSemestre rs) {
        return "Étudiant " + etudiantId + " - semestre " + semestreId + "\n"
                + "Moyenne du semestre : " + fmt(rs.getMoyenne()) + " / 20\n"
                + "Crédits acquis : " + rs.getCreditsAcquis() + "\n"
                + "Semestre validé : " + (rs.isValide() ? "oui" : "non") + "\n"
                + "Décision : " + rs.getDecision();
    }

    private String decrireDeliberation(Long etudiantId, Deliberation d) {
        StringBuilder sb = new StringBuilder();
        sb.append("Délibération ").append(d.getAnneeUniversitaire()).append(" - étudiant ").append(etudiantId).append('\n');
        sb.append("Moyenne générale : ").append(fmt(d.getMoyenneGenerale())).append(" / 20\n");
        sb.append("Crédits acquis : ").append(d.getTotalCreditsAcquis()).append('\n');
        sb.append("Décision du jury : ").append(d.getDecisionJury()).append('\n');
        if (d.getDettesPedagogiques() == null || d.getDettesPedagogiques().isEmpty()) {
            sb.append("Aucune dette pédagogique.");
        } else {
            sb.append("Dettes pédagogiques :");
            for (Module m : d.getDettesPedagogiques()) {
                sb.append("\n  - ").append(m.getCode()).append(" : ").append(m.getIntitule());
            }
        }
        return sb.toString();
    }

    private String decrireStatistiques(Map<String, Object> stats) {
        StringBuilder sb = new StringBuilder();
        sb.append("Année universitaire : ").append(stats.get("anneeUniversitaire")).append('\n');
        sb.append("Nombre d'étudiants : ").append(stats.get("nombreEtudiants")).append('\n');
        sb.append("Moyenne générale : ").append(nombre(stats.get("moyenneGenerale"))).append(" / 20\n");
        sb.append("Meilleure moyenne : ").append(nombre(stats.get("meilleureMoyenne"))).append(" / 20\n");
        sb.append("Moyenne minimale : ").append(nombre(stats.get("moyenneMinimale"))).append(" / 20\n");
        sb.append("Crédits moyens : ").append(nombre(stats.get("creditsMoyens"))).append('\n');
        sb.append("Taux de réussite : ").append(nombre(stats.get("tauxReussite"))).append(" %\n");
        sb.append("Répartition des décisions du jury :");
        Object repartition = stats.get("repartitionDecisions");
        if (repartition instanceof Map<?, ?> decisions) {
            for (Map.Entry<?, ?> e : decisions.entrySet()) {
                sb.append("\n  - ").append(e.getKey()).append(" : ").append(e.getValue());
            }
        }
        return sb.toString();
    }

    // ===================== Outils =====================

    /**
     * Exécute une tâche de service HORS du thread JavaFX (CompletableFuture), puis affiche le résultat
     * (ou l'erreur) sur le thread JavaFX avec Platform.runLater. L'écran ne se fige jamais.
     */
    private <T> void executer(Callable<T> tache, Consumer<T> surSucces) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return tache.call();
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }).whenComplete((resultat, erreur) -> Platform.runLater(() -> {
            if (erreur != null) {
                Throwable cause = (erreur.getCause() != null) ? erreur.getCause() : erreur;
                AlertHelper.showError("Opération refusée",
                        cause.getMessage() != null ? cause.getMessage() : cause.toString());
            } else {
                surSucces.accept(resultat);
            }
        }));
    }

    private File choisirFichier(String titre, String nomParDefaut, String description, String motif) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(titre);
        chooser.setInitialFileName(nomParDefaut);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(description, motif));
        Window fenetre = (tblBulletins.getScene() == null) ? null : tblBulletins.getScene().getWindow();
        return chooser.showSaveDialog(fenetre);
    }

    private Long utilisateurConnecteId() {
        Utilisateur utilisateur = SessionManager.getInstance().getUtilisateurConnecte();
        return utilisateur == null ? null : utilisateur.getId();
    }

    private String parseAnnee() {
        String annee = texteOuNull(txtAnnee.getText());
        if (annee == null) {
            AlertHelper.showWarning("Champ requis", "L'année universitaire est obligatoire (exemple : 2026-2027).");
        }
        return annee;
    }

    private Long parseLong(TextField champ, String libelle) {
        String t = texteOuNull(champ.getText());
        if (t == null) {
            AlertHelper.showWarning("Champ requis", libelle + " est obligatoire.");
            return null;
        }
        try {
            return Long.parseLong(t);
        } catch (NumberFormatException e) {
            AlertHelper.showWarning("Valeur invalide", libelle + " doit être un nombre entier.");
            return null;
        }
    }

    private static String texteOuNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private static String fmt(double valeur) {
        return String.format(Locale.FRANCE, "%.2f", valeur);
    }

    private static String nombre(Object valeur) {
        return (valeur instanceof Number n) ? fmt(n.doubleValue()) : String.valueOf(valeur);
    }

    private static String date(LocalDate d) {
        return d == null ? "" : d.format(FORMAT_DATE);
    }

    private static SimpleStringProperty txt(Object valeur) {
        return new SimpleStringProperty(valeur == null ? "" : valeur.toString());
    }
}