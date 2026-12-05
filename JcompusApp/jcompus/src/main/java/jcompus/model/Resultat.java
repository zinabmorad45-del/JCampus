package jcompus.model;

import java.util.Objects;

/**
 * Résultat académique abstrait (module, UE ou semestre).
 * La règle locale de validation (moyenne >= SEUIL_VALIDATION) est portée par calculer().
 */
public abstract class Resultat {

    /** Seuil de validation sur 20. */
    public static final double SEUIL_VALIDATION = 10.0;

    private Long id;
    private Long etudiantId;
    private double moyenne;
    private boolean valide;
    private int creditsAcquis;

    protected Resultat() {
    }

    protected Resultat(Long id, Long etudiantId, double moyenne, boolean valide, int creditsAcquis) {
        this.id = id;
        this.etudiantId = etudiantId;
        this.moyenne = moyenne;
        this.valide = valide;
        this.creditsAcquis = creditsAcquis;
    }

    /** Détermine la validité du résultat à partir de la moyenne (opération locale, en mémoire). */
    public abstract void calculer();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public double getMoyenne() { return moyenne; }
    public void setMoyenne(double moyenne) { this.moyenne = moyenne; }

    public boolean isValide() { return valide; }
    public void setValide(boolean valide) { this.valide = valide; }

    public int getCreditsAcquis() { return creditsAcquis; }
    public void setCreditsAcquis(int creditsAcquis) { this.creditsAcquis = creditsAcquis; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Resultat other = (Resultat) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Resultat{id=" + id + ", etudiantId=" + etudiantId + ", moyenne=" + moyenne
                + ", valide=" + valide + ", creditsAcquis=" + creditsAcquis + '}';
    }
}
