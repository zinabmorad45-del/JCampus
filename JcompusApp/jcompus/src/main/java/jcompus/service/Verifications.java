package jcompus.service;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Petites vérifications de saisie partagées par les services de ce package. */
final class Verifications {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern ANNEE = Pattern.compile("^(\\d{4})-(\\d{4})$");

    private Verifications() {
    }

    static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }

    /** Les emails sont stockés en minuscules pour que la recherche à la connexion soit fiable. */
    static String normaliserEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static boolean emailValide(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    /** Format attendu : 2026-2027 (la deuxième année suit la première). */
    static boolean anneeValide(String annee) {
        if (annee == null) {
            return false;
        }
        Matcher m = ANNEE.matcher(annee);
        return m.matches() && Integer.parseInt(m.group(2)) == Integer.parseInt(m.group(1)) + 1;
    }
}