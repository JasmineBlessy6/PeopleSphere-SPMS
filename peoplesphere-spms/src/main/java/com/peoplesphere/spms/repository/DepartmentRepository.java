package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    List<Department> findAllByOrderByNameAsc();

    @Query("""
           select d from Department d
           where :q = '' or lower(d.name) like lower(concat('%', :q, '%'))
                         or lower(coalesce(d.description, '')) like lower(concat('%', :q, '%'))
           order by d.name
           """)
    List<Department> search(@Param("q") String q);
}
