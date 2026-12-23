# Guide Complet JavaFX & UI — Projet JCOMPUS

Ce guide explique comment fonctionne **JavaFX**, comment nous avons structuré l'interface de **JCOMPUS** pour éviter tout conflit Git, et exactement ce que chaque membre doit faire pour créer ses propres vues `.fxml`.

> **Note importante sur le design & la liberté créative :** Le fichier `styles.css` et les maquettes de `MainLayout.fxml` / `LoginView.fxml` sont là comme **base prête à l'emploi** pour nous faire gagner du temps. Mais **sentez-vous totalement libres de modifier** le style, les couleurs, la disposition (layout), ou tout ce qui peut rendre vos écrans plus jolis ou plus pratiques !

---

## 1. Comment fonctionne JavaFX ? (Explication from scratch)

JavaFX est la bibliothèque officielle de Java pour créer des **applications de bureau avec une interface graphique** (fenêtres, boutons, tableaux, formulaires, couleurs).

Le principe de base est super simple — il repose sur **3 concepts visuels** (imaginez un théâtre) :

1. **`Stage` (la fenêtre)** : c'est le cadre de la fenêtre Windows/Mac (avec la croix pour fermer, le bouton pour agrandir et le titre en haut).
2. **`Scene` (le contenu de la fenêtre)** : c'est ce qui est affiché à l'intérieur du `Stage` à un instant T (par exemple : l'écran de connexion *ou* le tableau de bord).
3. **Les composants (`Node`)** : tout ce qu'on pose sur la `Scene` — un bouton (`Button`), un texte (`Label`), un champ de saisie (`TextField`), un tableau (`TableView`), ou des conteneurs pour les ranger (`VBox` en colonne verticale, `HBox` en ligne horizontale, `BorderPane` avec haut/gauche/centre).

### La séparation en 3 fichiers (MVC dans JavaFX)
Plutôt que de tout coder en Java dans un seul gros fichier illisible, JavaFX sépare proprement chaque écran en **3 rôles** :

| Fichier | Rôle | Analogie simple |
|---|---|---|
| **`XxxView.fxml`** | Décrit **ce qu'on voit** à l'écran (en XML). | Le plan de la maison (où sont les portes, fenêtres, meubles). |
| **`XxxController.java`** | Décrit **ce qui se passe** quand on clique ou charge des données (en Java). | L'électricité et la plomberie (ce qui s'active quand on appuie sur un interrupteur). |
| **`styles.css`** | Décrit **l'apparence** (couleurs, polices, ombres, bordures arrondies). | La peinture et la décoration. |

### Les 3 liens magiques entre un `.fxml` et son `Controller`
1. **`fx:controller="jcompus.controller.MonController"`** : écrit sur la toute première balise du `.fxml`, il dit à JavaFX quel fichier Java pilote cet écran.
2. **`fx:id="nomDuComposant"`** : donne un identifiant unique à un élément (ex: `<TextField fx:id="txtNom"/>`). Dans le contrôleur Java, on écrit `@FXML private TextField txtNom;` avec **exactement le même nom** pour pouvoir le lire, le vider ou le cacher depuis Java.
3. **`onAction="#handleAction"`** : relie un clic de bouton à la méthode `@FXML private void handleAction()` dans le contrôleur.

> En résumé : JavaFX lit le fichier `.fxml` grâce à **`FXMLLoader`**, construit la fenêtre avec tous les composants, applique le style **`styles.css`**, puis branche chaque composant et chaque clic à votre **`Controller`** Java.
## 2. Comment nous appliquons cette approche dans JCOMPUS

Au lieu de créer **4 versions différentes de l'application** (une pour Étudiant, une pour Enseignant, une pour Responsable, une pour Admin), nous avons adopté une **architecture SaaS modulaire** :

1. **Un socle partagé (déjà prêt sur `main`)** :
    * `MainApp.java` : point d'entrée JavaFX.
    * `LoginView.fxml` + `LoginController.java` : écran de connexion.
    * `MainLayout.fxml` + `MainLayoutController.java` : le *shell* commun (barre latérale à gauche + barre du haut + zone centrale `contentArea`).
    * `styles.css` : le thème SaaS minimaliste partagé par tout le projet.
2. **Une vue `.fxml` par contrôleur métier** :
    * Chaque membre crée **uniquement** le(s) fichier(s) `.fxml` correspondant à son/ses propre(s) contrôleur(s) dans `src/main/resources/fxml/`.
    * Exemples déjà terminés : `AssiduiteView.fxml` et `PlanningView.fxml`.

### Règle d'or UX : Un utilisateur ne voit QUE ce qu'il a le droit de faire
Dans JavaFX, **désactiver un bouton (`setDisable(true)`) ne suffit pas** pour une interface propre : si un utilisateur n'a pas le droit d'utiliser une fonctionnalité (ex: un étudiant ne doit pas voir le panneau *Traitement des justificatifs* réservé au Responsable), il faut **complètement masquer la section et retirer son espace**.

Pour faire ça proprement, on met toujours les deux lignes ensemble (ou via notre helper `setVisibleAndManaged`) :
```java
private void setVisibleAndManaged(Node node, boolean visible) {
    if (node != null) {
        node.setVisible(visible);
        node.setManaged(visible); // Retire aussi l'espace vide dans la mise en page !
    }
}