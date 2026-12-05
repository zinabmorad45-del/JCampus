package jcompus.model;

import jcompus.model.enums.TypeActivite;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public class Seance {

    private Long id;
    private Long moduleId;
    private Long groupeId;
    private Long salleId;
    private Long enseignantId;
    private TypeActivite typeActivite;
    private LocalDate date;
    private LocalTime heureDebut;
    private LocalTime heureFin;

    public Seance() {
    }

    public Seance(Long id, Long moduleId, Long groupeId, Long salleId, Long enseignantId,
                  TypeActivite typeActivite, LocalDate date,
                  LocalTime heureDebut, LocalTime heureFin) {
        this.id = id;
        this.moduleId = moduleId;
        this.groupeId = groupeId;
        this.salleId = salleId;
        this.enseignantId = enseignantId;
        this.typeActivite = typeActivite;
        this.date = date;
        this.heureDebut = heureDebut;
        this.heureFin = heureFin;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public Long getGroupeId() { return groupeId; }
    public void setGroupeId(Long groupeId) { this.groupeId = groupeId; }

    public Long getSalleId() { return salleId; }
    public void setSalleId(Long salleId) { this.salleId = salleId; }

    public Long getEnseignantId() { return enseignantId; }
    public void setEnseignantId(Long enseignantId) { this.enseignantId = enseignantId; }

    public TypeActivite getTypeActivite() { return typeActivite; }
    public void setTypeActivite(TypeActivite typeActivite) { this.typeActivite = typeActivite; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getHeureDebut() { return heureDebut; }
    public void setHeureDebut(LocalTime heureDebut) { this.heureDebut = heureDebut; }

    public LocalTime getHeureFin() { return heureFin; }
    public void setHeureFin(LocalTime heureFin) { this.heureFin = heureFin; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Seance other = (Seance) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Seance{id=" + id + ", moduleId=" + moduleId + ", groupeId=" + groupeId
                + ", salleId=" + salleId + ", enseignantId=" + enseignantId
                + ", typeActivite=" + typeActivite + ", date=" + date
                + ", heureDebut=" + heureDebut + ", heureFin=" + heureFin + '}';
    }
}
