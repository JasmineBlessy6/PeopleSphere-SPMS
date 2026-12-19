package com.peoplesphere.spms.dto;

import com.peoplesphere.spms.entity.Department;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DepartmentForm {
    @NotBlank(message = "Department name is required") @Size(max = 100)
    private String name;
    @Size(max = 255)
    private String description;
    private Long headId;

    public static DepartmentForm from(Department d) {
        DepartmentForm f = new DepartmentForm();
        f.name = d.getName(); f.description = d.getDescription(); f.headId = d.getHead() == null ? null : d.getHead().getId();
        return f;
    }
    public String getName() { return name; } public void setName(String v) { this.name = v; }
    public String getDescription() { return description; } public void setDescription(String v) { this.description = v; }
    public Long getHeadId() { return headId; } public void setHeadId(Long v) { this.headId = v; }
}
