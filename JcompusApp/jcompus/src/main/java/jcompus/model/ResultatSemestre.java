package jcompus.model;

import jcompus.model.enums.DecisionAcademique;

public class ResultatSemestre extends Resultat {

    private Long semestreId;
    private DecisionAcademique decision;

    public ResultatSemestre() {
        super();
    }

    public ResultatSemestre(Long id, Long etudiantId, double moyenne, boolean valide, int creditsAcquis,
                            Long semestreId, DecisionAcademique decision) {
        super(id, etudiantId, moyenne, valide, creditsAcquis);
        this.semestreId = semestreId;
        this.decision = decision;
    }

    /** Un semestre est validé directement si sa moyenne atteint le seuil. */
    @Override
    public void calculer() {
        setValide(getMoyenne() >= SEUIL_VALIDATION);
        if (!isValide()) {
            setCreditsAcquis(0);
        }
    }

    /**
     * Détermine la décision à partir de l'état en mémoire, l'enregistre et la retourne :
     * <ul>
     *   <li>moyenne &gt;= seuil : VALIDE</li>
     *   <li>moyenne &lt; seuil mais {@code valide} positionné (compensation accordée par le Service) :
     *       VALIDE_PAR_COMPENSATION</li>
     *   <li>sinon : NON_VALIDE</li>
     * </ul>
     * Les décisions AJOURNE et PASSAGE_CONDITIONNEL relèvent du jury et sont fixées par le Service via
     * {@link #setDecision(DecisionAcademique)}.
     */
    public DecisionAcademique determinerDecision() {
        if (getMoyenne() >= SEUIL_VALIDATION) {
            decision = DecisionAcademique.VALIDE;
        } else if (isValide()) {
            decision = DecisionAcademique.VALIDE_PAR_COMPENSATION;
        } else {
            decision = DecisionAcademique.NON_VALIDE;
        }
        return decision;
    }

    public Long getSemestreId() { return semestreId; }
    public void setSemestreId(Long semestreId) { this.semestreId = semestreId; }

    public DecisionAcademique getDecision() { return decision; }
    public void setDecision(DecisionAcademique decision) { this.decision = decision; }

    @Override
    public String toString() {
        return "ResultatSemestre{" + super.toString() + ", semestreId=" + semestreId
                + ", decision=" + decision + '}';
    }
}
