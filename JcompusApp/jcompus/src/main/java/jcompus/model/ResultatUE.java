package jcompus.model;

public class ResultatUE extends Resultat {

    private Long ueId;
    private boolean compense;

    public ResultatUE() {
        super();
    }

    public ResultatUE(Long id, Long etudiantId, double moyenne, boolean valide, int creditsAcquis,
                      Long ueId, boolean compense) {
        super(id, etudiantId, moyenne, valide, creditsAcquis);
        this.ueId = ueId;
        this.compense = compense;
    }

    /**
     * Une UE est validée si sa moyenne atteint le seuil, ou si elle a été compensée
     * (le flag {@code compense} est positionné par le Service selon la règle de compensation).
     */
    @Override
    public void calculer() {
        setValide(compense || getMoyenne() >= SEUIL_VALIDATION);
        if (!isValide()) {
            setCreditsAcquis(0);
        }
    }

    public Long getUeId() { return ueId; }
    public void setUeId(Long ueId) { this.ueId = ueId; }

    public boolean isCompense() { return compense; }
    public void setCompense(boolean compense) { this.compense = compense; }

    @Override
    public String toString() {
        return "ResultatUE{" + super.toString() + ", ueId=" + ueId + ", compense=" + compense + '}';
    }
}
