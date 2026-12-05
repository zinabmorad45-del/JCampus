package jcompus.model;

import jcompus.model.enums.TypeModalite;

import java.time.LocalDate;
import java.util.Objects;

public class Evaluation {

    private Long id;
    private Long moduleId;
    private String intitule;
    private TypeModalite typeModalite;
    private LocalDate dateEvaluation;
    private double coefficient;
    private double noteMaximale = 20.0;
    private boolean verrouillee;

    public Evaluation() {
    }

    public Evaluation(Long id, Long moduleId, String intitule, TypeModalite typeModalite,
                      LocalDate dateEvaluation, double coefficient,
                      double noteMaximale, boolean verrouillee) {
        this.id = id;
        this.moduleId = moduleId;
        this.intitule = intitule;
        this.typeModalite = typeModalite;
        this.dateEvaluation = dateEvaluation;
        this.coefficient = coefficient;
        this.noteMaximale = noteMaximale;
        this.verrouillee = verrouillee;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public TypeModalite getTypeModalite() { return typeModalite; }
    public void setTypeModalite(TypeModalite typeModalite) { this.typeModalite = typeModalite; }

    public LocalDate getDateEvaluation() { return dateEvaluation; }
    public void setDateEvaluation(LocalDate dateEvaluation) { this.dateEvaluation = dateEvaluation; }

    public double getCoefficient() { return coefficient; }
    public void setCoefficient(double coefficient) { this.coefficient = coefficient; }

    public double getNoteMaximale() { return noteMaximale; }
    public void setNoteMaximale(double noteMaximale) { this.noteMaximale = noteMaximale; }

    public boolean isVerrouillee() { return verrouillee; }
    public void setVerrouillee(boolean verrouillee) { this.verrouillee = verrouillee; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Evaluation other = (Evaluation) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Evaluation{id=" + id + ", moduleId=" + moduleId + ", intitule='" + intitule
                + "', typeModalite=" + typeModalite + ", dateEvaluation=" + dateEvaluation
                + ", coefficient=" + coefficient + ", noteMaximale=" + noteMaximale
                + ", verrouillee=" + verrouillee + '}';
    }
}
