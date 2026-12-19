package com.peoplesphere.spms.repository;

import com.peoplesphere.spms.entity.User;
import com.peoplesphere.spms.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmployeeId(Long employeeId);
    List<User> findByRoleAndEnabledTrue(Role role);
    long countByRoleAndEnabledTrue(Role role);

    /** Login by Employee ID (username) or registered e-mail. */
    @Query("select u from User u join u.employee e where lower(u.username) = lower(:login) or lower(e.email) = lower(:login)")
    Optional<User> findByLogin(@Param("login") String login);
}
