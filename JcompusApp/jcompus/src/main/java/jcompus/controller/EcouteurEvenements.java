package jcompus.controller;

import javafx.application.Platform;
import javafx.scene.Node;
import jcompus.reactive.JcompusEvent;
import jcompus.reactive.JcompusEventBus;

import java.util.Set;
import java.util.concurrent.Flow;

/**
 * Observer côté interface : exécute une action sur le thread JavaFX (Platform.runLater)
 * à chaque événement du bus dont le type est dans la liste.
 * L'abonnement s'arrête tout seul quand l'écran n'est plus affiché.
 */
public final class EcouteurEvenements {

    private EcouteurEvenements() {
    }

    public static void ecouter(Node ancre, Set<String> types, Runnable action) {
        JcompusEventBus.getInstance().subscribe(new Flow.Subscriber<JcompusEvent>() {
            @Override
            public void onSubscribe(Flow.Subscription abonnement) {
                abonnement.request(Long.MAX_VALUE);
                Platform.runLater(() -> ancre.sceneProperty().addListener((obs, ancienne, nouvelle) -> {
                    if (nouvelle == null) {
                        abonnement.cancel(); // l'écran a été remplacé : on arrête d'écouter
                    }
                }));
            }

            @Override
            public void onNext(JcompusEvent evenement) {
                if (types.contains(evenement.type())) {
                    Platform.runLater(action);
                }
            }

            @Override
            public void onError(Throwable erreur) {
            }

            @Override
            public void onComplete() {
            }
        });
    }
}