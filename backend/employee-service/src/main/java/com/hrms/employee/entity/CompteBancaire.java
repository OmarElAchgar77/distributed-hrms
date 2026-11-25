package com.hrms.employee.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "comptes_bancaires")
public class CompteBancaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nomBanque;

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getNomBanque() {
		return nomBanque;
	}

	public void setNomBanque(String nomBanque) {
		this.nomBanque = nomBanque;
	}

	public String getRib() {
		return rib;
	}

	public void setRib(String rib) {
		this.rib = rib;
	}

	public Employe getEmploye() {
		return employe;
	}

	public void setEmploye(Employe employe) {
		this.employe = employe;
	}

	@Column(nullable = false)
    private String rib;

    @OneToOne(optional = false)
    @JoinColumn(name = "employe_id", nullable = false, unique = true)
    private Employe employe;
}
