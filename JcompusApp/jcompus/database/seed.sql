-- ============================================================================
-- JCOMPUS - Jeu de données initiales pour les tests
-- ============================================================================

-- 1. Rôles et permissions
INSERT INTO role (nom) VALUES ('ADMIN'), ('RESPONSABLE'), ('ENSEIGNANT'), ('ETUDIANT');

INSERT INTO role_permission (role_id, permission) VALUES
(1, 'GESTION_COMPTES'), (1, 'GESTION_ROLES'),
(2, 'GESTION_FORMATIONS'), (2, 'PLANIFICATION_EDT'), (2, 'VALIDATION_DELIBERATION'),
(3, 'SAISIE_NOTES'), (3, 'SAISIE_ABSENCES'), (3, 'PUBLICATION_SUPPORTS'),
(4, 'INSCRIPTION_PEDAGOGIQUE'), (4, 'CONSULTATION_RESULTATS');

-- 2. Utilisateurs de test (mot de passe SHA-256 correspondant à "admin123")
INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, actif, niveau_acces)
VALUES ('ADMIN', 'Admin', 'Système', 'admin@jcompus.ma', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 1, TRUE, 'SUPER_ADMIN');

INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, actif, fonction)
VALUES ('RESPONSABLE', 'El Kafhali', 'Said', 'responsable@jcompus.ma', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 2, TRUE, 'Chef de Département Informatique');

INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, actif, grade, specialite, domaine_expertise)
VALUES ('ENSEIGNANT', 'Ghandour', 'Oumaima', 'prof@jcompus.ma', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 3, TRUE, 'Professeur Habilité', 'Génie Logiciel', 'Architecture Logicielle & Java');

INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id, actif, numero_etudiant, statut_academique)
VALUES ('ETUDIANT', 'Morad', 'Zineb', 'etudiant@jcompus.ma', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 4, TRUE, 'ETU2026001', 'INSCRIT');

-- 3. Calendrier universitaire
INSERT INTO calendrier_universitaire (annee_universitaire, debut_inscriptions, fin_inscriptions, date_limite_depot_notes, responsable_id)
VALUES ('2026-2027', '2026-09-01', '2026-09-30', '2027-01-25', 2);

-- 4. Formation, Niveau, Semestre, UE & Modules
INSERT INTO formation (code, intitule, diplome, regle_compensation)
VALUES ('ILCS', 'Ingénierie Logicielle et Cybersécurité', 'Master', 'MOYENNE_SEMESTRE_10_NOTE_ELIMINATOIRE_7');

INSERT INTO niveau (formation_id, numero, intitule) VALUES (1, 1, 'Master 1');

INSERT INTO semestre (niveau_id, numero, date_debut, date_fin, annee_universitaire)
VALUES (1, 1, '2026-09-15', '2027-01-31', '2026-2027');

INSERT INTO unite_enseignement (semestre_id, code, intitule, credits_ects, coefficient)
VALUES (1, 'UE1', 'Développement Avancé & Conception', 10, 4.0);

INSERT INTO module (ue_id, code, intitule, volume_horaire_cm, volume_horaire_td, volume_horaire_tp, credits, coefficient, capacite_max, modalite_evaluation)
VALUES
(1, 'MOD_JAVA', 'Java Avancé et Interfaces Graphiques', 20, 10, 20, 5, 2.0, 40, 'CC (40%) + Projet (60%)'),
(1, 'MOD_ILA', 'Ingénierie Logicielle Avancée', 20, 15, 15, 5, 2.0, 40, 'CC (30%) + Examen Final (70%)');

-- 5. Salles & Groupes
INSERT INTO salle (code_salle, capacite_accueil, localisation, equipements)
VALUES
('AMPHI_A', 120, 'Bâtiment Principal - RDC', 'Vidéoprojecteur;Sono;Tableau Blanc'),
('SALLE_TP1', 35, 'Bloc Informatique - 1er étage', '35 PC Linux/Windows;Vidéoprojecteur');

INSERT INTO groupe (module_id, enseignant_id, code_groupe, type_groupe, capacite_accueil)
VALUES
(1, 3, 'GRP_JAVA_CM1', 'CM', 40),
(1, 3, 'GRP_JAVA_TP1', 'TP', 20);

-- 6. Inscription administrative & pédagogique de démonstration
INSERT INTO inscription_administrative (etudiant_id, formation_id, annee_universitaire, niveau, type_mouvement)
VALUES (4, 1, '2026-2027', 1, 'INSCRIPTION');

INSERT INTO inscription_pedagogique (etudiant_id, module_id, annee_universitaire, valide)
VALUES (4, 1, '2026-2027', TRUE), (4, 2, '2026-2027', TRUE);




-- les donnees de test de partie de memebre 3 zineb
-- dont forget to vider la base pour ne pas avoir des conflits
TRUNCATE TABLE
    bulletin,
    deliberation_dette,
    deliberation,
    resultat,
    reclamation_note,
    historique_note,
    note,
    evaluation,
    justificatif_absence,
    absence,
    seance,
    salle,
    groupe_etudiant,
    groupe,
    demande_modification_choix,
    inscription_pedagogique,
    inscription_administrative,
    support_cours,
    module_prerequis,
    module,
    unite_enseignement,
    semestre,
    niveau,
    historique_programme,
    formation,
    calendrier_universitaire,
    notification,
    utilisateur,
    role_permission,
    role
RESTART IDENTITY CASCADE;




INSERT INTO role (nom) VALUES ('ENSEIGNANT'), ('ETUDIANT') ON CONFLICT DO NOTHING;

INSERT INTO utilisateur (type_utilisateur, nom, prenom, email, mot_de_passe_hash, role_id)
VALUES
  ('ENSEIGNANT', 'Alami', 'Karim', 'k.alami@jcompus.ma', 'hash1', 1),
  ('ETUDIANT', 'Morad', 'Zineb', 'z.morad@jcompus.ma', 'hash2', 2)
ON CONFLICT DO NOTHING;

INSERT INTO formation (code, intitule, diplome) VALUES ('ILCS', 'Ingénierie Logicielle et Cybersécurité', 'Master') ON CONFLICT DO NOTHING;
INSERT INTO niveau (formation_id, numero, intitule) VALUES (1, 1, 'M1') ON CONFLICT DO NOTHING;
INSERT INTO semestre (niveau_id, numero, date_debut, date_fin, annee_universitaire) VALUES (1, 1, '2026-09-15', '2027-01-31', '2026/2027') ON CONFLICT DO NOTHING;
INSERT INTO unite_enseignement (semestre_id, code, intitule, credits_ects, coefficient) VALUES (1, 'UE1', 'Génie Logiciel', 6, 1.0) ON CONFLICT DO NOTHING;
INSERT INTO module (ue_id, code, intitule, credits, coefficient, capacite_max) VALUES (1, 'MOD_JAVA', 'Java Avancé', 3, 1.0, 40) ON CONFLICT DO NOTHING;
INSERT INTO groupe (module_id, enseignant_id, code_groupe, type_groupe, capacite_accueil) VALUES (1, 1, 'GRP_TP1', 'TP', 25) ON CONFLICT DO NOTHING;
INSERT INTO groupe_etudiant (groupe_id, etudiant_id) VALUES (1, 2) ON CONFLICT DO NOTHING;



