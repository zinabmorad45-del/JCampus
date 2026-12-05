package jcompus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class Module {

    private Long id;
    private Long ueId;
    private String code;
    private String intitule;
    private int volumeHoraireCM;
    private int volumeHoraireTD;
    private int volumeHoraireTP;
    private int credits;
    private double coefficient;
    private int capaciteMax;
    private String modaliteEvaluation;
    private List<Module> prerequis = new ArrayList<>();

    public Module() {
    }

    public Module(Long id, Long ueId, String code, String intitule,
                  int volumeHoraireCM, int volumeHoraireTD, int volumeHoraireTP,
                  int credits, double coefficient, int capaciteMax, String modaliteEvaluation) {
        this.id = id;
        this.ueId = ueId;
        this.code = code;
        this.intitule = intitule;
        this.volumeHoraireCM = volumeHoraireCM;
        this.volumeHoraireTD = volumeHoraireTD;
        this.volumeHoraireTP = volumeHoraireTP;
        this.credits = credits;
        this.coefficient = coefficient;
        this.capaciteMax = capaciteMax;
        this.modaliteEvaluation = modaliteEvaluation;
    }

    public Module(Long id, Long ueId, String code, String intitule,
                  int volumeHoraireCM, int volumeHoraireTD, int volumeHoraireTP,
                  int credits, double coefficient, int capaciteMax, String modaliteEvaluation,
                  List<Module> prerequis) {
        this(id, ueId, code, intitule, volumeHoraireCM, volumeHoraireTD, volumeHoraireTP,
                credits, coefficient, capaciteMax, modaliteEvaluation);
        setPrerequis(prerequis);
    }

    // ----- Méthode métier locale -----

    /** Volume horaire total = CM + TD + TP. */
    public int getVolumeHoraireTotal() {
        return volumeHoraireCM + volumeHoraireTD + volumeHoraireTP;
    }

    // ----- Getters / Setters -----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUeId() { return ueId; }
    public void setUeId(Long ueId) { this.ueId = ueId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public int getVolumeHoraireCM() { return volumeHoraireCM; }
    public void setVolumeHoraireCM(int volumeHoraireCM) { this.volumeHoraireCM = volumeHoraireCM; }

    public int getVolumeHoraireTD() { return volumeHoraireTD; }
    public void setVolumeHoraireTD(int volumeHoraireTD) { this.volumeHoraireTD = volumeHoraireTD; }

    public int getVolumeHoraireTP() { return volumeHoraireTP; }
    public void setVolumeHoraireTP(int volumeHoraireTP) { this.volumeHoraireTP = volumeHoraireTP; }

    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }

    public double getCoefficient() { return coefficient; }
    public void setCoefficient(double coefficient) { this.coefficient = coefficient; }

    public int getCapaciteMax() { return capaciteMax; }
    public void setCapaciteMax(int capaciteMax) { this.capaciteMax = capaciteMax; }

    public String getModaliteEvaluation() { return modaliteEvaluation; }
    public void setModaliteEvaluation(String modaliteEvaluation) { this.modaliteEvaluation = modaliteEvaluation; }

    public List<Module> getPrerequis() { return prerequis; }
    public void setPrerequis(List<Module> prerequis) {
        this.prerequis = (prerequis == null) ? new ArrayList<>() : new ArrayList<>(prerequis);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Module other = (Module) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    /** Les prérequis sont affichés par code uniquement, pour éviter toute récursion. */
    @Override
    public String toString() {
        return "Module{id=" + id + ", ueId=" + ueId + ", code='" + code + "', intitule='" + intitule
                + "', CM=" + volumeHoraireCM + ", TD=" + volumeHoraireTD + ", TP=" + volumeHoraireTP
                + ", credits=" + credits + ", coefficient=" + coefficient
                + ", capaciteMax=" + capaciteMax + ", modaliteEvaluation='" + modaliteEvaluation
                + "', prerequis=" + prerequis.stream().map(Module::getCode).collect(Collectors.toList()) + '}';
    }
}
