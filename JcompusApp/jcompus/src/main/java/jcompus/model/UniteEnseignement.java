package jcompus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class UniteEnseignement {

    private Long id;
    private Long semestreId;
    private String code;
    private String intitule;
    private int creditsECTS;
    private double coefficient;
    private List<Module> modules = new ArrayList<>();

    public UniteEnseignement() {
    }

    public UniteEnseignement(Long id, Long semestreId, String code, String intitule,
                             int creditsECTS, double coefficient) {
        this.id = id;
        this.semestreId = semestreId;
        this.code = code;
        this.intitule = intitule;
        this.creditsECTS = creditsECTS;
        this.coefficient = coefficient;
    }

    public UniteEnseignement(Long id, Long semestreId, String code, String intitule,
                             int creditsECTS, double coefficient, List<Module> modules) {
        this(id, semestreId, code, intitule, creditsECTS, coefficient);
        setModules(modules);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSemestreId() { return semestreId; }
    public void setSemestreId(Long semestreId) { this.semestreId = semestreId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public int getCreditsECTS() { return creditsECTS; }
    public void setCreditsECTS(int creditsECTS) { this.creditsECTS = creditsECTS; }

    public double getCoefficient() { return coefficient; }
    public void setCoefficient(double coefficient) { this.coefficient = coefficient; }

    public List<Module> getModules() { return modules; }
    public void setModules(List<Module> modules) {
        this.modules = (modules == null) ? new ArrayList<>() : new ArrayList<>(modules);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UniteEnseignement other = (UniteEnseignement) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "UniteEnseignement{id=" + id + ", semestreId=" + semestreId + ", code='" + code
                + "', intitule='" + intitule + "', creditsECTS=" + creditsECTS
                + ", coefficient=" + coefficient + ", nbModules=" + modules.size() + '}';
    }
}
