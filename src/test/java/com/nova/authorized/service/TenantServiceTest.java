package com.nova.authorized.service;

import com.nova.authorized.entity.po.Tenant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
public class TenantServiceTest {

    @Autowired
    private TenantService tenantService;

    @Test
    void context_loads() {
        assertNotNull(tenantService);
    }

    @Test
    void save() {
        Tenant tenant = new Tenant();
        tenant.setCode("test-code2");
        tenant.setName("test-name2");
    }

    @Test
    void update() {
        Tenant tenant = new Tenant();
        tenant.setId(1L);
        tenant.setCode("test-code");
        tenant.setName("test-name=");
        assertNull(tenant.getCreatedAt());
    }

    @Autowired
    private UserRoleService userRoleService;


    @Test
    void userRole() {
        assertNotNull(this.userRoleService);
    }

}
