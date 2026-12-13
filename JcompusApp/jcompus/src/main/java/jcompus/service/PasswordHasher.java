package jcompus.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Hachage des mots de passe, centralisé à un seul endroit.
 * Le seed.sql de l'équipe utilise SHA-256 (hexadécimal, minuscules) :
 * on garde donc cet algorithme. Si l'équipe passe à BCrypt (jbcrypt est déjà dans le pom.xml),
 * seul ce fichier devra changer.
 */
public final class PasswordHasher {

    private PasswordHasher() {
    }

    /** Retourne le SHA-256 du mot de passe, en hexadécimal minuscule (64 caractères). */
    public static String hash(String motDePasseClair) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] octets = digest.digest(motDePasseClair.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(octets);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible sur cette JVM", e);
        }
    }

    /** Compare le mot de passe saisi au hash stocké en base (comparaison à temps constant). */
    public static boolean verifier(String motDePasseClair, String hashStocke) {
        if (motDePasseClair == null || hashStocke == null) {
            return false;
        }
        byte[] calcule = hash(motDePasseClair).getBytes(StandardCharsets.UTF_8);
        byte[] attendu = hashStocke.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(calcule, attendu);
    }
}