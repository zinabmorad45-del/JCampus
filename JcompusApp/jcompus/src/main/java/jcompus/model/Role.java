package jcompus.model;

import jcompus.model.enums.RoleType;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Rôle applicatif d'un utilisateur, avec son ensemble de permissions.
 * JavaBean pur : aucune dépendance vers les DAO/Services.
 */
public class Role {

    private Long idRole;
    private RoleType nom;
    private Set<String> permissions = new HashSet<>();

    public Role() {
    }

    public Role(RoleType nom) {
        this.nom = nom;
    }

    public Role(Long idRole, RoleType nom) {
        this.idRole = idRole;
        this.nom = nom;
    }

    public Role(Long idRole, RoleType nom, Set<String> permissions) {
        this.idRole = idRole;
        this.nom = nom;
        setPermissions(permissions);
    }

    // ----- Méthodes métier locales (en mémoire) -----

    public void ajouterPermission(String permission) {
        if (permission != null && !permission.isBlank()) {
            permissions.add(permission.trim());
        }
    }

    public void retirerPermission(String permission) {
        if (permission != null) {
            permissions.remove(permission.trim());
        }
    }

    public boolean aPermission(String permission) {
        return permission != null && permissions.contains(permission.trim());
    }

    // ----- Getters / Setters -----

    public Long getIdRole() {
        return idRole;
    }

    public void setIdRole(Long idRole) {
        this.idRole = idRole;
    }

    public RoleType getNom() {
        return nom;
    }

    public void setNom(RoleType nom) {
        this.nom = nom;
    }

    /** Vue en lecture seule ; utiliser ajouterPermission / retirerPermission pour modifier. */
    public Set<String> getPermissions() {
        return Collections.unmodifiableSet(permissions);
    }

    public void setPermissions(Set<String> permissions) {
        this.permissions = (permissions == null) ? new HashSet<>() : new HashSet<>(permissions);
    }

    // ----- equals / hashCode / toString -----

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Role other = (Role) o;
        return idRole != null && idRole.equals(other.idRole);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idRole);
    }

    @Override
    public String toString() {
        return "Role{idRole=" + idRole + ", nom=" + nom + ", permissions=" + permissions + '}';
    }
}
