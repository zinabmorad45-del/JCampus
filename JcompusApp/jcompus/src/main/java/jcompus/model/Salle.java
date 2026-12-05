package jcompus.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Salle {

    private Long id;
    private String codeSalle;
    private int capaciteAccueil;
    private String localisation;
    private List<String> equipements = new ArrayList<>();

    public Salle() {
    }

    public Salle(Long id, String codeSalle, int capaciteAccueil, String localisation) {
        this.id = id;
        this.codeSalle = codeSalle;
        this.capaciteAccueil = capaciteAccueil;
        this.localisation = localisation;
    }

    public Salle(Long id, String codeSalle, int capaciteAccueil, String localisation,
                 List<String> equipements) {
        this(id, codeSalle, capaciteAccueil, localisation);
        setEquipements(equipements);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodeSalle() { return codeSalle; }
    public void setCodeSalle(String codeSalle) { this.codeSalle = codeSalle; }

    public int getCapaciteAccueil() { return capaciteAccueil; }
    public void setCapaciteAccueil(int capaciteAccueil) { this.capaciteAccueil = capaciteAccueil; }

    public String getLocalisation() { return localisation; }
    public void setLocalisation(String localisation) { this.localisation = localisation; }

    public List<String> getEquipements() { return equipements; }
    public void setEquipements(List<String> equipements) {
        this.equipements = (equipements == null) ? new ArrayList<>() : new ArrayList<>(equipements);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Salle other = (Salle) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "Salle{id=" + id + ", codeSalle='" + codeSalle + "', capaciteAccueil=" + capaciteAccueil
                + ", localisation='" + localisation + "', equipements=" + equipements + '}';
    }
}
