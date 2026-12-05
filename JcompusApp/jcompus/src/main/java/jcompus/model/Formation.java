package jcompus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Formation {

    private Long id;
    private String code;
    private String intitule;
    private String diplome;
    private String regleCompensation;
    private List<Niveau> niveaux = new ArrayList<>();

    public Formation() {
    }

    public Formation(Long id, String code, String intitule, String diplome, String regleCompensation) {
        this.id = id;
        this.code = code;
        this.intitule = intitule;
        this.diplome = diplome;
        this.regleCompensation = regleCompensation;
    }

    public Formation(Long id, String code, String intitule, String diplome,
                     String regleCompensation, List<Niveau> niveaux) {
        this(id, code, intitule, diplome, regleCompensation);
        setNiveaux(niveaux);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public String getDiplome() { return diplome; }
    public void setDiplome(String diplome) { this.diplome = diplome; }

    public String getRegleCompensation() { return regleCompensation; }
    public void setRegleCompensation(String regleCompensation) { this.regleCompensation = regleCompensation; }

    public List<Niveau> getNiveaux() { return niveaux; }
    public void setNiveaux(List<Niveau> niveaux) {
        this.niveaux = (niveaux == null) ? new ArrayList<>() : new ArrayList<>(niveaux);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Formation other = (Formation) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Formation{id=" + id + ", code='" + code + "', intitule='" + intitule
                + "', diplome='" + diplome + "', regleCompensation='" + regleCompensation
                + "', nbNiveaux=" + niveaux.size() + '}';
    }
}
