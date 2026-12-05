package jcompus.model;

import jcompus.model.enums.TypeSession;

public class ResultatModule extends Resultat {

    private Long moduleId;
    private TypeSession session;

    public ResultatModule() {
        super();
    }

    public ResultatModule(Long id, Long etudiantId, double moyenne, boolean valide, int creditsAcquis,
                          Long moduleId, TypeSession session) {
        super(id, etudiantId, moyenne, valide, creditsAcquis);
        this.moduleId = moduleId;
        this.session = session;
    }

    /**
     * Un module est validé si sa moyenne atteint le seuil.
     * Si non validé, aucun crédit n'est acquis (l'attribution des crédits d'un module validé
     * est faite par le Service, qui connaît les crédits du module).
     */
    @Override
    public void calculer() {
        setValide(getMoyenne() >= SEUIL_VALIDATION);
        if (!isValide()) {
            setCreditsAcquis(0);
        }
    }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public TypeSession getSession() { return session; }
    public void setSession(TypeSession session) { this.session = session; }

    @Override
    public String toString() {
        return "ResultatModule{" + super.toString() + ", moduleId=" + moduleId + ", session=" + session + '}';
    }
}
