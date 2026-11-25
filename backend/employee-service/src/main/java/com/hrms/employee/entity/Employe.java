package com.hrms.employee.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "employes")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
public class Employe extends Utilisateur {

    public String getMatricule() {
		return matricule;
	}

	public void setMatricule(String matricule) {
		this.matricule = matricule;
	}

	public LocalDate getDateNaissance() {
		return dateNaissance;
	}

	public void setDateNaissance(LocalDate dateNaissance) {
		this.dateNaissance = dateNaissance;
	}

	public String getAdresse() {
		return adresse;
	}

	public void setAdresse(String adresse) {
		this.adresse = adresse;
	}

	public LocalDate getDateEmbauche() {
		return dateEmbauche;
	}

	public void setDateEmbauche(LocalDate dateEmbauche) {
		this.dateEmbauche = dateEmbauche;
	}

	public Departement getDepartement() {
		return departement;
	}

	public void setDepartement(Departement departement) {
		this.departement = departement;
	}

	public Departement getDepartementResponsable() {
		return departementResponsable;
	}

	public void setDepartementResponsable(Departement departementResponsable) {
		this.departementResponsable = departementResponsable;
	}

	public Employe getManager() {
		return manager;
	}

	public void setManager(Employe manager) {
		this.manager = manager;
	}

	public Set<Employe> getSubordonnes() {
		return subordonnes;
	}

	public void setSubordonnes(Set<Employe> subordonnes) {
		this.subordonnes = subordonnes;
	}

	public Poste getPoste() {
		return poste;
	}

	public void setPoste(Poste poste) {
		this.poste = poste;
	}

	public CompteBancaire getCompteBancaire() {
		return compteBancaire;
	}

	public void setCompteBancaire(CompteBancaire compteBancaire) {
		this.compteBancaire = compteBancaire;
	}

	public List<DocumentEmploye> getDocuments() {
		return documents;
	}

	public void setDocuments(List<DocumentEmploye> documents) {
		this.documents = documents;
	}

	public List<Contrat> getContrats() {
		return contrats;
	}

	public void setContrats(List<Contrat> contrats) {
		this.contrats = contrats;
	}

	@Column(nullable = false, unique = true)
    private String matricule;

    private LocalDate dateNaissance;

    private String adresse;

    @Column(nullable = false)
    private LocalDate dateEmbauche;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departement_id", nullable = false)
    private Departement departement;

    @OneToOne(mappedBy = "responsable")
    private Departement departementResponsable;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Employe manager;

    @OneToMany(mappedBy = "manager")
    private Set<Employe> subordonnes = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poste_id", nullable = false)
    private Poste poste;

    @OneToOne(mappedBy = "employe")
    private CompteBancaire compteBancaire;

    @OneToMany(mappedBy = "employe")
    private List<DocumentEmploye> documents = new ArrayList<>();

    @OneToMany(mappedBy = "employe")
    private List<Contrat> contrats = new ArrayList<>();

}
