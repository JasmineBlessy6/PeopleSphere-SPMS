package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.EmploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeCode(String employeeCode);
    Optional<Employee> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByStatus(EmploymentStatus status);
    long countByDepartmentId(Long departmentId);
    long countByDepartmentIdAndStatus(Long departmentId, EmploymentStatus status);

    List<Employee> findByStatusOrderByFullNameAsc(EmploymentStatus status);
    List<Employee> findByDepartmentIdOrderByFullNameAsc(Long departmentId);
    List<Employee> findAllByOrderByFullNameAsc();

    @Query("select e.employeeCode from Employee e where e.employeeCode like concat(:prefix, '%')")
    List<String> findCodesByPrefix(@Param("prefix") String prefix);

    @Query("""
           select e from Employee e
           where (:q = '' or lower(e.fullName) like lower(concat('%', :q, '%'))
                  or lower(e.employeeCode) like lower(concat('%', :q, '%'))
                  or lower(e.email) like lower(concat('%', :q, '%')))
             and (:deptId is null or e.department.id = :deptId)
             and (:status is null or e.status = :status)
           """)
    Page<Employee> search(@Param("q") String q, @Param("deptId") Long deptId,
                          @Param("status") EmploymentStatus status, Pageable pageable);
}
