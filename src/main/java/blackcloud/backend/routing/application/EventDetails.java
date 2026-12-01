package blackcloud.backend.routing.application;

import static blackcloud.backend.routing.application.CategorySource.AI;
import static blackcloud.backend.shared.domain.RoutingReason.FALLBACK_ROUTING_FAILED;

import blackcloud.backend.classification.domain.CategorySuggestion;
import blackcloud.backend.delegation.domain.Delegation;
import blackcloud.backend.delegation.domain.DelegationTarget;
import blackcloud.backend.institution.domain.InstitutionKey;
import blackcloud.backend.registry.domain.ForestInfo;
import blackcloud.backend.registry.domain.LookupSource;
import blackcloud.backend.registry.domain.ParcelInfo;
import blackcloud.backend.registry.domain.ProtectedArea;
import blackcloud.backend.registry.domain.ProtectedAreas;
import blackcloud.backend.registry.domain.RoadInfo;
import blackcloud.backend.report.domain.Report;
import blackcloud.backend.routing.domain.Decision;
import blackcloud.backend.shared.domain.RoutingReason;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;

@UtilityClass
class EventDetails {

    private static final String NO_PROBLEM = "NONE";

    static Map<String, Object> receivedDetails(Report report) {
        return details("number", report.number(), "latitude", report.location().latitude(),
                "longitude", report.location().longitude());
    }

    static Map<String, Object> aiCategoryDetails(CategorySuggestion suggestion) {
        return details("category", suggestion.category(), "source", AI, "confidence", suggestion.confidence(),
                "summary", suggestion.summary());
    }

    static Map<String, Object> aiNoProblemDetails(CategorySuggestion suggestion) {
        return details("category", NO_PROBLEM, "source", AI, "confidence", suggestion.confidence(),
                "summary", suggestion.summary());
    }

    static Map<String, Object> aiFailureDetails() {
        return details("source", AI);
    }

    static Map<String, Object> routingFailureDetails() {
        return details("reason", FALLBACK_ROUTING_FAILED);
    }

    static Map<String, Object> parcelDetails(ParcelInfo parcel) {
        return details("municipality", parcel.municipality(), "county", parcel.county(),
                "voivodeship", parcel.voivodeship(), "parcel", parcel.parcelNumber(), "parcelId", parcel.parcelId());
    }

    static Map<String, Object> forestDetails(ForestInfo forest) {
        return details("ownership", forest.ownership(), "district", forest.districtName(),
                "districtCode", forest.districtCode(), "region", forest.regionName(), "range", forest.rangeName(),
                "forestAddress", forest.forestAddress());
    }

    static Map<String, Object> protectedAreaDetails(ProtectedAreas areas) {
        return details("protected", areas.isProtected(),
                "areas", areas.areas().stream().map(EventDetails::areaDetails).toList());
    }

    static Map<String, Object> roadDetails(RoadInfo road) {
        return details("category", road.category(), "reference", road.reference(), "name", road.name());
    }

    static Map<String, Object> decisionDetails(Decision decision) {
        return details("outcome", decision.outcome(), "reason", decision.reason(),
                "legalBasis", decision.legalBasis(),
                "target", targetDetails(decision.target()));
    }

    static Map<String, Object> delegationDetails(List<Delegation> delegations) {
        return details("delegations", delegations.stream().map(EventDetails::delegationDetails).toList());
    }

    static Map<String, Object> withSource(Map<String, Object> lookupDetails, LookupSource source) {
        var withSource = new LinkedHashMap<>(lookupDetails);
        withSource.put("source", source);
        return withSource;
    }

    private static Map<String, Object> areaDetails(ProtectedArea area) {
        return details("type", area.type(), "name", area.name(), "code", area.code());
    }

    private static Map<String, Object> targetDetails(DelegationTarget target) {
        return target == null ? null : keyDetails(target.lookup().primary(), target.reason());
    }

    private static Map<String, Object> keyDetails(InstitutionKey key, RoutingReason reason) {
        return details("kind", key.kind(), "areaKey", key.areaKey(), "reason", reason);
    }

    private static Map<String, Object> delegationDetails(Delegation delegation) {
        return details("institution", delegation.institutionName(), "kind", delegation.institutionKind(),
                "reason", delegation.reason(), "channel", delegation.channel(), "status", delegation.status());
    }

    private static Map<String, Object> details(Object... keyValues) {
        var details = new LinkedHashMap<String, Object>();
        for (var i = 0; i < keyValues.length; i += 2) {
            details.put((String) keyValues[i], keyValues[i + 1]);
        }
        return details;
    }
}