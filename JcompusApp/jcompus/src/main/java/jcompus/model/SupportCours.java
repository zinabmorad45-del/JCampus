package jcompus.model;

import java.time.LocalDate;
import java.util.Objects;

public class SupportCours {

    private Long id;
    private Long moduleId;
    private Long enseignantId;
    private String titre;
    private String contenu;
    private String cheminFichier;
    private LocalDate dateImportante;

    public SupportCours() {
    }

    public SupportCours(Long id, Long moduleId, Long enseignantId, String titre,
                        String contenu, String cheminFichier, LocalDate dateImportante) {
        this.id = id;
        this.moduleId = moduleId;
        this.enseignantId = enseignantId;
        this.titre = titre;
        this.contenu = contenu;
        this.cheminFichier = cheminFichier;
        this.dateImportante = dateImportante;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public Long getEnseignantId() { return enseignantId; }
    public void setEnseignantId(Long enseignantId) { this.enseignantId = enseignantId; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }

    public String getCheminFichier() { return cheminFichier; }
    public void setCheminFichier(String cheminFichier) { this.cheminFichier = cheminFichier; }

    public LocalDate getDateImportante() { return dateImportante; }
    public void setDateImportante(LocalDate dateImportante) { this.dateImportante = dateImportante; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SupportCours other = (SupportCours) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() { return Objects.hashCode(id); }

    @Override
    public String toString() {
        return "SupportCours{id=" + id + ", moduleId=" + moduleId + ", enseignantId=" + enseignantId
                + ", titre='" + titre + "', cheminFichier='" + cheminFichier
                + "', dateImportante=" + dateImportante + '}';
    }
}
