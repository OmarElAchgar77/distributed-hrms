package com.hrms.payroll.service;

import com.hrms.payroll.entity.PayrollAbsence;
import com.hrms.payroll.exception.BusinessException;
import com.hrms.payroll.repository.PayrollAbsenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class PayrollAbsenceService {
    private final PayrollAbsenceRepository repository;

    public PayrollAbsenceService(PayrollAbsenceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void recordLeaveOrAbsence(String sourceType, String sourceRecordId, UUID sourceEventId,
                                     Instant sourceOccurredAt, Long employeeId,
                                     LocalDate startDate, LocalDate endDate,
                                     boolean paid, boolean deductionEligible) {
        validateSource(sourceType, sourceRecordId, sourceEventId, sourceOccurredAt);
        if (employeeId == null || employeeId <= 0) {
            throw new BusinessException("Leave/absence event must include a valid employeeId");
        }
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BusinessException("Leave/absence event must include a valid startDate/endDate range");
        }

        Optional<PayrollAbsence> existing = repository.findBySourceTypeAndSourceRecordId(sourceType, sourceRecordId);
        if (existing.isEmpty()) {
            repository.save(new PayrollAbsence(sourceType, sourceRecordId, sourceEventId, sourceOccurredAt,
                    employeeId, startDate, endDate, paid, deductionEligible, true));
            return;
        }
        PayrollAbsence record = existing.get();
        if (record.updateFromEvent(sourceEventId, sourceOccurredAt, employeeId, startDate, endDate,
                paid, deductionEligible, true)) {
            repository.save(record);
        }
        // Replayed or stale events are deliberately ignored using sourceOccurredAt.
    }

    @Transactional
    public void cancelLeaveOrAbsence(String sourceType, String sourceRecordId,
                                     UUID sourceEventId, Instant sourceOccurredAt) {
        validateSource(sourceType, sourceRecordId, sourceEventId, sourceOccurredAt);
        Optional<PayrollAbsence> existing = repository.findBySourceTypeAndSourceRecordId(sourceType, sourceRecordId);
        if (existing.isEmpty()) {
            // Tombstone ensures a delayed older approval cannot reactivate this record.
            repository.save(new PayrollAbsence(sourceType, sourceRecordId, sourceEventId, sourceOccurredAt,
                    null, null, null, true, false, false));
            return;
        }
        PayrollAbsence record = existing.get();
        if (record.deactivate(sourceEventId, sourceOccurredAt)) repository.save(record);
    }

    private void validateSource(String sourceType, String sourceRecordId, UUID eventId, Instant occurredAt) {
        if (!"LEAVE".equals(sourceType) && !"ABSENCE".equals(sourceType)) {
            throw new BusinessException("Unsupported leave/absence source type");
        }
        if (sourceRecordId == null || sourceRecordId.isBlank()) {
            throw new BusinessException("Leave/absence event must include its source record ID");
        }
        if (eventId == null || occurredAt == null) {
            throw new BusinessException("Leave/absence event must include eventId and occurredAt");
        }
    }

    @Transactional(readOnly = true)
    public int getUnpaidCalendarDays(Long employeeId, LocalDate periodStart, LocalDate periodEnd) {
        Set<LocalDate> unpaidDays = new HashSet<>();
        for (PayrollAbsence absence : repository
                .findByEmployeeIdAndActiveTrueAndPaidFalseAndDeductionEligibleTrue(employeeId)) {
            if (absence.getStartDate() == null || absence.getEndDate() == null) continue;
            LocalDate from = absence.getStartDate().isAfter(periodStart) ? absence.getStartDate() : periodStart;
            LocalDate to = absence.getEndDate().isBefore(periodEnd) ? absence.getEndDate() : periodEnd;
            if (to.isBefore(from)) continue;
            for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) unpaidDays.add(day);
        }
        return unpaidDays.size();
    }
}
