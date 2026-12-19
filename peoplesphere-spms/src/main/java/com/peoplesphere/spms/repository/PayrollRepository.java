package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.Payroll;
import com.peoplesphere.spms.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    boolean existsByEmployeeIdAndPayYearAndPayMonth(Long employeeId, int year, int month);
    long countByEmployeeIdAndPayYearAndPayMonth(Long employeeId, int year, int month);
    Page<Payroll> findByEmployeeIdOrderByPayYearDescPayMonthDesc(Long employeeId, Pageable pageable);
    Optional<Payroll> findFirstByEmployeeIdOrderByPayYearDescPayMonthDesc(Long employeeId);
    List<Payroll> findByPayYearAndPayMonthOrderByEmployeeFullNameAsc(int year, int month);

    @Query("select coalesce(sum(p.netSalary), 0) from Payroll p where p.payYear = :y and p.payMonth = :m")
    BigDecimal sumNetForPeriod(@Param("y") int year, @Param("m") int month);

    @Query("""
           select p from Payroll p
           where (:year is null or p.payYear = :year)
             and (:month is null or p.payMonth = :month)
             and (:status is null or p.paymentStatus = :status)
             and (:deptId is null or p.employee.department.id = :deptId)
             and (:q = '' or lower(p.employee.fullName) like lower(concat('%', :q, '%'))
                  or lower(p.employee.employeeCode) like lower(concat('%', :q, '%')))
           order by p.payYear desc, p.payMonth desc, p.employee.fullName asc
           """)
    Page<Payroll> search(@Param("year") Integer year, @Param("month") Integer month, @Param("status") PaymentStatus status,
                         @Param("deptId") Long deptId, @Param("q") String q, Pageable pageable);
}
