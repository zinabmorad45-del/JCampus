package jcompus.pattern.strategy;

import jcompus.model.Note;
import jcompus.model.Evaluation;
import java.util.List;
import java.util.Map;

public interface CalculMoyenneStrategy {
    /**
     * Calcule la moyenne d'un module à partir des notes et des évaluations associées.
     */
    double calculerMoyenneModule(List<Note> notes, Map<Long, Evaluation> evaluationsMap);

    /**
     * Vérifie si un semestre ou une UE est validé par compensation selon les règles de la formation.
     */
    boolean verifierCompensation(double moyenneGenerale, List<Double> moyennesElements);
}