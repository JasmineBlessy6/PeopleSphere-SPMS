package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.LeaveBalance;
import com.peoplesphere.spms.enums.LeaveType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeAndBalanceYear(Long employeeId, LeaveType type, int year);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from LeaveBalance b where b.employee.id = :eid and b.leaveType = :type and b.balanceYear = :year")
    Optional<LeaveBalance> findForUpdate(@Param("eid") Long employeeId, @Param("type") LeaveType type, @Param("year") int year);
}
