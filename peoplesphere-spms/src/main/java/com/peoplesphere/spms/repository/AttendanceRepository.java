package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.Attendance;
import com.peoplesphere.spms.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);
    Page<Attendance> findByEmployeeIdOrderByAttendanceDateDesc(Long employeeId, Pageable pageable);
    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(Long employeeId, LocalDate from, LocalDate to);
    List<Attendance> findByAttendanceDate(LocalDate date);
    List<Attendance> findByAttendanceDateBetween(LocalDate from, LocalDate to);

    long countByAttendanceDateAndStatusIn(LocalDate date, Collection<AttendanceStatus> statuses);
    long countByAttendanceDateBetweenAndStatusIn(LocalDate from, LocalDate to, Collection<AttendanceStatus> statuses);

    @Query("""
           select a from Attendance a
           where (:date is null or a.attendanceDate = :date)
             and (:q = '' or lower(a.employee.fullName) like lower(concat('%', :q, '%'))
                  or lower(a.employee.employeeCode) like lower(concat('%', :q, '%')))
             and (:deptId is null or a.employee.department.id = :deptId)
             and (:status is null or a.status = :status)
           order by a.attendanceDate desc, a.employee.fullName asc
           """)
    Page<Attendance> search(@Param("date") LocalDate date, @Param("q") String q, @Param("deptId") Long deptId,
                            @Param("status") AttendanceStatus status, Pageable pageable);
}
