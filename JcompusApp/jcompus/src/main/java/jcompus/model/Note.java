package jcompus.model;

import java.util.Objects;

public class Note {

    private Long id;
    private Long evaluationId;
    private Long etudiantId;
    private double valeur;
    private String appreciation;
    private boolean validee;

    public Note() {
    }

    public Note(Long evaluationId, Long etudiantId, double valeur, String appreciation) {
        this.evaluationId = evaluationId;
        this.etudiantId = etudiantId;
        this.valeur = valeur;
        this.appreciation = appreciation;
        this.validee = false;
    }

    public Note(Long id, Long evaluationId, Long etudiantId, double valeur,
                String appreciation, boolean validee) {
        this.id = id;
        this.evaluationId = evaluationId;
        this.etudiantId = etudiantId;
        this.valeur = valeur;
        this.appreciation = appreciation;
        this.validee = validee;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEvaluationId() { return evaluationId; }
    public void setEvaluationId(Long evaluationId) { this.evaluationId = evaluationId; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public double getValeur() { return valeur; }
    public void setValeur(double valeur) { this.valeur = valeur; }

    public String getAppreciation() { return appreciation; }
    public void setAppreciation(String appreciation) { this.appreciation = appreciation; }

    public boolean isValidee() { return validee; }
    public void setValidee(boolean validee) { this.validee = validee; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Note other = (Note) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Note{id=" + id + ", evaluationId=" + evaluationId + ", etudiantId=" + etudiantId
                + ", valeur=" + valeur + ", appreciation='" + appreciation + "', validee=" + validee + '}';
    }
}
