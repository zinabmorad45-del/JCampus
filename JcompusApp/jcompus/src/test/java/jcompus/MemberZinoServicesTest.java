package jcompus;

import jcompus.annotation.AuditProxyFactory;
import jcompus.dao.GroupeDAO;
import jcompus.dao.AbsenceDAOImpl;
import jcompus.dao.CalendrierUniversitaireDAOImpl;
import jcompus.dao.JustificatifAbsenceDAOImpl;
import jcompus.dao.SalleDAOImpl;
import jcompus.dao.SeanceDAOImpl;
import jcompus.exception.ConflitHoraireException;
import jcompus.exception.JcompusException;
import jcompus.exception.PlacesEpuiseesException;
import jcompus.model.Absence;
import jcompus.model.CalendrierUniversitaire;
import jcompus.model.Groupe;
import jcompus.model.JustificatifAbsence;
import jcompus.model.Salle;
import jcompus.model.Seance;
import jcompus.model.enums.StatutDemande;
import jcompus.model.enums.TypeActivite;
import jcompus.model.enums.TypeGroupe;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;
import jcompus.service.AssiduiteService;
import jcompus.service.PlanningService;
import jcompus.service.AssiduiteServiceImpl;
import jcompus.service.PlanningServiceImpl;

import java.lang.reflect.UndeclaredThrowableException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Flow;

public class MemberZinoServicesTest {

    public static void main(String[] args) {
        System.out.println("=== DÉMARRAGE DES TESTS JCOMPUS (PLANNING & ASSIDUITÉ) ===");

        // 1. Abonnement au bus réactif pour vérifier les notifications temps réel
        List<JcompusEvent> eventsRecus = new ArrayList<>();
        JcompusEventBus.getInstance().subscribe(new Flow.Subscriber<>() {
            private Flow.Subscription subscription;

            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                this.subscription = subscription;
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(JcompusEvent item) {
                eventsRecus.add(item);
                System.out.println("[EVENT BUS] -> " + item.type() + " : " + item.message());
            }

            @Override
            public void onError(Throwable throwable) {
                throwable.printStackTrace();
            }

            @Override
            public void onComplete() {
            }
        });

        // 2. Stub autonome pour GroupeDAO (en attendant la classe de la coéquipière)
        GroupeDAO groupeDaoStub = creerGroupeDaoStub();

        // 3. Instanciation des services via AuditProxyFactory
        PlanningService planningService = AuditProxyFactory.createProxy(
                new PlanningServiceImpl(
                        new CalendrierUniversitaireDAOImpl(),
                        new SalleDAOImpl(),
                        new SeanceDAOImpl(),
                        groupeDaoStub
                ),
                PlanningService.class
        );

        AssiduiteService assiduiteService = AuditProxyFactory.createProxy(
                new AssiduiteServiceImpl(
                        new AbsenceDAOImpl(),
                        new JustificatifAbsenceDAOImpl(),
                        new SeanceDAOImpl()
                ),
                AssiduiteService.class
        );

        try {
            // =========================================================================
            // PARTIE A : TESTS PLANNING SERVICE
            // =========================================================================
            System.out.println("\n--- TEST 1 : Calendrier Universitaire ---");
            CalendrierUniversitaire cal = new CalendrierUniversitaire(
                    null, "2026/2027",
                    LocalDate.of(2026, 9, 1),
                    LocalDate.of(2026, 9, 30),
                    LocalDate.of(2027, 2, 10),
                    1L
            );
            cal = planningService.enregistrerCalendrier(cal);
            assertCondition(cal.getId() != null, "Calendrier enregistré avec ID");
            assertCondition(planningService.getCalendrierParAnnee("2026/2027") != null, "Lecture calendrier par année");

            System.out.println("\n--- TEST 2 : Salles & Disponibilités ---");
            Salle grandeSalle = planningService.creerSalle(
                    new Salle(null, "AMPHI_A", 100, "Bâtiment Principale", List.of("Projecteur", "Sono"))
            );
            Salle petiteSalle = planningService.creerSalle(
                    new Salle(null, "SALLE_MINI", 10, "Annexe", List.of("Tableau"))
            );
            assertCondition(planningService.listerSalles().size() >= 2, "Liste des salles non vide");

            System.out.println("\n--- TEST 3 : Séances, Capacité & Conflits Horaires ---");
            LocalDate dateCours = LocalDate.of(2026, 12, 15);
            LocalTime hDebut = LocalTime.of(9, 0);
            LocalTime hFin = LocalTime.of(11, 0);

            // 3.1 Test capacité insuffisante (SALLE_MINI 10 places vs GRP_TP1 25 places)
            try {
                planningService.planifierOuModifierSeance(new Seance(
                        null, 1L, 1L, petiteSalle.getId(), 1L,
                        TypeActivite.TP, dateCours, hDebut, hFin
                ));
                throw new AssertionError("Aurait dû lever PlacesEpuiseesException !");
            } catch (Exception e) {
                Throwable cause = unwrapException(e);
                assertCondition(cause instanceof PlacesEpuiseesException,
                        "PlacesEpuiseesException levée pour salle trop petite : " + cause.getMessage());
            }

            // 3.2 Planification valide
            Seance seanceValide = planningService.planifierOuModifierSeance(new Seance(
                    null, 1L, 1L, grandeSalle.getId(), 1L,
                    TypeActivite.TP, dateCours, hDebut, hFin
            ));
            assertCondition(seanceValide.getId() != null, "Séance valide planifiée (ID=" + seanceValide.getId() + ")");

            // 3.3 Vérifier que AMPHI_A n'est plus disponible sur ce créneau
            List<Salle> dispos = planningService.getSallesDisponibles(dateCours, hDebut, hFin, 20);
            boolean amphiEncoreDispo = dispos.stream().anyMatch(s -> s.getId().equals(grandeSalle.getId()));
            assertCondition(!amphiEncoreDispo, "AMPHI_A filtrée hors des salles disponibles pendant le créneau");

            // 3.4 Test conflit horaire (chevauchement 10h00 - 12h00)
            try {
                planningService.planifierOuModifierSeance(new Seance(
                        null, 1L, 1L, grandeSalle.getId(), 1L,
                        TypeActivite.TP, dateCours, LocalTime.of(10, 0), LocalTime.of(12, 0)
                ));
                throw new AssertionError("Aurait dû lever ConflitHoraireException !");
            } catch (Exception e) {
                Throwable cause = unwrapException(e);
                assertCondition(cause instanceof ConflitHoraireException,
                        "ConflitHoraireException levée sur chevauchement : " + cause.getMessage());
            }

            // 3.5 Consultation emplois du temps
            assertCondition(!planningService.getEmploiDuTempsEtudiant(2L).isEmpty(), "Emploi du temps étudiant récupéré");
            assertCondition(!planningService.getEmploiDuTempsEnseignant(1L).isEmpty(), "Emploi du temps enseignant récupéré");
            assertCondition(!planningService.getSeancesParGroupe(1L).isEmpty(), "Séances par groupe récupérées");
            assertCondition(!planningService.getSeancesParModule(1L).isEmpty(), "Séances par module récupérées");
            assertCondition(!planningService.getSeancesParSalle(grandeSalle.getId()).isEmpty(), "Séances par salle récupérées");

            // =========================================================================
            // PARTIE B : TESTS ASSIDUITÉ SERVICE
            // =========================================================================
            System.out.println("\n--- TEST 4 : Enregistrement d'Absence & Anti-doublon ---");
            Absence absence = assiduiteService.enregistrerAbsence(2L, seanceValide.getId());
            assertCondition(absence.getId() != null && !absence.isJustifiee(), "Absence enregistrée non justifiée");
            assertCondition(assiduiteService.compterAbsencesNonJustifiees(2L) == 1, "Compteur absences non justifiées = 1");

            // 4.1 Test doublon absence
            try {
                assiduiteService.enregistrerAbsence(2L, seanceValide.getId());
                throw new AssertionError("Aurait dû refuser le doublon d'absence !");
            } catch (Exception e) {
                Throwable cause = unwrapException(e);
                assertCondition(cause instanceof JcompusException, "Doublon d'absence bloqué : " + cause.getMessage());
            }

            System.out.println("\n--- TEST 5 : Dépôt & Validation de Justificatif ---");
            JustificatifAbsence justif = assiduiteService.deposerJustificatif(
                    absence.getId(), "/docs/certificat_medical.pdf", "Consultation médicale urgente"
            );
            assertCondition(justif.getStatut() == StatutDemande.EN_ATTENTE, "Justificatif créé EN_ATTENTE");
            assertCondition(!assiduiteService.getJustificatifsEnAttente().isEmpty(), "Justificatif visible en attente");

            assiduiteService.traiterJustificatif(justif.getId(), StatutDemande.ACCEPTEE);
            assertCondition(assiduiteService.compterAbsencesNonJustifiees(2L) == 0,
                    "Après acceptation du justificatif, absences non justifiées = 0");
            assertCondition(assiduiteService.estEligibleExamen(2L, 1L),
                    "Étudiant éligible à l'examen du module 1");

            // =========================================================================
            // PARTIE C : NETTOYAGE & VÉRIFICATION DES ÉVÉNEMENTS RÉACTIFS
            // =========================================================================
            System.out.println("\n--- TEST 6 : Annulation de séance & Bus Réactif ---");
            planningService.annulerSeance(seanceValide.getId());
            Thread.sleep(200); // Laisser le SubmissionPublisher asynchrone livrer le dernier événement
            assertCondition(eventsRecus.size() >= 4, "Événements réactifs reçus : " + eventsRecus.size());

            System.out.println("\n=========================================================");
            System.out.println("SUCCÈS TOTAL : TOUS LES TESTS SONT PASSÉS AU VERT !");
            System.out.println("=========================================================");

        } catch (Throwable t) {
            System.err.println("\nÉCHEC D'UN TEST :");
            t.printStackTrace();
        }
    }

    private static Throwable unwrapException(Throwable t) {
        if (t instanceof UndeclaredThrowableException && t.getCause() != null) {
            return t.getCause().getCause() != null ? t.getCause().getCause() : t.getCause();
        }
        return t;
    }

    private static void assertCondition(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Échec assertion : " + message);
        }
        System.out.println("[OK] " + message);
    }

    private static GroupeDAO creerGroupeDaoStub() {
        Groupe groupeTest = new Groupe(1L, 1L, 1L, "GRP_TP1", TypeGroupe.TP, 25);
        return new GroupeDAO() {
            @Override
            public Optional<Groupe> findById(Long id) {
                return id != null && id == 1L ? Optional.of(groupeTest) : Optional.empty();
            }
            @Override public int countEtudiantsInGroupe(Long groupeId) { return 15; }
            @Override public List<Groupe> findByModuleId(Long moduleId) { return List.of(groupeTest); }
            @Override public List<Groupe> findByEnseignantId(Long enseignantId) { return List.of(groupeTest); }
            @Override public void affecterEnseignant(Long groupeId, Long enseignantId) {}
            @Override public void inscrireEtudiant(Long groupeId, Long etudiantId) {}
            @Override public Groupe save(Groupe entity) { return entity; }
            @Override public void update(Groupe entity) {}
            @Override public void delete(Long id) {}
            @Override public List<Groupe> findAll() { return List.of(groupeTest); }
        };
    }
}