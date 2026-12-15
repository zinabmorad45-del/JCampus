package jcompus.service;

import jcompus.dao.*;
import jcompus.exception.JcompusException;
import jcompus.exception.PlacesEpuiseesException;
import jcompus.model.*;
import jcompus.model.Module;
import jcompus.model.enums.TypeGroupe;
import jcompus.model.enums.RoleType;

import java.sql.SQLException;
import java.util.*;

public class ModuleServiceImpl implements ModuleService {

    private final ModuleDAO moduleDAO;
    private final UniteEnseignementDAO ueDAO;
    private final SemestreDAO semestreDAO;
    private final NiveauDAO niveauDAO;
    private final HistoriqueProgrammeDAO historiqueDAO;
    private final GroupeDAO groupeDAO;
    private final GroupeEtudiantDAO groupeEtudiantDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final InscriptionAdministrativeDAO inscriptionDAO;

    // Constructeur existant (inchangé) → délègue au constructeur complet
    public ModuleServiceImpl(ModuleDAO moduleDAO, UniteEnseignementDAO ueDAO,
                             SemestreDAO semestreDAO, NiveauDAO niveauDAO,
                             HistoriqueProgrammeDAO historiqueDAO) {
        this(moduleDAO, ueDAO, semestreDAO, niveauDAO, historiqueDAO,
             new GroupeDAOImpl(), new GroupeEtudiantDAOImpl(), new UtilisateurDAOImpl(),
             new InscriptionAdministrativeDAOImpl());
    }

    // Constructeur complet (package-private) avec tous les DAO
    ModuleServiceImpl(ModuleDAO moduleDAO, UniteEnseignementDAO ueDAO,
                      SemestreDAO semestreDAO, NiveauDAO niveauDAO,
                      HistoriqueProgrammeDAO historiqueDAO,
                      GroupeDAO groupeDAO, GroupeEtudiantDAO groupeEtudiantDAO,
                      UtilisateurDAO utilisateurDAO,
                      InscriptionAdministrativeDAO inscriptionDAO) {
        this.moduleDAO = moduleDAO;
        this.ueDAO = ueDAO;
        this.semestreDAO = semestreDAO;
        this.niveauDAO = niveauDAO;
        this.historiqueDAO = historiqueDAO;
        this.groupeDAO = groupeDAO;
        this.groupeEtudiantDAO = groupeEtudiantDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.inscriptionDAO = inscriptionDAO;
    }

    @Override
    public Module creerModule(Module module) throws JcompusException {
        validerModule(module, true);
        try {
            if (moduleDAO.findByCode(module.getCode()).isPresent()) {
                throw new JcompusException("Le code module '" + module.getCode() + "' existe déjà.");
            }
            Module saved = moduleDAO.save(module);
            try {
                enregistrerHistorique(saved, "Création du module " + saved.getCode());
            } catch (JcompusException e) {
                throw new JcompusException("Module enregistré, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création du module : " + e.getMessage(), e);
        }
    }

    @Override
    public void modifierModule(Module module) throws JcompusException {
        validerModule(module, false);
        try {
            if (moduleDAO.findById(module.getId()).isEmpty()) {
                throw new JcompusException("Le module avec l'ID " + module.getId() + " n'existe pas.");
            }
            Optional<Module> sameCode = moduleDAO.findByCode(module.getCode());
            if (sameCode.isPresent() && !sameCode.get().getId().equals(module.getId())) {
                throw new JcompusException("Le code module '" + module.getCode() + "' est déjà utilisé par un autre module.");
            }
            moduleDAO.update(module);
            try {
                enregistrerHistorique(module, "Modification du module " + module.getCode());
            } catch (JcompusException e) {
                throw new JcompusException("Module modifié, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la modification du module : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Module> getModulesParUE(Long ueId) throws JcompusException {
        try {
            if (ueDAO.findById(ueId).isEmpty()) {
                throw new JcompusException("Unité d'enseignement inexistante (ID: " + ueId + ").");
            }
            return moduleDAO.findByUniteEnseignement(ueId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des modules de l'UE : " + e.getMessage(), e);
        }
    }

    @Override
    public void ajouterPrerequis(Long moduleId, Long prerequisId) throws JcompusException {
        try {
            Module m = moduleDAO.findById(moduleId).orElseThrow(() -> new JcompusException("Module inexistant : " + moduleId));
            Module p = moduleDAO.findById(prerequisId).orElseThrow(() -> new JcompusException("Prérequis inexistant : " + prerequisId));

            if (moduleId.equals(prerequisId)) throw new JcompusException("Un module ne peut pas être son propre prérequis.");
            if (moduleDAO.findPrerequisByModuleId(moduleId).stream().anyMatch(mod -> mod.getId().equals(prerequisId)))
                throw new JcompusException("Le prérequis existe déjà pour ce module.");

            validerMemeFormation(m, p);

            Optional<List<String>> cycle = detecterCycle(m, p);
            if (cycle.isPresent()) throw new JcompusException("Cycle détecté : " + String.join(" -> ", cycle.get()));

            moduleDAO.addPrerequis(moduleId, prerequisId);
            try {
                enregistrerHistorique(m, "Ajout de prérequis : " + p.getCode() + " pour " + m.getCode());
            } catch (JcompusException e) {
                throw new JcompusException("Prérequis ajouté, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) { throw new JcompusException("Erreur DAO : " + e.getMessage(), e); }
    }

    @Override
    public List<Module> getPrerequis(Long moduleId) throws JcompusException {
        try {
            if (moduleDAO.findById(moduleId).isEmpty()) throw new JcompusException("Module inexistant : " + moduleId);
            return moduleDAO.findPrerequisByModuleId(moduleId);
        } catch (SQLException e) { throw new JcompusException("Erreur DAO : " + e.getMessage(), e); }
    }

    // Cherche si, en partant du prérequis, on peut revenir au module (cycle).
    private Optional<List<String>> detecterCycle(Module module, Module prerequis) throws SQLException {
        Deque<Long> stack = new ArrayDeque<>();
        Map<Long, Long> parentMap = new HashMap<>();
        Set<Long> visited = new HashSet<>();
        stack.push(prerequis.getId());

        while (!stack.isEmpty()) {
            Long currentId = stack.pop();
            if (currentId.equals(module.getId())) {
                // Reconstruction du chemin : module -> prérequis -> ... -> module
                List<String> path = new ArrayList<>();
                Long trail = currentId;
                while (trail != null) {
                    path.add(0, moduleDAO.findById(trail).orElseThrow().getCode());
                    trail = parentMap.get(trail);
                }
                path.add(0, module.getCode());
                return Optional.of(path);
            }
            if (visited.add(currentId)) {
                for (Module next : moduleDAO.findPrerequisByModuleId(currentId)) {
                    // Le point de départ n'a jamais de parent, sinon boucle sans fin.
                    if (!next.getId().equals(prerequis.getId())) {
                        parentMap.putIfAbsent(next.getId(), currentId);
                    }
                    stack.push(next.getId());
                }
            }
        }
        return Optional.empty();
    }

    private void validerMemeFormation(Module m, Module p) throws JcompusException, SQLException {
        if (!getFormationId(m).equals(getFormationId(p))) {
            throw new JcompusException("Le prérequis doit appartenir à la même formation.");
        }
    }

    private Long getFormationId(Module m) throws SQLException {
        UniteEnseignement ue = ueDAO.findById(m.getUeId()).orElseThrow();
        Semestre s = semestreDAO.findById(ue.getSemestreId()).orElseThrow();
        return niveauDAO.findById(s.getNiveauId()).orElseThrow().getFormationId();
    }

    private void enregistrerHistorique(Module m, String desc) throws JcompusException {
        try {
            UniteEnseignement ue = ueDAO.findById(m.getUeId()).orElseThrow();
            Semestre s = semestreDAO.findById(ue.getSemestreId()).orElseThrow();
            historiqueDAO.save(new HistoriqueProgramme(niveauDAO.findById(s.getNiveauId()).orElseThrow().getFormationId(), s.getAnneeUniversitaire(), "MODULE", desc));
        } catch (SQLException e) { throw new JcompusException("Erreur histo : " + e.getMessage(), e); }
    }

    private void validerModule(Module module, boolean creation) throws JcompusException {
        if (module == null) throw new JcompusException("Le module ne peut pas être null.");
        if (module.getCode() == null || module.getCode().isEmpty())
            throw new JcompusException("Le code du module est obligatoire.");
        if (module.getIntitule() == null || module.getIntitule().isEmpty())
            throw new JcompusException("L'intitulé du module est obligatoire.");
        if (module.getCredits() <= 0)
            throw new JcompusException("Les crédits doivent être supérieurs à 0.");
        if (module.getCoefficient() <= 0)
            throw new JcompusException("Le coefficient doit être supérieur à 0.");
        if (module.getVolumeHoraireCM() < 0)
            throw new JcompusException("Les volumes horaires ne peuvent pas être négatifs.");
        if (module.getVolumeHoraireTD() < 0)
            throw new JcompusException("Les volumes horaires ne peuvent pas être négatifs.");
        if (module.getVolumeHoraireTP() < 0)
            throw new JcompusException("Les volumes horaires ne peuvent pas être négatifs.");
        if (module.getCapaciteMax() <= 0)
            throw new JcompusException("La capacité maximale doit être supérieure à 0.");
        if (module.getUeId() == null)
            throw new JcompusException("L'ID de l'UE est obligatoire.");
        try {
            if (ueDAO.findById(module.getUeId()).isEmpty())
                throw new JcompusException("L'UE spécifiée (ID: " + module.getUeId() + ") n'existe pas.");
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la vérification de l'UE : " + e.getMessage(), e);
        }
    }

    // ==================== GROUPES ====================

    @Override
    public Groupe creerGroupe(Groupe groupe) throws JcompusException {
        if (groupe == null) throw new JcompusException("Le groupe ne peut pas être null.");
        if (groupe.getModuleId() == null) throw new JcompusException("L'ID du module est obligatoire pour créer un groupe.");
        if (groupe.getCodeGroupe() == null || groupe.getCodeGroupe().isBlank())
            throw new JcompusException("Le code du groupe est obligatoire.");
        if (groupe.getTypeGroupe() == null) throw new JcompusException("Le type de groupe (CM, TD, TP) est obligatoire.");
        if (groupe.getCapaciteAccueil() <= 0) throw new JcompusException("La capacité d'accueil du groupe doit être supérieure à 0.");

        try {
            // Module existe ?
            Module module = moduleDAO.findById(groupe.getModuleId()).orElseThrow(
                () -> new JcompusException("Module inexistant : " + groupe.getModuleId()));

            // Code unique
            if (groupeDAO.findByCode(groupe.getCodeGroupe()).isPresent()) {
                throw new JcompusException("Le code groupe '" + groupe.getCodeGroupe() + "' existe déjà.");
            }

            // Capacité groupe <= capacité max du module
            if (groupe.getCapaciteAccueil() > module.getCapaciteMax()) {
                throw new JcompusException("La capacité du groupe (" + groupe.getCapaciteAccueil()
                    + ") ne peut pas dépasser la capacité max du module (" + module.getCapaciteMax() + ").");
            }

            // Sauvegarde
            Groupe saved = groupeDAO.save(groupe);

            // Historique
            try {
                enregistrerHistoriqueGroupe(module, "Création du groupe " + saved.getCodeGroupe() + " (" + saved.getTypeGroupe() + ")");
            } catch (JcompusException e) {
                throw new JcompusException("Groupe créé, mais erreur d'historisation : " + e.getMessage(), e);
            }
            return saved;
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la création du groupe : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Groupe> getGroupesParModule(Long moduleId) throws JcompusException {
        if (moduleId == null) throw new JcompusException("L'ID du module est obligatoire.");
        try {
            if (moduleDAO.findById(moduleId).isEmpty()) {
                throw new JcompusException("Module inexistant : " + moduleId);
            }
            return groupeDAO.findByModule(moduleId);
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de la récupération des groupes : " + e.getMessage(), e);
        }
    }

    @Override
    public void affecterEnseignantGroupe(Long groupeId, Long enseignantId) throws JcompusException {
        if (groupeId == null) throw new JcompusException("L'ID du groupe est obligatoire.");
        if (enseignantId == null) throw new JcompusException("L'ID de l'enseignant est obligatoire.");

        try {
            // Groupe existe
            Groupe groupe = groupeDAO.findById(groupeId).orElseThrow(
                () -> new JcompusException("Groupe inexistant : " + groupeId));

            // Utilisateur existe ET est un enseignant
            Utilisateur u = utilisateurDAO.findById(enseignantId).orElseThrow(
                () -> new JcompusException("Utilisateur inexistant : " + enseignantId));
            RoleType role = u.getRole() != null ? u.getRole().getNom() : null;
            if (role != RoleType.ENSEIGNANT) {
                if (role == RoleType.ETUDIANT) {
                    throw new JcompusException("L'utilisateur " + enseignantId + " est un étudiant, pas un enseignant.");
                } else if (role == RoleType.RESPONSABLE) {
                    throw new JcompusException("L'utilisateur " + enseignantId + " est un responsable, pas un enseignant.");
                } else if (role == RoleType.ADMIN) {
                    throw new JcompusException("L'utilisateur " + enseignantId + " est un administrateur, pas un enseignant.");
                } else {
                    throw new JcompusException("L'utilisateur " + enseignantId + " n'a pas le rôle d'enseignant (rôle: " + role + ").");
                }
            }

            // Affectation
            Long ancienEnseignantId = groupe.getEnseignantId();
            groupe.setEnseignantId(enseignantId);
            groupeDAO.update(groupe);

            // Historique
            try {
                String desc = "Affectation enseignant au groupe " + groupe.getCodeGroupe();
                if (ancienEnseignantId != null) {
                    desc += " (ancien: " + ancienEnseignantId + " -> nouveau: " + enseignantId + ")";
                } else {
                    desc += " (enseignant: " + enseignantId + ")";
                }
                Module module = moduleDAO.findById(groupe.getModuleId()).orElseThrow();
                enregistrerHistoriqueGroupe(module, desc);
            } catch (JcompusException e) {
                throw new JcompusException("Enseignant affecté, mais erreur d'historisation : " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de l'affectation de l'enseignant : " + e.getMessage(), e);
        }
    }

    @Override
    public void affecterEtudiantGroupe(Long groupeId, Long etudiantId) throws JcompusException {
        if (groupeId == null) throw new JcompusException("L'ID du groupe est obligatoire.");
        if (etudiantId == null) throw new JcompusException("L'ID de l'étudiant est obligatoire.");

        try {
            // Groupe existe
            Groupe groupe = groupeDAO.findById(groupeId).orElseThrow(
                () -> new JcompusException("Groupe inexistant : " + groupeId));

            // Utilisateur existe ET est un étudiant
            Utilisateur u = utilisateurDAO.findById(etudiantId).orElseThrow(
                () -> new JcompusException("Utilisateur inexistant : " + etudiantId));
            RoleType role = u.getRole() != null ? u.getRole().getNom() : null;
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

            // Pas déjà dans ce groupe
            if (groupeEtudiantDAO.existsEtudiantInGroupe(groupeId, etudiantId)) {
                throw new JcompusException("L'étudiant " + etudiantId + " est déjà affecté au groupe " + groupe.getCodeGroupe() + ".");
            }

            // Un seul groupe par type (CM, TD, TP) et par module pour cet étudiant
            List<Groupe> groupesDuModule = groupeDAO.findByModule(groupe.getModuleId());
            for (Groupe g : groupesDuModule) {
                if (g.getId().equals(groupeId)) {
                    continue; // c'est le groupe cible
                }
                if (g.getTypeGroupe() != groupe.getTypeGroupe()) {
                    continue; // type différent, on ignore
                }
                if (groupeEtudiantDAO.existsEtudiantInGroupe(g.getId(), etudiantId)) {
                    throw new JcompusException("L'étudiant " + etudiantId + " appartient déjà à un groupe de type "
                        + groupe.getTypeGroupe() + " pour ce module (groupe: " + g.getCodeGroupe() + ").");
                }
            }

            // Capacité : vérification non atomique (limite connue)
            int nbInscrits = groupeDAO.countEtudiants(groupeId);
            if (nbInscrits >= groupe.getCapaciteAccueil()) {
                throw new PlacesEpuiseesException("Le groupe " + groupe.getCodeGroupe() + " est plein ("
                    + nbInscrits + "/" + groupe.getCapaciteAccueil() + ").");
            }

            // Exiger une inscription pédagogique valide au module pour l'année universitaire du semestre
            Module module = moduleDAO.findById(groupe.getModuleId()).orElseThrow(
                () -> new JcompusException("Module inexistant : " + groupe.getModuleId()));
            UniteEnseignement ue = ueDAO.findById(module.getUeId()).orElseThrow(
                () -> new JcompusException("UE inexistante : " + module.getUeId()));
            Semestre semestre = semestreDAO.findById(ue.getSemestreId()).orElseThrow(
                () -> new JcompusException("Semestre inexistant : " + ue.getSemestreId()));
            String anneeUniversitaire = semestre.getAnneeUniversitaire();

            List<Module> modulesInscrits = inscriptionDAO.getModulesInscrits(etudiantId, anneeUniversitaire);
            boolean estInscrit = modulesInscrits.stream().anyMatch(m -> m.getId().equals(module.getId()));
            if (!estInscrit) {
                throw new JcompusException("L'étudiant " + etudiantId + " n'est pas inscrit pédagogiquement au module "
                    + module.getCode() + " pour l'année universitaire " + anneeUniversitaire + ".");
            }

            // Affectation
            groupeEtudiantDAO.addEtudiant(groupeId, etudiantId);

        } catch (SQLException e) {
            throw new JcompusException("Erreur lors de l'affectation de l'étudiant : " + e.getMessage(), e);
        }
    }

    private void enregistrerHistoriqueGroupe(Module module, String desc) throws JcompusException {
        try {
            UniteEnseignement ue = ueDAO.findById(module.getUeId()).orElseThrow();
            Semestre s = semestreDAO.findById(ue.getSemestreId()).orElseThrow();
            historiqueDAO.save(new HistoriqueProgramme(
                niveauDAO.findById(s.getNiveauId()).orElseThrow().getFormationId(),
                s.getAnneeUniversitaire(),
                "GROUPE",
                desc));
        } catch (SQLException e) { throw new JcompusException("Erreur histo : " + e.getMessage(), e); }
    }
}