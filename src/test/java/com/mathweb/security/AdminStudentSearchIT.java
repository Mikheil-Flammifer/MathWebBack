package com.mathweb.security;

import com.mathweb.entity.User;
import com.mathweb.enums.Role;
import com.mathweb.repository.UserRepository;
import com.mathweb.service.impl.AdminUserService;
import com.mathweb.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AdminStudentSearchIT extends AbstractIntegrationTest {
    @Autowired UserRepository users;
    @Autowired AdminUserService adminUsers;

    @Test
    void findsStudentsByFullNameAndEmailWithRoleAndActiveFilters() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        User student = users.save(User.builder().firstName("Ada" + unique).lastName("Lovelace")
                .email(unique + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(true).emailVerified(true).build());
        users.save(User.builder().firstName("Ada" + unique).lastName("Lovelace")
                .email("inactive-" + unique + "@example.test").passwordHash("x").role(Role.STUDENT)
                .active(false).emailVerified(true).build());
        users.save(User.builder().firstName("Ada" + unique).lastName("Lovelace")
                .email("teacher-" + unique + "@example.test").passwordHash("x").role(Role.TEACHER)
                .active(true).emailVerified(true).build());

        var byName = adminUsers.listUsers(0, 10, "ada" + unique + " lovelace", Role.STUDENT, true, null);
        assertThat(byName.getContent()).extracting(u -> u.getId()).containsExactly(student.getId());
        var byEmail = adminUsers.listUsers(0, 10, unique + "@example.test", Role.STUDENT, true, null);
        assertThat(byEmail.getContent()).extracting(u -> u.getId()).containsExactly(student.getId());
    }
}
