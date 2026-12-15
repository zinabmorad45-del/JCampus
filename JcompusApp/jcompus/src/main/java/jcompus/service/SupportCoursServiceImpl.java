package jcompus.service;

import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.model.SupportCours;
import jcompus.model.enums.RoleType;
import jcompus.model.Groupe;
import jcompus.model.Utilisateur;
import jcompus.model.Module;
import jcompus.model.UniteEnseignement;
import jcompus.model.Semestre;
import jcompus.dao.UniteEnseignementDAO;
import jcompus.dao.SemestreDAO;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SupportCoursServiceImpl implements SupportCoursService {

    private final SupportCoursDAO supportCoursDAO;
    private final ModuleDAO moduleDAO;
    private final GroupeDAO groupeDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final InscriptionAdministrativeDAO inscriptionDAO;
    private final UniteEnseignementDAO ueDAO;
    private final SemestreDAO semestreDAO;

    public SupportCoursServiceImpl() {
        this(new SupportCoursDAOImpl(), new ModuleDAOImpl(), new GroupeDAOImpl(), new UtilisateurDAOImpl(),
             new InscriptionAdministrativeDAOImpl(), new UniteEnseignementDAOImpl(), new SemestreDAOImpl());
    }

    SupportCoursServiceImpl(SupportCoursDAO supportCoursDAO, ModuleDAO moduleDAO,
                            GroupeDAO groupeDAO, UtilisateurDAO utilisateurDAO,
                            InscriptionAdministrativeDAO inscriptionDAO,
                            UniteEnseignementDAO ueDAO, SemestreDAO semestreDAO) {
        this.supportCoursDAO = supportCoursDAO;
        this.moduleDAO = moduleDAO;
        this.groupeDAO = groupeDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.inscriptionDAO = inscriptionDAO;
        this.ueDAO = ueDAO;
        this.semestreDAO = semestreDAO;
    }

    @Override
    public SupportCours publierSupport(SupportCours support) throws JcompusException {
        validerSupportPourPublication(support);
        try {
            return supportCoursDAO.save(support);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la publication du support : " + e.getMessage(), e);
        }
    }

    @Override
    public void supprimerSupport(Long supportId) throws JcompusException {
        if (supportId == null) {
            throw new JcompusException("L'ID du support est obligatoire pour la suppression.");
        }
        try {
            Optional<SupportCours> existant = supportCoursDAO.findById(supportId);
            if (existant.isEmpty()) {
                throw new JcompusException("Support de cours inexistant (ID: " + supportId + ").");
            }
            supportCoursDAO.delete(supportId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la suppression du support : " + e.getMessage(), e);
        }
    }

    @Override
    public List<SupportCours> getSupportsParModule(Long moduleId) throws JcompusException {
        if (moduleId == null) {
            throw new JcompusException("L'ID du module est obligatoire pour consulter les supports.");
        }
        try {
            if (moduleDAO.findById(moduleId).isEmpty()) {
                throw new JcompusException("Module inexistant (ID: " + moduleId + ").");
            }
            return supportCoursDAO.findByModule(moduleId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des supports : " + e.getMessage(), e);
        }
    }

    @Override
    public List<SupportCours> getSupportsParEnseignant(Long enseignantId) throws JcompusException {
        if (enseignantId == null) {
            throw new JcompusException("L'ID de l'enseignant est obligatoire pour consulter les supports.");
        }
        try {
            if (utilisateurDAO.findById(enseignantId).isEmpty()) {
                throw new JcompusException("Enseignant inexistant (ID: " + enseignantId + ").");
            }
            // On récupère tous les supports et on filtre par enseignant
            // (pas de méthode dédiée dans DAO, on fait le filtre en mémoire)
            return supportCoursDAO.findAll().stream()
                    .filter(s -> enseignantId.equals(s.getEnseignantId()))
                    .toList();
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des supports de l'enseignant : " + e.getMessage(), e);
        }
    }

    private void validerSupportPourPublication(SupportCours support) throws JcompusException {
        if (support == null) {
            throw new JcompusException("Le support de cours ne peut pas être null.");
        }

        // Module existe
        if (support.getModuleId() == null) {
            throw new JcompusException("L'ID du module est obligatoire pour publier un support.");
        }
        try {
            if (moduleDAO.findById(support.getModuleId()).isEmpty()) {
                throw new JcompusException("Module inexistant (ID: " + support.getModuleId() + ").");
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification du module : " + e.getMessage(), e);
        }

        // Enseignant existe ET est un enseignant
        if (support.getEnseignantId() == null) {
            throw new JcompusException("L'ID de l'enseignant est obligatoire pour publier un support.");
        }
        Utilisateur enseignant;
        try {
            enseignant = utilisateurDAO.findById(support.getEnseignantId())
                    .orElseThrow(() -> new JcompusException("Enseignant inexistant (ID: " + support.getEnseignantId() + ")."));
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification de l'enseignant : " + e.getMessage(), e);
        }

        RoleType role = enseignant.getRole() != null ? enseignant.getRole().getNom() : null;
        if (role != RoleType.ENSEIGNANT) {
            if (role == RoleType.ETUDIANT) {
                throw new JcompusException("L'utilisateur " + support.getEnseignantId() + " est un étudiant, pas un enseignant.");
            } else if (role == RoleType.RESPONSABLE) {
                throw new JcompusException("L'utilisateur " + support.getEnseignantId() + " est un responsable, pas un enseignant.");
            } else if (role == RoleType.ADMIN) {
                throw new JcompusException("L'utilisateur " + support.getEnseignantId() + " est un administrateur, pas un enseignant.");
            } else {
                throw new JcompusException("L'utilisateur " + support.getEnseignantId() + " n'a pas le rôle d'enseignant (rôle: " + role + ").");
            }
        }

        // L'enseignant doit être affecté au module (enseignant d'au moins un groupe du module)
        try {
            List<Groupe> groupesDuModule = groupeDAO.findByModule(support.getModuleId());
            boolean enseignantAffecte = groupesDuModule.stream()
                    .anyMatch(g -> support.getEnseignantId().equals(g.getEnseignantId()));
            if (!enseignantAffecte) {
                throw new JcompusException("L'enseignant " + support.getEnseignantId() + " n'est affecté à aucun groupe du module " + support.getModuleId() + ".");
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification de l'affectation de l'enseignant : " + e.getMessage(), e);
        }

        // Titre non vide
        if (support.getTitre() == null || support.getTitre().isBlank()) {
            throw new JcompusException("Le titre du support est obligatoire.");
        }

        // Chemin de fichier : si le contenu est vide, le chemin est requis (et inversement ?)
        // Selon les règles : "le fichier n'est PAS copié : seul le chemin est enregistré ; refuse un chemin vide quand un fichier est exigé par la méthode"
        // La méthode publierSupport n'exige pas explicitement un fichier, mais si cheminFichier est fourni, il ne doit pas être vide
        if (support.getCheminFichier() != null && support.getCheminFichier().isBlank()) {
            throw new JcompusException("Le chemin du fichier ne peut pas être vide si fourni.");
        }

        // Si pas de chemin fichier, il faut au moins du contenu ou une date importante
        if ((support.getCheminFichier() == null || support.getCheminFichier().isBlank())
                && (support.getContenu() == null || support.getContenu().isBlank())
                && support.getDateImportante() == null) {
            throw new JcompusException("Le support doit contenir au moins un contenu, un chemin de fichier ou une date importante.");
        }
    }

    // Méthode pour consultation par un étudiant (non dans l'interface, mais nécessaire selon les règles)
    // TODO : exiger l'inscription pédagogique valide au module quand le DAO de la tranche 1 existe
    public List<SupportCours> consulterSupportsEtudiant(Long etudiantId, Long moduleId) throws JcompusException {
        if (etudiantId == null) {
            throw new JcompusException("L'ID de l'étudiant est obligatoire pour consulter les supports.");
        }
        if (moduleId == null) {
            throw new JcompusException("L'ID du module est obligatoire pour consulter les supports.");
        }

        // Étudiant existe ET rôle étudiant
        Utilisateur etudiant;
        try {
            etudiant = utilisateurDAO.findById(etudiantId)
                    .orElseThrow(() -> new JcompusException("Étudiant inexistant (ID: " + etudiantId + ")."));
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification de l'étudiant : " + e.getMessage(), e);
        }

        RoleType role = etudiant.getRole() != null ? etudiant.getRole().getNom() : null;
        if (role != RoleType.ETUDIANT) {
            if (role == RoleType.ENSEIGNANT) {
                throw new JcompusException("L'utilisateur " + etudiantId + " est un enseignant, pas un étudiant.");
            } else if (role == RoleType.RESPONSABLE) {
                throw new JcompusException("L'utilisateur " + etudiantId + " est un responsable, pas un étudiant.");
            } else if (role == RoleType.ADMIN) {
                throw new JcompusException("L'utilisateur " + etudiantId + " est un administrateur, pas un étudiant.");
            } else {
                throw new JcompusException("L'utilisateur " + etudiantId + " n'a pas le rôle d'étudiant (rôle: " + role + ").");
            }
        }

        // Module existe et récupérer l'année universitaire
        Module module;
        UniteEnseignement ue;
        Semestre semestre;
        String anneeUniversitaire;
        try {
            if (moduleDAO.findById(moduleId).isEmpty()) {
                throw new JcompusException("Module inexistant (ID: " + moduleId + ").");
            }
            module = moduleDAO.findById(moduleId).orElseThrow(
                () -> new JcompusException("Module inexistant : " + moduleId));
            ue = ueDAO.findById(module.getUeId()).orElseThrow(
                () -> new JcompusException("UE inexistante : " + module.getUeId()));
            semestre = semestreDAO.findById(ue.getSemestreId()).orElseThrow(
                () -> new JcompusException("Semestre inexistant : " + ue.getSemestreId()));
            anneeUniversitaire = semestre.getAnneeUniversitaire();
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification du module : " + e.getMessage(), e);
        }

        // Exiger une inscription pédagogique valide au module pour l'année universitaire du semestre
        try {
            List<Module> modulesInscrits = inscriptionDAO.getModulesInscrits(etudiantId, anneeUniversitaire);
            boolean estInscrit = modulesInscrits.stream().anyMatch(m -> m.getId().equals(module.getId()));
            if (!estInscrit) {
                throw new JcompusException("L'étudiant " + etudiantId + " n'est pas inscrit pédagogiquement au module "
                    + module.getCode() + " pour l'année universitaire " + anneeUniversitaire + ".");
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification de l'inscription : " + e.getMessage(), e);
        }

        try {
            return supportCoursDAO.findByModule(moduleId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des supports : " + e.getMessage(), e);
        }
    }
}