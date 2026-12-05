package jcompus.model;

import jcompus.model.enums.TypeGroupe;

import java.util.Objects;

public class Groupe {

    private Long id;
    private Long moduleId;
    private Long enseignantId;
    private String codeGroupe;
    private TypeGroupe typeGroupe;
    private int capaciteAccueil;

    public Groupe() {
    }

    public Groupe(Long id, Long moduleId, Long enseignantId, String codeGroupe,
                  TypeGroupe typeGroupe, int capaciteAccueil) {
        this.id = id;
        this.moduleId = moduleId;
        this.enseignantId = enseignantId;
        this.codeGroupe = codeGroupe;
        this.typeGroupe = typeGroupe;
        this.capaciteAccueil = capaciteAccueil;
    }

    // ----- Méthode métier locale -----

    /** Vrai si le groupe peut encore accueillir au moins un étudiant. */
    public boolean aPlacesDisponibles(int nbInscrits) {
        return nbInscrits < capaciteAccueil;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public Long getEnseignantId() { return enseignantId; }
    public void setEnseignantId(Long enseignantId) { this.enseignantId = enseignantId; }

    public String getCodeGroupe() { return codeGroupe; }
    public void setCodeGroupe(String codeGroupe) { this.codeGroupe = codeGroupe; }

    public TypeGroupe getTypeGroupe() { return typeGroupe; }
    public void setTypeGroupe(TypeGroupe typeGroupe) { this.typeGroupe = typeGroupe; }

    public int getCapaciteAccueil() { return capaciteAccueil; }
    public void setCapaciteAccueil(int capaciteAccueil) { this.capaciteAccueil = capaciteAccueil; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Groupe other = (Groupe) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Groupe{id=" + id + ", moduleId=" + moduleId + ", enseignantId=" + enseignantId
                + ", codeGroupe='" + codeGroupe + "', typeGroupe=" + typeGroupe
                + ", capaciteAccueil=" + capaciteAccueil + '}';
    }
}
