package com.yaswanth.claimflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.http.HttpHeaders;

import com.yaswanth.claimflow.service.JwtService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yaswanth.claimflow.repository.ClaimAuditLogRepository;
import com.yaswanth.claimflow.repository.ClaimRepository;
import com.yaswanth.claimflow.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessingApplicationTests {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ClaimRepository claimRepository;

	@Autowired
	private ClaimAuditLogRepository auditLogRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
		var policyholder = userRepository.findByUsername("policyholder1");
		var adjuster = userRepository.findByUsername("adjuster1");

		assertNotNull(policyholder);
		assertNotNull(adjuster);
		assertEquals("POLICYHOLDER", policyholder.getRole());
		assertEquals("ADJUSTER", adjuster.getRole());
		assertTrue(passwordEncoder.matches("ClaimFlowDemo!2026", policyholder.getPasswordHash()));
		assertEquals(5, claimRepository.count());
		assertTrue(auditLogRepository.count() >= 5);
	}

	@Test
	void missingClaimReturnsJsonNotFoundForAuthenticatedPolicyholder() throws Exception {
		String token = jwtService.issue("policyholder1", "POLICYHOLDER");

		mockMvc.perform(MockMvcRequestBuilders.get("/claims/999999")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(MockMvcResultMatchers.status().isNotFound())
				.andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith("application/json"))
				.andExpect(MockMvcResultMatchers.jsonPath("$.status").value(404));
	}
}
