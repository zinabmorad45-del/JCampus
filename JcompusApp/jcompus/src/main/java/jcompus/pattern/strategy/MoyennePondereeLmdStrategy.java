package jcompus.pattern.strategy;

import jcompus.model.Evaluation;
import jcompus.model.Note;
import java.util.List;
import java.util.Map;

public class MoyennePondereeLmdStrategy implements CalculMoyenneStrategy {

    private static final double SEUIL_VALIDATION = 10.0;
    private static final double NOTE_ELIMINATOIRE = 7.0;

    @Override
    public double calculerMoyenneModule(List<Note> notes, Map<Long, Evaluation> evaluationsMap) {
        double sommePonderee = 0.0;
        double sommeCoefficients = 0.0;

        for (Note note : notes) {
            Evaluation eval = evaluationsMap.get(note.getEvaluationId());
            if (eval != null && eval.getNoteMaximale() > 0) {
                double noteSur20 = (note.getValeur() / eval.getNoteMaximale()) * 20.0;
                sommePonderee += noteSur20 * eval.getCoefficient();
                sommeCoefficients += eval.getCoefficient();
            }
        }
        return sommeCoefficients > 0 ? Math.round((sommePonderee / sommeCoefficients) * 100.0) / 100.0 : 0.0;
    }

    @Override
    public boolean verifierCompensation(double moyenneGenerale, List<Double> moyennesElements) {
        if (moyenneGenerale < SEUIL_VALIDATION) {
            return false;
        }
        return moyennesElements.stream().noneMatch(m -> m < NOTE_ELIMINATOIRE);
    }
}