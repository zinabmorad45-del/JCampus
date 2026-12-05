package jcompus.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Semestre {

    private Long id;
    private Long niveauId;
    private int numero;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String anneeUniversitaire;
    private List<UniteEnseignement> unitesEnseignement = new ArrayList<>();

    public Semestre() {
    }

    public Semestre(Long id, Long niveauId, int numero, LocalDate dateDebut,
                    LocalDate dateFin, String anneeUniversitaire) {
        this.id = id;
        this.niveauId = niveauId;
        this.numero = numero;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.anneeUniversitaire = anneeUniversitaire;
    }

    public Semestre(Long id, Long niveauId, int numero, LocalDate dateDebut, LocalDate dateFin,
                    String anneeUniversitaire, List<UniteEnseignement> unitesEnseignement) {
        this(id, niveauId, numero, dateDebut, dateFin, anneeUniversitaire);
        setUnitesEnseignement(unitesEnseignement);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getNiveauId() { return niveauId; }
    public void setNiveauId(Long niveauId) { this.niveauId = niveauId; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }

    public List<UniteEnseignement> getUnitesEnseignement() { return unitesEnseignement; }
    public void setUnitesEnseignement(List<UniteEnseignement> unitesEnseignement) {
        this.unitesEnseignement = (unitesEnseignement == null)
                ? new ArrayList<>() : new ArrayList<>(unitesEnseignement);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Semestre other = (Semestre) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Semestre{id=" + id + ", niveauId=" + niveauId + ", numero=" + numero
                + ", dateDebut=" + dateDebut + ", dateFin=" + dateFin
                + ", anneeUniversitaire='" + anneeUniversitaire
                + "', nbUE=" + unitesEnseignement.size() + '}';
    }
}
