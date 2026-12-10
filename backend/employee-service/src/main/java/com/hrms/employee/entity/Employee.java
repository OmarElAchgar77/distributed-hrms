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
public class Employee extends User {

    public String getEmployeeNumber() {
		return employeeNumber;
	}

	public void setEmployeeNumber(String employeeNumber) {
		this.employeeNumber = employeeNumber;
	}

	public LocalDate getBirthDate() {
		return birthDate;
	}

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public LocalDate getHireDate() {
		return hireDate;
	}

	public void setHireDate(LocalDate hireDate) {
		this.hireDate = hireDate;
	}

	public Department getDepartment() {
		return department;
	}

	public void setDepartment(Department department) {
		this.department = department;
	}

	public Department getDepartmentLed() {
		return departmentLed;
	}

	public void setDepartmentLed(Department departmentLed) {
		this.departmentLed = departmentLed;
	}

	public Employee getManager() {
		return manager;
	}

	public void setManager(Employee manager) {
		this.manager = manager;
	}

	public Set<Employee> getSubordinates() {
		return subordinates;
	}

	public void setSubordinates(Set<Employee> subordinates) {
		this.subordinates = subordinates;
	}

	public Position getPosition() {
		return position;
	}

	public void setPosition(Position position) {
		this.position = position;
	}

	public BankAccount getBankAccount() {
		return bankAccount;
	}

	public void setBankAccount(BankAccount bankAccount) {
		this.bankAccount = bankAccount;
	}

	public List<EmployeeDocument> getDocuments() {
		return documents;
	}

	public void setDocuments(List<EmployeeDocument> documents) {
		this.documents = documents;
	}

	public List<Contract> getContracts() {
		return contracts;
	}

	public void setContracts(List<Contract> contracts) {
		this.contracts = contracts;
	}

	@Column(name = "matricule", nullable = false, unique = true)
    private String employeeNumber;

    @Column(name = "date_naissance")
    private LocalDate birthDate;

    @Column(name = "adresse")
    private String address;

    @Column(name = "date_embauche", nullable = false)
    private LocalDate hireDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "departement_id", nullable = false)
    private Department department;

    @OneToOne(mappedBy = "head")
    private Department departmentLed;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id",nullable = true)
    private Employee manager;

    @OneToMany(mappedBy = "manager")
    private Set<Employee> subordinates = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poste_id", nullable = false)
    private Position position;

    @OneToOne(mappedBy = "employee")
    private BankAccount bankAccount;

    @OneToMany(mappedBy = "employee")
    private List<EmployeeDocument> documents = new ArrayList<>();

    @OneToMany(mappedBy = "employee")
    private List<Contract> contracts = new ArrayList<>();

}
