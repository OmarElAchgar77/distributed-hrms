package com.hrms.employee.entity;

import jakarta.persistence.*;
import com.hrms.employee.entity.converter.ContractTypeConverter;
import com.hrms.employee.entity.converter.ContractStatusConverter;
import java.time.LocalDate;

@Entity
@Table(name = "contrats")
public class Contract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = ContractTypeConverter.class)
    @Column(name = "type_contrat", nullable = false)
    private ContractType contractType;

    @Column(name = "date_debut")
    private LocalDate startDate;

    @Column(name = "date_fin")
    private LocalDate endDate;

    @Convert(converter = ContractStatusConverter.class)
    @Column(name = "statut", nullable = false)
    private ContractStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employe_id", nullable = false)
    private Employee employee;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public ContractType getContractType() {
		return contractType;
	}

	public void setContractType(ContractType contractType) {
		this.contractType = contractType;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}

	public ContractStatus getStatus() {
		return status;
	}

	public void setStatus(ContractStatus status) {
		this.status = status;
	}

	public Employee getEmployee() {
		return employee;
	}

	public void setEmployee(Employee employee) {
		this.employee = employee;
	}
}
