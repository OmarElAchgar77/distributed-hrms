package com.hrms.employee.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "comptes_bancaires")
public class BankAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom_banque")
    private String bankName;

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getBankName() {
		return bankName;
	}

	public void setBankName(String bankName) {
		this.bankName = bankName;
	}

	public String getBankAccountNumber() {
		return bankAccountNumber;
	}

	public void setBankAccountNumber(String bankAccountNumber) {
		this.bankAccountNumber = bankAccountNumber;
	}

	public Employee getEmployee() {
		return employee;
	}

	public void setEmployee(Employee employee) {
		this.employee = employee;
	}

	@Column(name = "rib", nullable = false)
    private String bankAccountNumber;

    @OneToOne(optional = false)
    @JoinColumn(name = "employe_id", nullable = false, unique = true)
    private Employee employee;
}
