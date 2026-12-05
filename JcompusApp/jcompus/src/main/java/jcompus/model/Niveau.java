package jcompus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Niveau {

    private Long id;
    private Long formationId;
    private int numero;
    private String intitule;
    private List<Semestre> semestres = new ArrayList<>();

    public Niveau() {
    }

    public Niveau(Long id, Long formationId, int numero, String intitule) {
        this.id = id;
        this.formationId = formationId;
        this.numero = numero;
        this.intitule = intitule;
    }

    public Niveau(Long id, Long formationId, int numero, String intitule, List<Semestre> semestres) {
        this(id, formationId, numero, intitule);
        setSemestres(semestres);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFormationId() { return formationId; }
    public void setFormationId(Long formationId) { this.formationId = formationId; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public List<Semestre> getSemestres() { return semestres; }
    public void setSemestres(List<Semestre> semestres) {
        this.semestres = (semestres == null) ? new ArrayList<>() : new ArrayList<>(semestres);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Niveau other = (Niveau) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Niveau{id=" + id + ", formationId=" + formationId + ", numero=" + numero
                + ", intitule='" + intitule + "', nbSemestres=" + semestres.size() + '}';
    }
}
