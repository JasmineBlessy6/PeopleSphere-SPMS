package com.peoplesphere.spms.service;

import com.peoplesphere.spms.dto.DepartmentForm;
import com.peoplesphere.spms.entity.Department;
import com.peoplesphere.spms.entity.Employee;
import com.peoplesphere.spms.enums.EmploymentStatus;
import com.peoplesphere.spms.exception.BusinessException;
import com.peoplesphere.spms.exception.ResourceNotFoundException;
import com.peoplesphere.spms.repository.DepartmentRepository;
import com.peoplesphere.spms.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {
    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final AuditService audit;

    public DepartmentService(DepartmentRepository departments, EmployeeRepository employees, AuditService audit) {
        this.departments = departments; this.employees = employees; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<Department> search(String q) { return departments.search(q == null ? "" : q.trim()); }

    @Transactional(readOnly = true)
    public List<Department> all() { return departments.findAllByOrderByNameAsc(); }

    @Transactional(readOnly = true)
    public Department get(Long id) {
        return departments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }

    @Transactional(readOnly = true)
    public long activeCount(Long departmentId) { return employees.countByDepartmentIdAndStatus(departmentId, EmploymentStatus.ACTIVE); }

    @Transactional(readOnly = true)
    public long totalCount(Long departmentId) { return employees.countByDepartmentId(departmentId); }

    @Transactional(readOnly = true)
    public List<Employee> members(Long departmentId) { return employees.findByDepartmentIdOrderByFullNameAsc(departmentId); }

    @Transactional
    public Department create(DepartmentForm f, Employee actor) {
        String name = f.getName().trim();
        if (departments.existsByNameIgnoreCase(name)) throw new BusinessException("A department named '" + name + "' already exists.");
        Department d = new Department(name, blankToNull(f.getDescription()));
        d.setHead(resolveHead(f.getHeadId()));
        departments.save(d);
        audit.log(actor, "DEPARTMENT_CREATED", "Department", d.getId(), "Created department " + name);
        return d;
    }

    @Transactional
    public Department update(Long id, DepartmentForm f, Employee actor) {
        Department d = get(id);
        String name = f.getName().trim();
        if (departments.existsByNameIgnoreCaseAndIdNot(name, id)) throw new BusinessException("A department named '" + name + "' already exists.");
        d.setName(name);
        d.setDescription(blankToNull(f.getDescription()));
        d.setHead(resolveHead(f.getHeadId()));
        audit.log(actor, "DEPARTMENT_UPDATED", "Department", d.getId(), "Updated department " + name);
        return d;
    }

    @Transactional
    public void delete(Long id, Employee actor) {
        Department d = get(id);
        long active = employees.countByDepartmentIdAndStatus(id, EmploymentStatus.ACTIVE);
        if (active > 0) throw new BusinessException("This department still has " + active + " active employee(s). Reassign them before deleting it.");
        if (employees.countByDepartmentId(id) > 0) {
            throw new BusinessException("This department is referenced by inactive employee records, which are preserved for history. It cannot be deleted.");
        }
        departments.delete(d);
        audit.log(actor, "DEPARTMENT_DELETED", "Department", id, "Deleted department " + d.getName());
    }

    private Employee resolveHead(Long headId) {
        if (headId == null) return null;
        Employee head = employees.findById(headId).orElseThrow(() -> new BusinessException("Selected department head does not exist."));
        if (head.getStatus() != EmploymentStatus.ACTIVE) throw new BusinessException("The department head must be an active employee.");
        return head;
    }

    private String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
