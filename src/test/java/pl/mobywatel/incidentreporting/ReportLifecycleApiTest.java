package pl.mobywatel.incidentreporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import pl.mobywatel.incidentreporting.classification.domain.CategorySuggestion;
import pl.mobywatel.incidentreporting.delegation.domain.DelegationNotice;
import pl.mobywatel.incidentreporting.institution.domain.EmailStatus;
import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionDraft;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKey;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionSource;
import pl.mobywatel.incidentreporting.institution.infrastructure.InstitutionRepositoryPort;
import pl.mobywatel.incidentreporting.photo.infrastructure.image.ExifJpegFixture;
import pl.mobywatel.incidentreporting.registry.domain.ForestInfo;
import pl.mobywatel.incidentreporting.registry.domain.ForestOwnership;
import pl.mobywatel.incidentreporting.registry.domain.ParcelInfo;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedArea;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreaType;
import pl.mobywatel.incidentreporting.registry.domain.ProtectedAreas;
import pl.mobywatel.incidentreporting.registry.domain.RoadInfo;
import pl.mobywatel.incidentreporting.shared.domain.Category;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ReportLifecycleApiTest extends AbstractOfflineIntegrationTest {

    private static final String LATITUDE = "51.08";
    private static final String LONGITUDE = "20.78";
    private static final String FOREST_DISTRICT_CODE = "16-15";
    private static final String FOREST_DISTRICT_NAME = "Nadleśnictwo Suchedniów";
    private static final String FALLBACK_NAME = "Odbiorca zapasowy";
    private static final String MUNICIPALITY_CODE = "261005";
    private static final String MUNICIPALITY_NAME = "Urząd Miasta i Gminy w Suchedniowie";
    private static final String WATER_AUTHORITY_NAME = "Wody Polskie, Zarząd Zlewni w Kielcach";
    private static final String NO_EMAIL = null;
    private static final String NO_ELECTRONIC_ADDRESS = null;
    private static final Duration ROUTING_TIMEOUT = Duration.ofSeconds(15);
    private static final String TOKEN_PARAMETER = "token=";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private InstitutionRepositoryPort institutions;

    @BeforeEach
    void registerInstitutions() {
        when(emailDomainCheck.check(any())).thenReturn(EmailStatus.DOMAIN_OK);
        register(InstitutionKey.of(InstitutionKind.FOREST_DISTRICT, FOREST_DISTRICT_CODE), FOREST_DISTRICT_NAME,
                "suchedniow@radom.lasy.gov.pl", NO_ELECTRONIC_ADDRESS);
        register(InstitutionKey.of(InstitutionKind.FALLBACK, "26"), FALLBACK_NAME, "zapasowy@example.gov.pl",
                NO_ELECTRONIC_ADDRESS);
        register(InstitutionKey.of(InstitutionKind.MUNICIPALITY, MUNICIPALITY_CODE), MUNICIPALITY_NAME,
                "sekretariat@suchedniow.pl", "AE:PL-22750-91261-BRSFS-20");
        register(InstitutionKey.of(InstitutionKind.WATER_AUTHORITY, "26"), WATER_AUTHORITY_NAME, NO_EMAIL,
                "AE:PL-72620-19078-HHSWH-16");
    }

    @Test
    void institutionWithAnElectronicDeliveryAddressGetsTheCaseByEDelivery() throws Exception {
        // given
        givenAiSees(Category.AIR);
        givenStateForestInSuchedniow();
        var user = pseudonym();

        // when
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.delegations.length()").value(1))
                .andExpect(jsonPath("$.delegations[0].institutionName").value(MUNICIPALITY_NAME))
                .andExpect(jsonPath("$.delegations[0].channel").value("E_DELIVERY"));
    }

    @Test
    void failedEDeliveryIsSentByEmailToTheSameInstitution() throws Exception {
        // given
        givenAiSees(Category.AIR);
        givenStateForestInSuchedniow();
        givenEDeliveryIsDown();
        var user = pseudonym();

        // when
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.delegations.length()").value(1))
                .andExpect(jsonPath("$.delegations[0].institutionName").value(MUNICIPALITY_NAME))
                .andExpect(jsonPath("$.delegations[0].channel").value("EMAIL"));
    }

    @Test
    void institutionReachableOnlyByEDeliveryHandsTheCaseToTheFallbackRecipientWhenSendingFails() throws Exception {
        // given
        givenAiSees(Category.WATER);
        givenStateForestInSuchedniow();
        givenEDeliveryIsDown();
        var user = pseudonym();

        // when
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.delegations[0].institutionName").value(WATER_AUTHORITY_NAME))
                .andExpect(jsonPath("$.delegations[0].status").value("SEND_FAILED"))
                .andExpect(jsonPath("$.delegations[1].institutionName").value(FALLBACK_NAME))
                .andExpect(jsonPath("$.delegations[1].reason").value("FALLBACK_NO_ADDRESS"));
    }

    @Test
    void directClosureAcceptsAndResolvesTheReportWithAnAfterPhoto() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");
        var token = lastTokenSentToInstitution();

        // when
        mvc.perform(multipart("/api/delegations/{token}/close", token)
                        .file(new MockMultipartFile("file", "po.jpg", MediaType.IMAGE_JPEG_VALUE,
                                ExifJpegFixture.plainJpeg(64, 48))))
                .andExpect(status().isOk());

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusHistory[3].status").value("ACCEPTED"))
                .andExpect(jsonPath("$.statusHistory[3].at").isNotEmpty())
                .andExpect(jsonPath("$.statusHistory[4].status").value("RESOLVED"))
                .andExpect(jsonPath("$.statusHistory[4].at").isNotEmpty());

        mvc.perform(get("/api/v1/reports").header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].category").value("WASTE"))
                .andExpect(jsonPath("$.items[0].status").value("RESOLVED"))
                .andExpect(jsonPath("$.items[0].hasAfterPhoto").value(true))
                .andExpect(jsonPath("$.items[0].mainDelegation.institutionName").value(FOREST_DISTRICT_NAME));
    }

    @Test
    void notOursSendsTheCaseToTheFallbackRecipient() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");
        var token = lastTokenSentToInstitution();

        // when
        mvc.perform(post("/api/delegations/{token}/reject", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"Grunt prywatny, właściwa jest gmina.\"}"))
                .andExpect(status().isOk());

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELEGATED"))
                .andExpect(jsonPath("$.delegations[1].institutionName").value(FALLBACK_NAME))
                .andExpect(jsonPath("$.delegations[1].reason").value("FALLBACK_REJECTED"));
    }

    @Test
    void wasteInALandscapeParkGoesToExactlyOneInstitution() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        givenLandscapePark();
        var user = pseudonym();

        // when
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.delegations.length()").value(1))
                .andExpect(jsonPath("$.delegations[0].institutionName").value(FOREST_DISTRICT_NAME));
    }

    @Test
    void photoTheAiCannotRecogniseNeedsReviewWithoutDelegation() throws Exception {
        // given
        when(classifier.classify(any())).thenReturn(Optional.empty());
        var user = pseudonym();
        when(parcels.parcelAt(any())).thenThrow(new IllegalStateException("Registry unavailable"));
        var reportId = submit(report(user, UUID.randomUUID().toString(), "49.70", "21.51"));

        // when
        awaitStatus(reportId, user, "NEEDS_REVIEW");

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.delegations.length()").value(0));
    }

    @Test
    void photoWithoutAnyProblemIsRejectedWithoutDelegation() throws Exception {
        // given
        when(classifier.classify(any())).thenReturn(Optional.of(
                CategorySuggestion.noProblem(0.95, "Portret osoby w neutralnym wnętrzu.")));
        var user = pseudonym();
        var reportId = submit(user);

        // when
        awaitStatus(reportId, user, "REJECTED");
        awaitDecision(reportId, user);

        // then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", user).with(asMobywatel(READ)))
                .andExpect(jsonPath("$.decision.outcome").value("REJECTED"))
                .andExpect(jsonPath("$.decision.reason").value("NO_PROBLEM_VISIBLE"))
                .andExpect(jsonPath("$.delegations").isEmpty())
                .andExpect(jsonPath("$.findings.aiSummary").value("Portret osoby w neutralnym wnętrzu."));
    }

    @Test
    void repeatedIdempotencyKeyReturnsTheSameReport() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var user = pseudonym();
        var key = UUID.randomUUID().toString();
        var first = json(mvc.perform(report(user, key)).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());

        // when / then
        mvc.perform(report(user, key))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(first.path("id").asString()));
    }

    @Test
    void anotherUserCannotSeeTheReport() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var reportId = submit(pseudonym());

        // when / then
        mvc.perform(get("/api/v1/reports/{id}", reportId).header("X-User-Id", pseudonym()).with(asMobywatel(READ)))
                .andExpect(status().isNotFound());
    }

    @Test
    void submittingRequiresTheWriteScope() throws Exception {
        // when / then
        mvc.perform(report(pseudonym(), UUID.randomUUID().toString()).with(asMobywatel(READ)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        // when / then
        mvc.perform(get("/api/v1/reports").header("X-User-Id", pseudonym()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void plainBearerTokenIsIgnored() throws Exception {
        // when / then
        mvc.perform(get("/api/v1/reports").header("X-User-Id", pseudonym())
                        .header("Authorization", "Bearer eyJhbGciOiJub25lIn0.eyJzdWIiOiJ4In0."))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fakePhotoIsRejected() throws Exception {
        // given
        var fake = new MockMultipartFile("photo", "photo.jpg", MediaType.IMAGE_JPEG_VALUE, "not an image".getBytes());

        // when / then
        mvc.perform(multipart("/api/v1/reports").file(fake)
                        .param("latitude", LATITUDE).param("longitude", LONGITUDE)
                        .header("X-User-Id", pseudonym()).header("Idempotency-Key", UUID.randomUUID().toString())
                        .with(asMobywatel(WRITE)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changedInstitutionLinkIsRefused() throws Exception {
        // given
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var user = pseudonym();
        awaitStatus(submit(user), user, "DELEGATED");
        var token = lastTokenSentToInstitution();
        var tampered = (token.startsWith("A") ? "B" : "A") + token.substring(1);

        // when / then
        mvc.perform(get("/api/delegations/{token}", tampered)).andExpect(status().isForbidden());
    }

    @Test
    void categoryCorrectionKeepsTheSameRecipientAndRecordsHistory() throws Exception {
        givenAiSees(Category.AIR);
        givenStateForestInSuchedniow();
        givenEDeliveryIsDown();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");
        awaitDecision(reportId, user);
        var token = lastTokenSentToInstitution();

        var preview = categoryPreview(token, Category.ENERGY, false);
        assertThat(details(reportId, user).path("category").asString()).isEqualTo("AIR");

        mvc.perform(post("/api/delegations/{token}/category", token).contentType(MediaType.APPLICATION_JSON)
                        .content(correctionBody(preview, "Widoczne uszkodzenie przewodu.")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));

        var details = details(reportId, user);
        assertThat(details.path("category").asString()).isEqualTo("ENERGY");
        assertThat(details.path("delegations").size()).isEqualTo(1);
        assertThat(details.path("categoryHistory").get(0).path("previousCategory").asString()).isEqualTo("AIR");
        assertThat(details.path("categoryHistory").get(0).path("reason").asString())
                .isEqualTo("Widoczne uszkodzenie przewodu.");
    }

    @Test
    void categoryCorrectionRequiresConfirmedRecipientAndRetiresTheOldDelegation() throws Exception {
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");
        awaitDecision(reportId, user);
        var token = lastTokenSentToInstitution();

        var preview = categoryPreview(token, Category.WATER, true);
        assertThat(preview.path("institutionName").asString()).isEqualTo(WATER_AUTHORITY_NAME);
        var request = correctionBody(preview, "Zanieczyszczenie wody.");
        mvc.perform(post("/api/delegations/{token}/category", token).contentType(MediaType.APPLICATION_JSON)
                        .content(request.replace(preview.path("institutionId").asString(), "other")))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/delegations/{token}/category", token).contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TRANSFERRED"));

        var details = details(reportId, user);
        assertThat(details.path("category").asString()).isEqualTo("WATER");
        assertThat(details.path("delegations").size()).isEqualTo(2);
        assertThat(details.path("delegations").get(1).path("institutionName").asString())
                .isEqualTo(WATER_AUTHORITY_NAME);
        mvc.perform(post("/api/delegations/{token}/accept", token)).andExpect(status().isConflict());
    }

    @Test
    void failedTransferKeepsTheOriginalCategoryAndDelegation() throws Exception {
        givenAiSees(Category.WASTE);
        givenStateForestInSuchedniow();
        givenEDeliveryIsDown();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "DELEGATED");
        awaitDecision(reportId, user);
        var token = lastTokenSentToInstitution();
        var preview = categoryPreview(token, Category.WATER, true);

        mvc.perform(post("/api/delegations/{token}/category", token).contentType(MediaType.APPLICATION_JSON)
                        .content(correctionBody(preview, "Zanieczyszczenie wody.")))
                .andExpect(status().isServiceUnavailable());

        var details = details(reportId, user);
        assertThat(details.path("category").asString()).isEqualTo("WASTE");
        assertThat(details.path("delegations").size()).isEqualTo(1);
        assertThat(details.path("delegations").get(0).path("status").asString()).isEqualTo("SENT");
        assertThat(details.path("categoryHistory").size()).isZero();
    }

    @Test
    void uncertainClassificationReachesRegionalReviewerWithoutAutomaticRejection() throws Exception {
        when(classifier.classify(any())).thenReturn(Optional.empty());
        givenStateForestInSuchedniow();
        var user = pseudonym();
        var reportId = submit(user);
        awaitStatus(reportId, user, "NEEDS_REVIEW");
        awaitDecision(reportId, user);

        var details = details(reportId, user);
        assertThat(details.path("delegations").size()).isEqualTo(1);
        assertThat(details.path("delegations").get(0).path("institutionName").asString()).isEqualTo(FALLBACK_NAME);
        assertThat(details.path("delegations").get(0).path("reason").asString()).isEqualTo("CLASSIFICATION_UNCERTAIN");
    }

    private JsonNode categoryPreview(String token, Category category, boolean transfer) throws Exception {
        return json(mvc.perform(get("/api/delegations/{token}/category", token).param("category", category.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transfer").value(transfer))
                .andReturn().getResponse().getContentAsString());
    }

    private static String correctionBody(JsonNode preview, String reason) {
        return JSON.writeValueAsString(java.util.Map.of(
                "previousCategory", preview.path("previousCategory").asString(),
                "category", preview.path("category").asString(),
                "institutionId", preview.path("institutionId").asString(), "reason", reason));
    }

    @Test
    void unknownRoadUsesTheFallbackForTheIncidentVoivodeship() throws Exception {
        givenAiSees(Category.ROAD_DAMAGE);
        givenStateForestInSuchedniow();
        when(parcels.parcelAt(any())).thenReturn(new ParcelInfo("220407_2.0001.1", "1",
                "pomorskie", "gdański", "Suchy Dąb"));
        when(roads.nearestRoad(any())).thenReturn(RoadInfo.none());
        register(InstitutionKey.of(InstitutionKind.FALLBACK, "22"), "Odbiorca pomorski",
                "pomorskie@example.gov.pl", NO_ELECTRONIC_ADDRESS);
        var user = pseudonym();
        var reportId = submit(report(user, UUID.randomUUID().toString(), "54.20", "18.70"));
        awaitStatus(reportId, user, "DELEGATED");

        var delegated = details(reportId, user).path("delegations");
        assertThat(delegated.size()).isEqualTo(1);
        assertThat(delegated.get(0).path("institutionName").asString()).isEqualTo("Odbiorca pomorski");
    }

    @Test
    void unknownVoivodeshipRequiresReviewWithoutSendingToAnotherRegion() throws Exception {
        givenAiSees(Category.AIR);
        givenStateForestInSuchedniow();
        when(parcels.parcelAt(any())).thenThrow(new IllegalStateException("Registry unavailable"));
        var user = pseudonym();
        var reportId = submit(report(user, UUID.randomUUID().toString(), "50.89", "20.62"));
        awaitStatus(reportId, user, "NEEDS_REVIEW");

        assertThat(details(reportId, user).path("delegations").size()).isZero();
    }

    private void givenAiSees(Category category) {
        when(classifier.classify(any())).thenReturn(Optional.of(
                new CategorySuggestion(category, 0.9, "Porzucone części samochodowe w lesie.")));
    }

    private void givenStateForestInSuchedniow() {
        when(parcels.parcelAt(any())).thenReturn(new ParcelInfo("261005_4.0001.34/2", "34/2", "świętokrzyskie",
                "skarżyski", "Suchedniów"));
        when(forests.forestAt(any())).thenReturn(new ForestInfo(ForestOwnership.STATE_FOREST, FOREST_DISTRICT_CODE,
                "Suchedniów", "Radom", "Kruk", "16-15-1-13-198-j-00"));
        when(protectedAreas.protectedAreasAt(any())).thenReturn(new ProtectedAreas(List.of()));
    }

    private void givenLandscapePark() {
        when(protectedAreas.protectedAreasAt(any())).thenReturn(new ProtectedAreas(List.of(
                new ProtectedArea(ProtectedAreaType.LANDSCAPE_PARK, "Suchedniowsko-Oblęgorski Park Krajobrazowy",
                        "PL.ZIPOP.1393.PK.1"))));
    }

    private void givenEDeliveryIsDown() {
        when(electronicDelivery.send(any())).thenThrow(new IllegalStateException("e-Doręczenia niedostępne"));
    }

    private void register(InstitutionKey key, String name, String email, String electronicAddress) {
        if (institutions.findByKeys(List.of(key)).isEmpty()) {
            institutions.insertAll(List.of(Institution.create(UUID.randomUUID().toString(),
                    new InstitutionDraft(key, name, email, electronicAddress, InstitutionSource.FILE),
                    Instant.now())));
        }
    }

    private MockMultipartHttpServletRequestBuilder report(String user, String idempotencyKey) {
        return report(user, idempotencyKey, LATITUDE, LONGITUDE);
    }

    private MockMultipartHttpServletRequestBuilder report(String user, String idempotencyKey, String lat, String lon) {
        var builder = multipart("/api/v1/reports");
        builder.file(new MockMultipartFile("photo", "zgloszenie.jpg", MediaType.IMAGE_JPEG_VALUE,
                        ExifJpegFixture.jpegWithGps(Double.parseDouble(lat), Double.parseDouble(lon), 64, 48)))
                .param("latitude", lat)
                .param("longitude", lon)
                .header("X-User-Id", user)
                .header("Idempotency-Key", idempotencyKey)
                .with(asMobywatel(WRITE));
        return builder;
    }

    private String submit(String user) throws Exception {
        return submit(report(user, UUID.randomUUID().toString()));
    }

    private String submit(MockMultipartHttpServletRequestBuilder request) throws Exception {
        var response = mvc.perform(request)
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return json(response).path("id").asString();
    }

    private void awaitStatus(String reportId, String user, String expected) throws Exception {
        var deadline = Instant.now().plus(ROUTING_TIMEOUT);
        var current = "";
        while (Instant.now().isBefore(deadline) && !expected.equals(current)) {
            Thread.sleep(100);
            current = details(reportId, user).path("status").asString();
        }
        assertThat(current).as("report status").isEqualTo(expected);
    }

    private void awaitDecision(String reportId, String user) throws Exception {
        var deadline = Instant.now().plus(ROUTING_TIMEOUT);
        while (Instant.now().isBefore(deadline) && !details(reportId, user).path("decision").isObject()) {
            Thread.sleep(100);
        }
    }

    private JsonNode details(String reportId, String user) throws Exception {
        return json(mvc.perform(get("/api/v1/reports/{id}", reportId)
                        .header("X-User-Id", user).with(asMobywatel(READ)))
                .andReturn().getResponse().getContentAsString());
    }

    private String lastTokenSentToInstitution() {
        var notice = ArgumentCaptor.forClass(DelegationNotice.class);
        verify(notifier, timeout(ROUTING_TIMEOUT.toMillis()).atLeastOnce()).notify(notice.capture());
        var link = notice.getValue().link();
        return link.substring(link.indexOf(TOKEN_PARAMETER) + TOKEN_PARAMETER.length());
    }

    private static JsonNode json(String content) {
        return JSON.readTree(content);
    }
}