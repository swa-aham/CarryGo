package com.carrygo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.time.LocalDate;
import java.util.Map;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CarrygoMarketplaceIntegrationTests {
    private static final String TEST_FRONTEND_ORIGIN = "https://frontend.example.test";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void allowsConfiguredFrontendCorsPreflights() throws Exception {
        mvc.perform(options("/api/trips")
                        .header("Origin", TEST_FRONTEND_ORIGIN)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Origin", TEST_FRONTEND_ORIGIN))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Methods", containsString("GET")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Headers", containsString("authorization")));
        mvc.perform(options("/api/packages")
                        .header("Origin", TEST_FRONTEND_ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Origin", TEST_FRONTEND_ORIGIN))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Methods", containsString("POST")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Headers", containsString("authorization")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Headers", containsString("content-type")));
    }

    @Test
    void completesMarketplaceLifecycle() throws Exception {
        String travelerToken = register("Traveler", "traveler@example.test", "TRAVELER");
        String senderToken = register("Sender", "sender@example.test", "SENDER");
        LocalDate departure = LocalDate.now().plusDays(2);
        LocalDate deadline = departure.plusDays(2);

        MvcResult tripResult = mvc.perform(post("/api/trips")
                .header("Authorization", "Bearer " + travelerToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("sourceCity", "Boston", "destinationCity", "New York",
                        "departureDate", departure.toString(), "availableWeightKg", 5.0, "description", "Train trip"))))
                .andExpect(status().isCreated()).andReturn();
        long tripId = objectMapper.readTree(tripResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult packageResult = mvc.perform(post("/api/packages")
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("sourceCity", "Boston", "destinationCity", "New York", "description", "Books",
                        "weightKg", 2.0, "budget", 25.0, "deliveryDeadline", deadline.toString()))))
                .andExpect(status().isCreated()).andReturn();
        long packageId = objectMapper.readTree(packageResult.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/trips"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id", is((int) tripId)));
        mvc.perform(get("/api/trips").param("source", "boston").param("destination", "NEW YORK"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id", is((int) tripId)));
        mvc.perform(get("/api/packages").param("source", "Boston").param("destination", "New York"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id", is((int) packageId)));
        mvc.perform(get("/api/packages").param("source", "Boston").param("destination", "New York")
                        .param("before", deadline.minusDays(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()", is(0)));
        mvc.perform(get("/api/packages").param("source", "Boston").param("destination", "New York")
                        .param("before", deadline.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id", is((int) packageId)));

        mvc.perform(get("/api/packages/{id}/matches", packageId).header("Authorization", "Bearer " + travelerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].trip.id", is((int) tripId)));

        MvcResult offerResult = mvc.perform(post("/api/packages/{id}/offers", packageId)
                .header("Authorization", "Bearer " + travelerToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("tripId", tripId, "proposedPrice", 20.0, "message", "I can deliver"))))
                .andExpect(status().isCreated()).andReturn();
        long offerId = objectMapper.readTree(offerResult.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/offers/{id}/accept", offerId).header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("ACCEPTED")));

        MvcResult deliveryResult = mvc.perform(get("/api/deliveries/mine").header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status", is("ACCEPTED"))).andReturn();
        long deliveryId = objectMapper.readTree(deliveryResult.getResponse().getContentAsString()).get(0).get("id").asLong();
        mvc.perform(patch("/api/deliveries/{id}/status", deliveryId)
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("status", "PICKED_UP", "notes", "Not allowed"))))
                .andExpect(status().isForbidden());
        for (String next : new String[]{"PICKED_UP", "IN_TRANSIT"}) {
            mvc.perform(patch("/api/deliveries/{id}/status", deliveryId)
                    .header("Authorization", "Bearer " + travelerToken).contentType(MediaType.APPLICATION_JSON)
                    .content(json(Map.of("status", next, "notes", "Status updated"))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status", is(next)));
        }
        mvc.perform(patch("/api/deliveries/{id}/status", deliveryId)
                .header("Authorization", "Bearer " + travelerToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("status", "DELIVERED", "notes", "Not allowed"))))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/deliveries/{id}/status", deliveryId)
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("status", "DELIVERED", "notes", "Received"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("DELIVERED")));

        mvc.perform(post("/api/deliveries/{id}/reviews", deliveryId)
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("rating", 5, "comment", "Excellent delivery"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rating", is(5)));
        mvc.perform(post("/api/deliveries/{id}/reviews", deliveryId)
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("rating", 4))))
                .andExpect(status().isConflict());

        long travelerId = objectMapper.readTree(tripResult.getResponse().getContentAsString()).get("traveler").get("id").asLong();
        mvc.perform(get("/api/profiles/{id}", travelerId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating", is(5.0))).andExpect(jsonPath("$.reviewCount", is(1)));
    }

    @Test
    void rejectsPublicAdminRegistration() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Admin", "email", "admin@example.test", "password", "strong-password", "role", "ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void startsWithoutCloudinaryAndReportsImageUploadsUnavailable() throws Exception {
        String senderToken = register("Image Sender", "image-sender@example.test", "SENDER");
        MvcResult packageResult = mvc.perform(post("/api/packages")
                .header("Authorization", "Bearer " + senderToken).contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("sourceCity", "Imageville", "destinationCity", "Uploadtown", "description", "Books",
                        "weightKg", 2.0, "budget", 25.0, "deliveryDeadline", LocalDate.now().plusDays(2).toString()))))
                .andExpect(status().isCreated()).andReturn();
        long packageId = objectMapper.readTree(packageResult.getResponse().getContentAsString()).get("id").asLong();
        MockMultipartFile image = new MockMultipartFile("file", "test.jpg", "image/jpeg",
                new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});

        mvc.perform(multipart("/api/packages/{id}/images", packageId).file(image)
                        .header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message", is("Image uploads are unavailable until Cloudinary is configured")));
    }

    @Test
    void authenticatesUsersRejectsDuplicatesAndEnforcesMarketplaceRoles() throws Exception {
        String senderToken = register("Role Test", "role-test@example.test", "SENDER");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email", is("role-test@example.test")));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Duplicate", "email", "role-test@example.test",
                        "password", "strong-password", "role", "SENDER"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("email", "role-test@example.test", "password", "wrong-password"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/trips").header("Authorization", "Bearer " + senderToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("sourceCity", "Boston", "destinationCity", "New York",
                        "departureDate", LocalDate.now().plusDays(1).toString(),
                        "availableWeightKg", 2.0, "description", "Not allowed"))))
                .andExpect(status().isForbidden());
    }

    private String register(String name, String email, String role) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", name, "email", email, "password", "strong-password", "role", role))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
}
