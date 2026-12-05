-- ============================================================================
-- JCOMPUS - Schéma de base de données PostgreSQL
-- ============================================================================

DROP SCHEMA IF EXISTS public CASCADE;
CREATE SCHEMA public;

-- ----------------------------------------------------------------------------
-- 1. UTILISATEURS, RÔLES & NOTIFICATIONS
-- ----------------------------------------------------------------------------
CREATE TABLE role (
    id BIGSERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE role_permission (
    role_id BIGINT NOT NULL REFERENCES role(id) ON DELETE CASCADE,
    permission VARCHAR(100) NOT NULL,
    PRIMARY KEY (role_id, permission)
);

CREATE TABLE utilisateur (
    id BIGSERIAL PRIMARY KEY,
    type_utilisateur VARCHAR(20) NOT NULL CHECK (type_utilisateur IN ('ADMIN', 'ETUDIANT', 'ENSEIGNANT', 'RESPONSABLE')),
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    date_naissance DATE,
    adresse TEXT,
    email VARCHAR(150) NOT NULL UNIQUE,
    telephone VARCHAR(30),
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL REFERENCES role(id),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    niveau_acces VARCHAR(50),
    numero_etudiant VARCHAR(50) UNIQUE,
    statut_academique VARCHAR(30),
    grade VARCHAR(80),
    specialite VARCHAR(120),
    domaine_expertise VARCHAR(150),
    fonction VARCHAR(120)
);

CREATE TABLE notification (
    id BIGSERIAL PRIMARY KEY,
    utilisateur_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    message TEXT NOT NULL,
    date_envoi TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lue BOOLEAN NOT NULL DEFAULT FALSE
);

-- ----------------------------------------------------------------------------
-- 2. STRUCTURE PÉDAGOGIQUE & CALENDRIER
-- ----------------------------------------------------------------------------
CREATE TABLE calendrier_universitaire (
    id BIGSERIAL PRIMARY KEY,
    annee_universitaire VARCHAR(20) NOT NULL UNIQUE,
    debut_inscriptions DATE NOT NULL,
    fin_inscriptions DATE NOT NULL,
    date_limite_depot_notes DATE NOT NULL,
    responsable_id BIGINT REFERENCES utilisateur(id)
);

CREATE TABLE formation (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    intitule VARCHAR(200) NOT NULL,
    diplome VARCHAR(100) NOT NULL,
    regle_compensation TEXT
);

CREATE TABLE historique_programme (
    id BIGSERIAL PRIMARY KEY,
    formation_id BIGINT NOT NULL REFERENCES formation(id) ON DELETE CASCADE,
    annee_universitaire VARCHAR(20) NOT NULL,
    entite_modifiee VARCHAR(100) NOT NULL,
    description_modif TEXT NOT NULL,
    date_modification TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE niveau (
    id BIGSERIAL PRIMARY KEY,
    formation_id BIGINT NOT NULL REFERENCES formation(id) ON DELETE CASCADE,
    numero INT NOT NULL,
    intitule VARCHAR(120) NOT NULL,
    UNIQUE (formation_id, numero)
);

CREATE TABLE semestre (
    id BIGSERIAL PRIMARY KEY,
    niveau_id BIGINT NOT NULL REFERENCES niveau(id) ON DELETE CASCADE,
    numero INT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    annee_universitaire VARCHAR(20) NOT NULL
);

CREATE TABLE unite_enseignement (
    id BIGSERIAL PRIMARY KEY,
    semestre_id BIGINT NOT NULL REFERENCES semestre(id) ON DELETE CASCADE,
    code VARCHAR(30) NOT NULL UNIQUE,
    intitule VARCHAR(200) NOT NULL,
    credits_ects INT NOT NULL,
    coefficient DOUBLE PRECISION NOT NULL
);

CREATE TABLE module (
    id BIGSERIAL PRIMARY KEY,
    ue_id BIGINT NOT NULL REFERENCES unite_enseignement(id) ON DELETE CASCADE,
    code VARCHAR(30) NOT NULL UNIQUE,
    intitule VARCHAR(200) NOT NULL,
    volume_horaire_cm INT NOT NULL DEFAULT 0,
    volume_horaire_td INT NOT NULL DEFAULT 0,
    volume_horaire_tp INT NOT NULL DEFAULT 0,
    credits INT NOT NULL,
    coefficient DOUBLE PRECISION NOT NULL,
    capacite_max INT NOT NULL,
    modalite_evaluation VARCHAR(100)
);

CREATE TABLE module_prerequis (
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    prerequis_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    PRIMARY KEY (module_id, prerequis_id),
    CHECK (module_id <> prerequis_id)
);

CREATE TABLE support_cours (
    id BIGSERIAL PRIMARY KEY,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    enseignant_id BIGINT NOT NULL REFERENCES utilisateur(id),
    titre VARCHAR(200) NOT NULL,
    contenu TEXT,
    chemin_fichier VARCHAR(500),
    date_importante DATE
);

-- ----------------------------------------------------------------------------
-- 3. INSCRIPTIONS & DEMANDES DE MODIFICATION
-- ----------------------------------------------------------------------------
CREATE TABLE inscription_administrative (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    formation_id BIGINT NOT NULL REFERENCES formation(id),
    annee_universitaire VARCHAR(20) NOT NULL,
    niveau INT NOT NULL,
    type_mouvement VARCHAR(30) NOT NULL CHECK (type_mouvement IN ('INSCRIPTION', 'REINSCRIPTION', 'TRANSFERT', 'ABANDON')),
    date_inscription DATE NOT NULL DEFAULT CURRENT_DATE,
    UNIQUE (etudiant_id, annee_universitaire)
);

CREATE TABLE inscription_pedagogique (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    annee_universitaire VARCHAR(20) NOT NULL,
    date_inscription DATE NOT NULL DEFAULT CURRENT_DATE,
    valide BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (etudiant_id, module_id, annee_universitaire)
);

CREATE TABLE demande_modification_choix (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    ancien_module_id BIGINT NOT NULL REFERENCES module(id),
    nouveau_module_id BIGINT NOT NULL REFERENCES module(id),
    date_demande DATE NOT NULL DEFAULT CURRENT_DATE,
    motif TEXT NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE', 'ACCEPTEE', 'REFUSEE')),
    traite_par_id BIGINT REFERENCES utilisateur(id)
);

-- ----------------------------------------------------------------------------
-- 4. GROUPES, SALLES, SÉANCES & ASSIDUITÉ
-- ----------------------------------------------------------------------------
CREATE TABLE groupe (
    id BIGSERIAL PRIMARY KEY,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    enseignant_id BIGINT REFERENCES utilisateur(id),
    code_groupe VARCHAR(40) NOT NULL,
    type_groupe VARCHAR(10) NOT NULL CHECK (type_groupe IN ('CM', 'TD', 'TP')),
    capacite_accueil INT NOT NULL
);

CREATE TABLE groupe_etudiant (
    groupe_id BIGINT NOT NULL REFERENCES groupe(id) ON DELETE CASCADE,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    PRIMARY KEY (groupe_id, etudiant_id)
);

CREATE TABLE salle (
    id BIGSERIAL PRIMARY KEY,
    code_salle VARCHAR(40) NOT NULL UNIQUE,
    capacite_accueil INT NOT NULL,
    localisation VARCHAR(150),
    equipements TEXT
);

CREATE TABLE seance (
    id BIGSERIAL PRIMARY KEY,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    groupe_id BIGINT NOT NULL REFERENCES groupe(id) ON DELETE CASCADE,
    salle_id BIGINT NOT NULL REFERENCES salle(id),
    enseignant_id BIGINT NOT NULL REFERENCES utilisateur(id),
    type_activite VARCHAR(30) NOT NULL CHECK (type_activite IN ('CM', 'TD', 'TP', 'EXAMEN', 'SOUTENANCE')),
    date_seance DATE NOT NULL,
    heure_debut TIME NOT NULL,
    heure_fin TIME NOT NULL,
    CHECK (heure_fin > heure_debut)
);

CREATE TABLE absence (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    seance_id BIGINT NOT NULL REFERENCES seance(id) ON DELETE CASCADE,
    date_absence DATE NOT NULL,
    justifiee BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (etudiant_id, seance_id)
);

CREATE TABLE justificatif_absence (
    id BIGSERIAL PRIMARY KEY,
    absence_id BIGINT NOT NULL UNIQUE REFERENCES absence(id) ON DELETE CASCADE,
    chemin_document VARCHAR(500) NOT NULL,
    commentaire TEXT,
    date_depot TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE', 'ACCEPTEE', 'REFUSEE')),
    traite_par_id BIGINT REFERENCES utilisateur(id)
);

-- ----------------------------------------------------------------------------
-- 5. ÉVALUATIONS, NOTES, AUDIT & RÉCLAMATIONS
-- ----------------------------------------------------------------------------
CREATE TABLE evaluation (
    id BIGSERIAL PRIMARY KEY,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    intitule VARCHAR(150) NOT NULL,
    type_modalite VARCHAR(30) NOT NULL CHECK (type_modalite IN ('CONTROLE_CONTINU', 'TP', 'PROJET', 'EXAMEN_FINAL', 'RATTRAPAGE')),
    date_evaluation DATE NOT NULL,
    coefficient DOUBLE PRECISION NOT NULL,
    note_maximale DOUBLE PRECISION NOT NULL DEFAULT 20.0,
    verrouillee BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE note (
    id BIGSERIAL PRIMARY KEY,
    evaluation_id BIGINT NOT NULL REFERENCES evaluation(id) ON DELETE CASCADE,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    valeur DOUBLE PRECISION NOT NULL,
    appreciation TEXT,
    validee BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (evaluation_id, etudiant_id)
);

CREATE TABLE historique_note (
    id BIGSERIAL PRIMARY KEY,
    note_id BIGINT NOT NULL REFERENCES note(id) ON DELETE CASCADE,
    ancienne_valeur DOUBLE PRECISION NOT NULL,
    nouvelle_valeur DOUBLE PRECISION NOT NULL,
    date_modification TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif_justification TEXT NOT NULL,
    auteur_id BIGINT NOT NULL REFERENCES utilisateur(id)
);

CREATE TABLE reclamation_note (
    id BIGSERIAL PRIMARY KEY,
    note_id BIGINT NOT NULL REFERENCES note(id) ON DELETE CASCADE,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    date_reclamation TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    motif TEXT NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE' CHECK (statut IN ('EN_ATTENTE', 'ACCEPTEE', 'REFUSEE')),
    decision_responsable TEXT,
    traite_par_id BIGINT REFERENCES utilisateur(id)
);

-- ----------------------------------------------------------------------------
-- 6. RÉSULTATS, DÉLIBÉRATIONS & BULLETINS
-- ----------------------------------------------------------------------------
CREATE TABLE resultat (
    id BIGSERIAL PRIMARY KEY,
    type_resultat VARCHAR(20) NOT NULL CHECK (type_resultat IN ('MODULE', 'UE', 'SEMESTRE')),
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    moyenne DOUBLE PRECISION NOT NULL,
    valide BOOLEAN NOT NULL DEFAULT FALSE,
    credits_acquis INT NOT NULL DEFAULT 0,
    module_id BIGINT REFERENCES module(id),
    session_examen VARCHAR(20),
    ue_id BIGINT REFERENCES unite_enseignement(id),
    compense BOOLEAN,
    semestre_id BIGINT REFERENCES semestre(id),
    decision_academique VARCHAR(40)
);

CREATE TABLE deliberation (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    annee_universitaire VARCHAR(20) NOT NULL,
    moyenne_generale DOUBLE PRECISION NOT NULL,
    total_credits_acquis INT NOT NULL,
    decision_jury VARCHAR(30) NOT NULL,
    UNIQUE (etudiant_id, annee_universitaire)
);

CREATE TABLE deliberation_dette (
    deliberation_id BIGINT NOT NULL REFERENCES deliberation(id) ON DELETE CASCADE,
    module_id BIGINT NOT NULL REFERENCES module(id) ON DELETE CASCADE,
    PRIMARY KEY (deliberation_id, module_id)
);

CREATE TABLE bulletin (
    id BIGSERIAL PRIMARY KEY,
    etudiant_id BIGINT NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE,
    semestre_id BIGINT NOT NULL REFERENCES semestre(id),
    date_generation DATE NOT NULL DEFAULT CURRENT_DATE,
    moyenne_generale DOUBLE PRECISION NOT NULL,
    decision VARCHAR(50) NOT NULL,
    UNIQUE (etudiant_id, semestre_id)
);

CREATE INDEX idx_utilisateur_email ON utilisateur(email);
CREATE INDEX idx_seance_date ON seance(date_seance);
CREATE INDEX idx_note_etudiant ON note(etudiant_id);
CREATE INDEX idx_inscription_ped_etudiant ON inscription_pedagogique(etudiant_id);