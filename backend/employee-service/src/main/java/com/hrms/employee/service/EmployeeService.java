package com.hrms.employee.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.hrms.employee.dto.AssignDepartmentManagerRequest;
import com.hrms.employee.dto.BankAccountResponse;
import com.hrms.employee.dto.ContractResponse;
import com.hrms.employee.dto.CreateBankAccountRequest;
import com.hrms.employee.dto.CreateContractRequest;
import com.hrms.employee.dto.CreateDepartmentRequest;
import com.hrms.employee.dto.CreateEmployeeRequest;
import com.hrms.employee.dto.CreatePositionRequest;
import com.hrms.employee.dto.DepartmentEmployeeResponse;
import com.hrms.employee.dto.DepartmentResponse;
import com.hrms.employee.dto.EmployeeDocumentResponse;
import com.hrms.employee.dto.EmployeeResponse;
import com.hrms.employee.dto.PositionResponse;
import com.hrms.employee.dto.UpdateBankAccountRequest;
import com.hrms.employee.dto.UpdateContractRequest;
import com.hrms.employee.dto.UpdateContractStatusRequest;
import com.hrms.employee.dto.UpdateDepartmentRequest;
import com.hrms.employee.dto.UpdateEmployeeRequest;
import com.hrms.employee.dto.UpdateEmployeeStatusRequest;
import com.hrms.employee.dto.UpdatePositionRequest;
import com.hrms.employee.entity.BankAccount;
import com.hrms.employee.entity.Contract;
import com.hrms.employee.entity.ContractStatus;
import com.hrms.employee.entity.Department;
import com.hrms.employee.entity.Employee;
import com.hrms.employee.entity.EmployeeDocument;
import com.hrms.employee.entity.Position;
import com.hrms.employee.event.dto.EmployeeContractCreatedEvent;
import com.hrms.employee.event.dto.EmployeeContractStatusChangedEvent;
import com.hrms.employee.event.dto.EmployeeCreatedEvent;
import com.hrms.employee.event.dto.EmployeeDepartmentChangedEvent;
import com.hrms.employee.event.dto.EmployeeManagerChangedEvent;
import com.hrms.employee.event.dto.EmployeePositionChangedEvent;
import com.hrms.employee.event.dto.EmployeeStatusChangedEvent;
import com.hrms.employee.event.dto.EmployeeUpdatedEvent;
import com.hrms.employee.event.dto.EventEnvelope;
import com.hrms.employee.event.publisher.KafkaEventPublisher;
import com.hrms.employee.exception.DuplicateResourceException;
import com.hrms.employee.exception.ResourceNotFoundException;
import com.hrms.employee.repository.BankAccountRepository;
import com.hrms.employee.repository.ContractRepository;
import com.hrms.employee.repository.DepartmentRepository;
import com.hrms.employee.repository.EmployeeDocumentRepository;
import com.hrms.employee.repository.EmployeeRepository;
import com.hrms.employee.repository.EmployeeSpecification;
import com.hrms.employee.repository.PositionRepository;
import com.hrms.employee.dto.AssignEmployeeDepartmentRequest;

@Service
@Transactional
public class EmployeeService {

    private static final Logger log = LoggerFactory.getLogger(EmployeeService.class);

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final ContractRepository contractRepository;
    private final KafkaEventPublisher kafkaEventPublisher;

    private final EmployeeDocumentRepository employeeDocumentRepository;
    private final Path documentStoragePath;

    private final BankAccountRepository bankAccountRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            PositionRepository positionRepository,
            ContractRepository contractRepository,
            KafkaEventPublisher kafkaEventPublisher,
            EmployeeDocumentRepository employeeDocumentRepository,
            BankAccountRepository bankAccountRepository,
            @Value("${employee.documents.storage-dir}") String documentStorageDir) {

        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.contractRepository = contractRepository;
        this.kafkaEventPublisher = kafkaEventPublisher;
        this.employeeDocumentRepository = employeeDocumentRepository;
        this.documentStoragePath = Paths.get(documentStorageDir)
                                                                .toAbsolutePath()
                                                                .normalize();
        this.bankAccountRepository = bankAccountRepository;
    }   

    protected  void verifyEmployeeOwnership(
            Long employeeId,
            String keycloakId,
            boolean hrAdmin) {

        if (hrAdmin) {
            return;
        }

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (!employee.getKeycloakId().equals(keycloakId)) {
            throw new AccessDeniedException(
                    "You can only access your own employee resources");
        }
    }

    private EmployeeResponse mapToResponse(Employee employee) {

        return new EmployeeResponse(

            employee.getId(),
            employee.getKeycloakId(),

            employee.getFirstName(),
            employee.getLastName(),
            employee.getEmail(),
            employee.getPhoneNumber(),

            employee.getEmployeeNumber(),
            employee.getBirthDate(),
            employee.getAddress(),
            employee.getHireDate(),

            employee.getDepartment().getId(),
            employee.getDepartment().getName(),

            employee.getPosition().getId(),
            employee.getPosition().getTitle(),

            employee.getManager() != null
                    ? employee.getManager().getId()
                    : null,

            employee.getActive()
        );
    }

    private void validateUniqueFields(CreateEmployeeRequest request) {

        if (employeeRepository.existsByEmployeeNumber(request.employeeNumber())) {
            throw new DuplicateResourceException(
                    "Employee number already exists"
            );
        }

        if (employeeRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

    }

    private Department getDepartment(Long departmentId) {

        return departmentRepository.findById(departmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Department not found"));
    }

    private Position getPosition(Long positionId) {

        return positionRepository.findById(positionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Position not found"));
    }

    private Employee getManager(Long managerId) {

        if (managerId == null) {
            return null;
        }

        return employeeRepository.findById(managerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Manager not found"));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getEmployeesByKeycloakIds(
            java.util.Collection<String> keycloakIds) {
        if (keycloakIds == null || keycloakIds.isEmpty()) {
            return List.of();
        }

        return employeeRepository
                .findAllByKeycloakIdInOrderByIdAsc(keycloakIds)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public Page<EmployeeResponse> getAllEmployees(
            String search,
            Long departmentId,
            Long positionId,
            Boolean active,
            Pageable pageable,
            Long managerId) {

        return employeeRepository.findAll(
                EmployeeSpecification.withFilters(
                        search,
                        departmentId,
                        positionId,
                        active,
                        managerId
                ),
                pageable
        ).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public void validateEmployeeCreation(CreateEmployeeRequest request) {
        validateUniqueFields(request);
        getDepartment(request.departmentId());
        getPosition(request.positionId());
        getManager(request.managerId());
    }

    public EmployeeResponse createEmployee(
            CreateEmployeeRequest request,
            String keycloakId) {

        // 1. Validate unique fields
        validateUniqueFields(request);

        // 2. Retrieve related entities
        Department department = getDepartment(request.departmentId());
        Position position = getPosition(request.positionId());
        Employee manager = getManager(request.managerId());

        // 3. Create Employee entity
        Employee employee = new Employee();

        employee.setKeycloakId(keycloakId);
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setPhoneNumber(request.phoneNumber());

        employee.setEmployeeNumber(request.employeeNumber());
        employee.setBirthDate(request.birthDate());
        employee.setAddress(request.address());
        employee.setHireDate(request.hireDate());

        employee.setDepartment(department);
        employee.setPosition(position);
        employee.setManager(manager);

        // 4. Save employee
        Employee savedEmployee = employeeRepository.save(employee);

        // 5. Build EmployeeCreated event payload
        EmployeeCreatedEvent eventData = new EmployeeCreatedEvent(
                savedEmployee.getId(),
                savedEmployee.getEmployeeNumber(),
                savedEmployee.getFirstName(),
                savedEmployee.getLastName(),
                savedEmployee.getEmail(),
                savedEmployee.getDepartment().getId(),
                savedEmployee.getPosition().getId(),
                savedEmployee.getManager() != null
                        ? savedEmployee.getManager().getId()
                        : null,
                savedEmployee.getHireDate(),
                savedEmployee.getActive()
        );

        // 6. Build common event envelope
        EventEnvelope<EmployeeCreatedEvent> event = new EventEnvelope<>(
                UUID.randomUUID(),
                "EmployeeCreated",
                1,
                Instant.now(),
                "employee-service",
                UUID.randomUUID(),
                eventData
        );

        // 7. Publish only after the database transaction commits
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            kafkaEventPublisher.publish(
                                    "hrms.employee.events",
                                    savedEmployee.getId().toString(),
                                    event
                            ).whenComplete((result, exception) -> {
                                if (exception != null) {
                                    log.error(
                                            "Failed to publish EmployeeCreated event for employee {}",
                                            savedEmployee.getId(),
                                            exception
                                    );
                                }
                            });
                        } catch (RuntimeException exception) {
                            log.error(
                                    "Could not initiate EmployeeCreated event publishing for employee {}",
                                    savedEmployee.getId(),
                                    exception
                            );
                        }
                    }
                }
        );

        return mapToResponse(savedEmployee);
    }

    public EmployeeResponse getEmployeeById(
            Long employeeId,
            String keycloakId,
            boolean hrAdmin,
            boolean manager) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (!hrAdmin) {

            Employee currentEmployee = employeeRepository
                    .findByKeycloakId(keycloakId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            if (!employee.getId().equals(currentEmployee.getId())) {

                if (manager) {
                    if (employee.getManager() == null
                            || !employee.getManager().getId()
                                    .equals(currentEmployee.getId())) {
                        throw new AccessDeniedException(
                                "You can only access your own profile or employees in your team");
                    }
                } else {
                    throw new AccessDeniedException(
                            "You can only access your own profile");
                }
            }
        }

        return mapToResponse(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeByKeycloakId(
            String requestedKeycloakId,
            String callerKeycloakId,
            boolean hrAdmin,
            boolean manager) {

        Employee employee = employeeRepository
                .findByKeycloakId(requestedKeycloakId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (!hrAdmin) {
            Employee currentEmployee = employeeRepository
                    .findByKeycloakId(callerKeycloakId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            boolean ownProfile = employee.getId().equals(currentEmployee.getId());
            boolean directSubordinate = manager
                    && employee.getManager() != null
                    && employee.getManager().getId().equals(currentEmployee.getId());

            if (!ownProfile && !directSubordinate) {
                throw new AccessDeniedException(
                        "You can only access your own profile or employees in your team");
            }
        }

        return mapToResponse(employee);
    }

    public EmployeeResponse getMyProfile(String keycloakId) {

        Employee employee = employeeRepository
                .findByKeycloakId(keycloakId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        return mapToResponse(employee);
    }

    public EmployeeResponse getEmployeeManager(
            Long employeeId,
            String keycloakId,
            boolean hrAdmin,
            boolean manager) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (!hrAdmin) {
            Employee currentEmployee = employeeRepository
                    .findByKeycloakId(keycloakId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            boolean isOwnProfile =
                    employee.getId().equals(currentEmployee.getId());

            boolean isDirectSubordinate =
                    manager
                    && employee.getManager() != null
                    && employee.getManager().getId().equals(currentEmployee.getId());

            if (!isOwnProfile && !isDirectSubordinate) {
                throw new AccessDeniedException(
                        "You can only view your own manager or your team's manager");
            }
        }

        if (employee.getManager() == null) {
            throw new ResourceNotFoundException(
                    "This employee has no assigned manager");
        }

        return mapToResponse(employee.getManager());
    }


    public EmployeeResponse updateEmployee(
            Long employeeId,
            UpdateEmployeeRequest request) {

        // 1. Find the employee
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        // 2. Check email uniqueness, excluding this employee
        if (employeeRepository.existsByEmailAndIdNot(
                request.email(), employeeId)) {

            throw new DuplicateResourceException(
                    "Email already exists"
            );
        }

        // 3. Check employee number uniqueness, excluding this employee
        if (employeeRepository.existsByEmployeeNumberAndIdNot(
                request.employeeNumber(), employeeId)) {

            throw new DuplicateResourceException(
                    "Employee number already exists"
            );
        }

        // 4. Retrieve related entities
        Department department = getDepartment(request.departmentId());
        Position position = getPosition(request.positionId());
        Employee manager = getManager(request.managerId());

        Long previousDepartmentId = employee.getDepartment().getId();
        Long newDepartmentId = department.getId();
        boolean departmentChanged = !previousDepartmentId.equals(newDepartmentId);

        Long previousPositionId = employee.getPosition().getId();
        Long newPositionId = position.getId();
        boolean positionChanged = !previousPositionId.equals(newPositionId);

        Long previousManagerId = employee.getManager() != null
                ? employee.getManager().getId()
                : null;
        Long newManagerId = manager != null
                ? manager.getId()
                : null;
        boolean managerChanged =
                !java.util.Objects.equals(previousManagerId, newManagerId);

        // 5. Prevent an employee from managing themselves
        if (manager != null && manager.getId().equals(employeeId)) {
            throw new IllegalArgumentException(
                    "An employee cannot be their own manager"
            );
        }

        // 6. Update personal information
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setPhoneNumber(request.phoneNumber());

        // 7. Update employment information
        employee.setEmployeeNumber(request.employeeNumber());
        employee.setBirthDate(request.birthDate());
        employee.setAddress(request.address());
        employee.setHireDate(request.hireDate());

        // 8. Update relationships
        employee.setDepartment(department);
        employee.setPosition(position);
        employee.setManager(manager);

        // 9. Save updated employee
        Employee updatedEmployee = employeeRepository.save(employee);

        // 10. Build EmployeeUpdated event payload
        EmployeeUpdatedEvent eventData = new EmployeeUpdatedEvent(
                updatedEmployee.getId(),
                updatedEmployee.getFirstName(),
                updatedEmployee.getLastName(),
                updatedEmployee.getEmail(),
                updatedEmployee.getPhoneNumber(),
                updatedEmployee.getAddress()
        );

        // 11. Build common event envelope
        EventEnvelope<EmployeeUpdatedEvent> event = new EventEnvelope<>(
                UUID.randomUUID(),
                "EmployeeUpdated",
                1,
                Instant.now(),
                "employee-service",
                UUID.randomUUID(),
                eventData
        );

        // 12. Publish after database transaction commits
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        kafkaEventPublisher.publish(
                                "hrms.employee.events",
                                updatedEmployee.getId().toString(),
                                event
                        );
                    }
                }
        );


        // 13. Publish department-change event only when department changes
        if (departmentChanged) {

            EmployeeDepartmentChangedEvent departmentEventData =
                    new EmployeeDepartmentChangedEvent(
                            updatedEmployee.getId(),
                            previousDepartmentId,
                            newDepartmentId,
                            LocalDate.now()
                    );

            EventEnvelope<EmployeeDepartmentChangedEvent> departmentEvent =
                    new EventEnvelope<>(
                            UUID.randomUUID(),
                            "EmployeeDepartmentChanged",
                            1,
                            Instant.now(),
                            "employee-service",
                            UUID.randomUUID(),
                            departmentEventData
                    );

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            kafkaEventPublisher.publish(
                                    "hrms.employee.events",
                                    updatedEmployee.getId().toString(),
                                    departmentEvent
                            );
                        }
                    }
            );
        }

        // Publish position-change event only when position changes
        if (positionChanged) {

                EmployeePositionChangedEvent positionEventData =
                        new EmployeePositionChangedEvent(
                                updatedEmployee.getId(),
                                previousPositionId,
                                newPositionId,
                                LocalDate.now()
                        );

                EventEnvelope<EmployeePositionChangedEvent> positionEvent =
                        new EventEnvelope<>(
                                UUID.randomUUID(),
                                "EmployeePositionChanged",
                                1,
                                Instant.now(),
                                "employee-service",
                                UUID.randomUUID(),
                                positionEventData
                        );

                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                                @Override
                                public void afterCommit() {
                                kafkaEventPublisher.publish(
                                        "hrms.employee.events",
                                        updatedEmployee.getId().toString(),
                                        positionEvent
                                );
                                }
                        }
                );
        }

        // Publish manager-change event only when manager changes
        if (managerChanged) {

                EmployeeManagerChangedEvent managerEventData =
                        new EmployeeManagerChangedEvent(
                                updatedEmployee.getId(),
                                previousManagerId,
                                newManagerId
                        );

                EventEnvelope<EmployeeManagerChangedEvent> managerEvent =
                        new EventEnvelope<>(
                                UUID.randomUUID(),
                                "EmployeeManagerChanged",
                                1,
                                Instant.now(),
                                "employee-service",
                                UUID.randomUUID(),
                                managerEventData
                        );

                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                                @Override
                                public void afterCommit() {
                                kafkaEventPublisher.publish(
                                        "hrms.employee.events",
                                        updatedEmployee.getId().toString(),
                                        managerEvent
                                );
                                }
                        }
                );
        }

        return mapToResponse(updatedEmployee);
    }
    
    public EmployeeResponse updateEmployeeStatus(
            Long employeeId,
            UpdateEmployeeStatusRequest request) {

        // 1. Find employee
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        // 2. Update employee status
        employee.setActive(request.active());

        // 3. Save updated employee
        Employee updatedEmployee = employeeRepository.save(employee);

        // 4. Resolve optional event fields
        String changeReason = request.changeReason() != null
                && !request.changeReason().isBlank()
                ? request.changeReason()
                : "Status changed";

        LocalDate effectiveDate = request.effectiveDate() != null
                ? request.effectiveDate()
                : LocalDate.now();

        // 5. Build event payload
        EmployeeStatusChangedEvent eventData =
                new EmployeeStatusChangedEvent(
                        updatedEmployee.getId(),
                        updatedEmployee.getActive(),
                        changeReason,
                        effectiveDate
                );

        // 6. Build common event envelope
        EventEnvelope<EmployeeStatusChangedEvent> event =
                new EventEnvelope<>(
                        UUID.randomUUID(),
                        "EmployeeStatusChanged",
                        1,
                        Instant.now(),
                        "employee-service",
                        UUID.randomUUID(),
                        eventData
                );

        // 7. Publish after database transaction commits
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        kafkaEventPublisher.publish(
                                "hrms.employee.events",
                                updatedEmployee.getId().toString(),
                                event
                        );
                    }
                }
        );

        return mapToResponse(updatedEmployee);
    }


        public ContractResponse createContract(
                Long employeeId,
                CreateContractRequest request) {

                // 1. Find the employee
                Employee employee = employeeRepository.findById(employeeId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Employee not found"));

                // 2. Validate contract dates
                if (request.endDate() != null
                        && request.endDate().isBefore(request.startDate())) {
                        throw new IllegalArgumentException(
                                "Contract end date cannot be before start date");
                }

                // 3. Create contract
                Contract contract = new Contract();
                contract.setContractType(request.contractType());
                contract.setStartDate(request.startDate());
                contract.setEndDate(request.endDate());
                contract.setStatus(ContractStatus.ACTIVE);
                contract.setEmployee(employee);

                // 4. Save contract
                Contract savedContract = contractRepository.save(contract);

                // 5. Build Kafka event payload
                EmployeeContractCreatedEvent eventData =
                        new EmployeeContractCreatedEvent(
                                savedContract.getId(),
                                employee.getId(),
                                savedContract.getContractType(),
                                savedContract.getStartDate(),
                                savedContract.getEndDate()
                        );

                // 6. Build common event envelope
                EventEnvelope<EmployeeContractCreatedEvent> event =
                        new EventEnvelope<>(
                                UUID.randomUUID(),
                                "EmployeeContractCreated",
                                1,
                                Instant.now(),
                                "employee-service",
                                UUID.randomUUID(),
                                eventData
                        );

                // 7. Publish after database transaction commits
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                                @Override
                                public void afterCommit() {
                                kafkaEventPublisher.publish(
                                        "hrms.employee.events",
                                        employee.getId().toString(),
                                        event
                                );
                                }
                        }
                );

                // 8. Return response
                return new ContractResponse(
                        savedContract.getId(),
                        employee.getId(),
                        savedContract.getContractType(),
                        savedContract.getStartDate(),
                        savedContract.getEndDate(),
                        savedContract.getStatus()
                );
        }

    public List<ContractResponse> getEmployeeContracts(
            Long employeeId, String keycloakId, boolean hrAdmin) {

        if (!hrAdmin) {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            if (!employee.getKeycloakId().equals(keycloakId)) {
                throw new org.springframework.security.access.AccessDeniedException(
                        "You can only access your own contracts");
            }
        }

        return getEmployeeContracts(employeeId);
    }

    public List<ContractResponse> getEmployeeContracts(Long employeeId) {

        // Verify that the employee exists
        employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        // Retrieve and map contracts
        return contractRepository.findByEmployeeId(employeeId)
                .stream()
                .map(contract -> new ContractResponse(
                        contract.getId(),
                        contract.getEmployee().getId(),
                        contract.getContractType(),
                        contract.getStartDate(),
                        contract.getEndDate(),
                        contract.getStatus()
                ))
                .toList();
    }

    public ContractResponse getContractById(Long contractId) {

        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Contract not found"));

        return new ContractResponse(
                contract.getId(),
                contract.getEmployee().getId(),
                contract.getContractType(),
                contract.getStartDate(),
                contract.getEndDate(),
                contract.getStatus()
        );
    }

    public ContractResponse updateContract(
            Long contractId,
            UpdateContractRequest request) {

        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Contract not found"));

        if (request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException(
                    "Contract end date cannot be before start date");
        }

        contract.setContractType(request.contractType());
        contract.setStartDate(request.startDate());
        contract.setEndDate(request.endDate());

        Contract updatedContract = contractRepository.save(contract);

        return new ContractResponse(
                updatedContract.getId(),
                updatedContract.getEmployee().getId(),
                updatedContract.getContractType(),
                updatedContract.getStartDate(),
                updatedContract.getEndDate(),
                updatedContract.getStatus()
        );
    }

    public ContractResponse updateContractStatus(
            Long contractId,
            UpdateContractStatusRequest request) {

        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Contract not found"));

        ContractStatus previousStatus = contract.getStatus();
        ContractStatus newStatus = request.status();

        if (previousStatus != newStatus) {
            contract.setStatus(newStatus);

            Contract updatedContract = contractRepository.save(contract);

            EmployeeContractStatusChangedEvent eventData =
                    new EmployeeContractStatusChangedEvent(
                            updatedContract.getId(),
                            updatedContract.getEmployee().getId(),
                            previousStatus,
                            newStatus
                    );

            EventEnvelope<EmployeeContractStatusChangedEvent> event =
                    new EventEnvelope<>(
                            UUID.randomUUID(),
                            "EmployeeContractStatusChanged",
                            1,
                            Instant.now(),
                            "employee-service",
                            UUID.randomUUID(),
                            eventData
                    );

            Long employeeId = updatedContract.getEmployee().getId();

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            kafkaEventPublisher.publish(
                                    "hrms.employee.events",
                                    employeeId.toString(),
                                    event
                            );
                        }
                    }
            );
        }

        return new ContractResponse(
                contract.getId(),
                contract.getEmployee().getId(),
                contract.getContractType(),
                contract.getStartDate(),
                contract.getEndDate(),
                contract.getStatus()
        );
    }

    // Create a department
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {

        if (departmentRepository.existsByName(request.name())) {
            throw new DuplicateResourceException(
                    "Department name already exists"
            );
        }

        Department department = new Department();
        department.setName(request.name());
        department.setDescription(request.description());

        return mapToDepartmentResponse(
                departmentRepository.save(department)
        );
    }

    // Get all departments
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getDepartments() {

        return departmentRepository.findAll()
                .stream()
                .map(this::mapToDepartmentResponse)
                .toList();
    }

    // Get department by ID
    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(Long departmentId) {

        Department department = getDepartment(departmentId);

        return mapToDepartmentResponse(department);
    }

    // Get employees belonging to a department
    public List<DepartmentEmployeeResponse> getDepartmentEmployees(
            Long departmentId,
            String keycloakId,
            boolean hrAdmin) {

        Department department = getDepartment(departmentId);

        if (!hrAdmin) {
            Employee currentEmployee = employeeRepository
                    .findByKeycloakId(keycloakId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            if (currentEmployee.getDepartment() == null
                    || !currentEmployee.getDepartment().getId().equals(departmentId)) {
                throw new AccessDeniedException(
                        "You can only view employees in your own department"
                );
            }
        }

        return employeeRepository.findByDepartmentId(department.getId())
                .stream()
                .map(employee -> new DepartmentEmployeeResponse(
                        employee.getId(),
                        employee.getFirstName(),
                        employee.getLastName(),
                        employee.getEmail(),
                        employee.getEmployeeNumber(),
                        employee.getPosition() != null
                                ? employee.getPosition().getTitle()
                                : null,
                        employee.getManager() != null
                                ? employee.getManager().getId()
                                : null,
                        employee.getActive()
                ))
                .collect(Collectors.toList());
    }

    // Assign a department manager
    public DepartmentResponse assignDepartmentManager(
            Long departmentId,
            AssignDepartmentManagerRequest request) {

        Department department = getDepartment(departmentId);

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (!employee.getDepartment().getId().equals(departmentId)) {
            throw new IllegalArgumentException(
                    "The employee must belong to this department"
            );
        }

        if (employee.getDepartmentLed() != null
                && !employee.getDepartmentLed().getId().equals(departmentId)) {
            throw new IllegalArgumentException(
                    "This employee is already the head of another department"
            );
        }

        department.setHead(employee);

        return mapToDepartmentResponse(
                departmentRepository.save(department)
        );
    }

    // Update department
    public DepartmentResponse updateDepartment(
            Long departmentId,
            UpdateDepartmentRequest request) {

        Department department = getDepartment(departmentId);

        departmentRepository.findByName(request.name())
                .filter(existing -> !existing.getId().equals(departmentId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Department name already exists"
                    );
                });

        department.setName(request.name());
        department.setDescription(request.description());

        return mapToDepartmentResponse(
                departmentRepository.save(department)
        );
    }

    // Delete department
    public void deleteDepartment(Long departmentId) {

        Department department = getDepartment(departmentId);

        if (!department.getEmployees().isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot delete a department that has employees"
            );
        }

        if (department.getHead() != null) {
            throw new IllegalArgumentException(
                    "Cannot delete a department that has a head"
            );
        }

        departmentRepository.delete(department);
    }

    private DepartmentResponse mapToDepartmentResponse(
            Department department) {

        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getDescription(),
                department.getHead() != null
                        ? department.getHead().getId()
                        : null,
                department.getEmployees().size()
        );
    }

    // Create a position
    public PositionResponse createPosition(CreatePositionRequest request) {

        positionRepository.findByTitle(request.title())
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Position title already exists"
                    );
                });

        Position position = new Position();
        position.setTitle(request.title());
        position.setDescription(request.description());

        return mapToPositionResponse(
                positionRepository.save(position)
        );
    }

    // Get all positions
    @Transactional(readOnly = true)
    public List<PositionResponse> getPositions() {

        return positionRepository.findAll()
                .stream()
                .map(this::mapToPositionResponse)
                .toList();
    }

    // Get position by ID
    @Transactional(readOnly = true)
    public PositionResponse getPositionById(Long positionId) {

        Position position = getPosition(positionId);

        return mapToPositionResponse(position);
    }

    // Update position
    public PositionResponse updatePosition(
            Long positionId,
            UpdatePositionRequest request) {

        Position position = getPosition(positionId);

        positionRepository.findByTitle(request.title())
                .filter(existing -> !existing.getId().equals(positionId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Position title already exists"
                    );
                });

        position.setTitle(request.title());
        position.setDescription(request.description());

        return mapToPositionResponse(
                positionRepository.save(position)
        );
    }

    // Delete position
    public void deletePosition(Long positionId) {

        Position position = getPosition(positionId);

        if (!position.getEmployees().isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot delete a position assigned to employees"
            );
        }

        positionRepository.delete(position);
    }

    private PositionResponse mapToPositionResponse(Position position) {

        return new PositionResponse(
                position.getId(),
                position.getTitle(),
                position.getDescription(),
                position.getEmployees().size()
        );
    }

    public EmployeeDocumentResponse uploadEmployeeDocument(
            Long employeeId,
            String documentType,
            MultipartFile file,
            String keycloakId,
            boolean hrAdmin) {

        verifyEmployeeOwnership(employeeId, keycloakId, hrAdmin);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }

        if (documentType == null || documentType.isBlank()) {
            throw new IllegalArgumentException("Document type is required");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = "";

        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(
                    originalFilename.lastIndexOf("."));
        }

        String storedFilename = UUID.randomUUID() + extension;
        Path destination = documentStoragePath.resolve(storedFilename).normalize();

        if (!destination.startsWith(documentStoragePath)) {
            throw new IllegalArgumentException("Invalid file path");
        }

        try {
            Files.createDirectories(documentStoragePath);
            Files.copy(file.getInputStream(), destination,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not store uploaded document", exception);
        }

        EmployeeDocument document = new EmployeeDocument();
        document.setDocumentType(documentType);
        document.setFilePath(storedFilename);
        document.setUploadedDate(LocalDate.now());
        document.setEmployee(employee);

        EmployeeDocument savedDocument =
                employeeDocumentRepository.save(document);

        return new EmployeeDocumentResponse(
                savedDocument.getId(),
                employeeId,
                savedDocument.getDocumentType(),
                storedFilename,
                savedDocument.getUploadedDate()
        );
    }

    public List<EmployeeDocumentResponse> getEmployeeDocuments(
            Long employeeId,
            String keycloakId,
            boolean hrAdmin) {

        employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        verifyEmployeeOwnership(employeeId, keycloakId, hrAdmin);

        return employeeDocumentRepository.findByEmployee_Id(employeeId)
                .stream()
                .map(document -> new EmployeeDocumentResponse(
                        document.getId(),
                        employeeId,
                        document.getDocumentType(),
                        document.getFilePath(),
                        document.getUploadedDate()
                ))
                .toList();
    }
    
    public Resource downloadEmployeeDocument(
            Long documentId,
            String keycloakId,
            boolean hrAdmin) {

        EmployeeDocument document = employeeDocumentRepository.findById(documentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Document not found"));

        verifyEmployeeOwnership(
                document.getEmployee().getId(),
                keycloakId,
                hrAdmin
        );

        Path filePath = documentStoragePath
                .resolve(document.getFilePath())
                .normalize();

        if (!filePath.startsWith(documentStoragePath)) {
            throw new IllegalArgumentException("Invalid document path");
        }

        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("Document file not found");
        }

        return new FileSystemResource(filePath);
    }

    public void deleteEmployeeDocument(Long documentId) {

        EmployeeDocument document = employeeDocumentRepository.findById(documentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Document not found"));

        Path filePath = documentStoragePath
                .resolve(document.getFilePath())
                .normalize();

        if (!filePath.startsWith(documentStoragePath)) {
            throw new IllegalArgumentException("Invalid document path");
        }

        try {
            Files.deleteIfExists(filePath);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not delete document file", exception);
        }

        employeeDocumentRepository.delete(document);
    }

    public BankAccountResponse createBankAccount(
            Long employeeId,
            CreateBankAccountRequest request) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        if (bankAccountRepository.findByEmployee_Id(employeeId).isPresent()) {
            throw new DuplicateResourceException(
                    "Employee already has a bank account");
        }

        BankAccount bankAccount = new BankAccount();
        bankAccount.setBankName(request.bankName());
        bankAccount.setBankAccountNumber(request.bankAccountNumber());
        bankAccount.setEmployee(employee);

        BankAccount savedAccount = bankAccountRepository.save(bankAccount);

        return new BankAccountResponse(
                savedAccount.getId(),
                employeeId,
                savedAccount.getBankName(),
                savedAccount.getBankAccountNumber()
        );
    }

    public BankAccountResponse getBankAccount(Long employeeId) {

        BankAccount bankAccount = bankAccountRepository
                .findByEmployee_Id(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Bank account not found"));

        return new BankAccountResponse(
                bankAccount.getId(),
                employeeId,
                bankAccount.getBankName(),
                bankAccount.getBankAccountNumber()
        );
    }

    public BankAccountResponse updateBankAccount(
            Long employeeId,
            UpdateBankAccountRequest request) {

        BankAccount bankAccount = bankAccountRepository
                .findByEmployee_Id(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Bank account not found"));

        bankAccount.setBankName(request.bankName());
        bankAccount.setBankAccountNumber(request.bankAccountNumber());

        BankAccount updatedAccount = bankAccountRepository.save(bankAccount);

        return new BankAccountResponse(
                updatedAccount.getId(),
                employeeId,
                updatedAccount.getBankName(),
                updatedAccount.getBankAccountNumber()
        );
    }

    public List<EmployeeResponse> getEmployeeTeam(
            Long managerId,
            String keycloakId,
            boolean hrAdmin) {

        Employee manager = employeeRepository.findById(managerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Manager not found"));

        if (!hrAdmin) {
            Employee currentEmployee = employeeRepository
                    .findByKeycloakId(keycloakId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Employee not found"));

            if (!manager.getId().equals(currentEmployee.getId())) {
                throw new AccessDeniedException(
                        "You can only access your own team");
            }
        }

        return manager.getSubordinates()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }
    
    public Long getMyEmployeeId(String keycloakId) {

        Employee employee = employeeRepository
                .findByKeycloakId(keycloakId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        return employee.getId();
    }

    // Assign an employee to a department
    public EmployeeResponse assignEmployeeDepartment(
            Long employeeId,
            AssignEmployeeDepartmentRequest request) {

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found"));

        Department newDepartment = getDepartment(request.departmentId());

        Long previousDepartmentId = employee.getDepartment().getId();
        Long newDepartmentId = newDepartment.getId();

        if (previousDepartmentId.equals(newDepartmentId)) {
            throw new IllegalArgumentException(
                    "Employee already belongs to this department"
            );
        }

        employee.setDepartment(newDepartment);

        Employee updatedEmployee = employeeRepository.save(employee);

        EmployeeDepartmentChangedEvent eventData =
                new EmployeeDepartmentChangedEvent(
                        updatedEmployee.getId(),
                        previousDepartmentId,
                        newDepartmentId,
                        LocalDate.now()
                );

        EventEnvelope<EmployeeDepartmentChangedEvent> event =
                new EventEnvelope<>(
                        UUID.randomUUID(),
                        "EmployeeDepartmentChanged",
                        1,
                        Instant.now(),
                        "employee-service",
                        UUID.randomUUID(),
                        eventData
                );

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        kafkaEventPublisher.publish(
                                "hrms.employee.events",
                                updatedEmployee.getId().toString(),
                                event
                        );
                    }
                }
        );

        return mapToResponse(updatedEmployee);
    }
            

}