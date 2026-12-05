package jcompus.model;

import jcompus.model.enums.DecisionJury;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class Deliberation {

    private Long id;
    private Long etudiantId;
    private String anneeUniversitaire;
    private double moyenneGenerale;
    private int totalCreditsAcquis;
    private List<Module> dettesPedagogiques = new ArrayList<>();
    private DecisionJury decisionJury;

    public Deliberation() {
    }

    public Deliberation(Long id, Long etudiantId, String anneeUniversitaire, double moyenneGenerale,
                        int totalCreditsAcquis, DecisionJury decisionJury) {
        this.id = id;
        this.etudiantId = etudiantId;
        this.anneeUniversitaire = anneeUniversitaire;
        this.moyenneGenerale = moyenneGenerale;
        this.totalCreditsAcquis = totalCreditsAcquis;
        this.decisionJury = decisionJury;
    }

    public Deliberation(Long id, Long etudiantId, String anneeUniversitaire, double moyenneGenerale,
                        int totalCreditsAcquis, List<Module> dettesPedagogiques,
                        DecisionJury decisionJury) {
        this(id, etudiantId, anneeUniversitaire, moyenneGenerale, totalCreditsAcquis, decisionJury);
        setDettesPedagogiques(dettesPedagogiques);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }

    public double getMoyenneGenerale() { return moyenneGenerale; }
    public void setMoyenneGenerale(double moyenneGenerale) { this.moyenneGenerale = moyenneGenerale; }

    public int getTotalCreditsAcquis() { return totalCreditsAcquis; }
    public void setTotalCreditsAcquis(int totalCreditsAcquis) { this.totalCreditsAcquis = totalCreditsAcquis; }

    public List<Module> getDettesPedagogiques() { return dettesPedagogiques; }
    public void setDettesPedagogiques(List<Module> dettesPedagogiques) {
        this.dettesPedagogiques = (dettesPedagogiques == null)
                ? new ArrayList<>() : new ArrayList<>(dettesPedagogiques);
    }

    public DecisionJury getDecisionJury() { return decisionJury; }
    public void setDecisionJury(DecisionJury decisionJury) { this.decisionJury = decisionJury; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Deliberation other = (Deliberation) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Deliberation{id=" + id + ", etudiantId=" + etudiantId
                + ", anneeUniversitaire='" + anneeUniversitaire + "', moyenneGenerale=" + moyenneGenerale
                + ", totalCreditsAcquis=" + totalCreditsAcquis
                + ", dettesPedagogiques=" + dettesPedagogiques.stream().map(Module::getCode).collect(Collectors.toList())
                + ", decisionJury=" + decisionJury + '}';
    }
}
