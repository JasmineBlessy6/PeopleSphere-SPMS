package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.LeaveRequest;
import com.peoplesphere.spms.enums.LeaveStatus;
import com.peoplesphere.spms.enums.LeaveType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    Page<LeaveRequest> findByEmployeeIdOrderByAppliedAtDesc(Long employeeId, Pageable pageable);
    List<LeaveRequest> findByEmployeeIdAndStatusOrderByStartDateAsc(Long employeeId, LeaveStatus status);
    List<LeaveRequest> findByStatusOrderByAppliedAtAsc(LeaveStatus status);
    long countByStatus(LeaveStatus status);
    long countByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);
    boolean existsByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, LeaveStatus status, LocalDate date1, LocalDate date2);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> findByIdForUpdate(@Param("id") Long id);

    @Query("""
           select count(l) from LeaveRequest l
           where l.employee.id = :employeeId and l.status in :statuses
             and l.startDate <= :end and l.endDate >= :start
           """)
    long countOverlapping(@Param("employeeId") Long employeeId, @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("select l from LeaveRequest l where l.startDate <= :to and l.endDate >= :from")
    List<LeaveRequest> findOverlappingRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select l.status, count(l) from LeaveRequest l group by l.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
           select l from LeaveRequest l
           where (:status is null or l.status = :status)
             and (:type is null or l.leaveType = :type)
             and (:q = '' or lower(l.employee.fullName) like lower(concat('%', :q, '%'))
                  or lower(l.employee.employeeCode) like lower(concat('%', :q, '%')))
             and (:deptId is null or l.employee.department.id = :deptId)
           order by case when l.status = com.peoplesphere.spms.enums.LeaveStatus.PENDING then 0 else 1 end, l.appliedAt desc
           """)
    Page<LeaveRequest> search(@Param("status") LeaveStatus status, @Param("type") LeaveType type, @Param("q") String q,
                              @Param("deptId") Long deptId, Pageable pageable);
}
