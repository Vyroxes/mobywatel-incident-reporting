package pl.mobywatel.incidentreporting.delegation.domain;

import pl.mobywatel.incidentreporting.institution.domain.Institution;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionKind;
import pl.mobywatel.incidentreporting.institution.domain.InstitutionLookup;
import pl.mobywatel.incidentreporting.shared.domain.RoutingReason;

import java.time.Instant;
import java.util.Set;

import static pl.mobywatel.incidentreporting.delegation.domain.DelegationStatus.*;
import static pl.mobywatel.incidentreporting.institution.domain.InstitutionKind.FALLBACK;
import static pl.mobywatel.incidentreporting.shared.domain.DomainException.conflict;

public record Delegation(
        String id,
        String reportId,
        String institutionId,
        InstitutionKind institutionKind,
        String institutionName,
        RoutingReason reason,
        DeliveryChannel channel,
        String address,
        String deliveryReference,
        DelegationStatus status,
        Instant sentAt,
        Instant respondedAt,
        String rejectionReason,
        Instant expiresAt,
        Instant createdAt
) {

    private static final String TRANSITION_INVALID_KEY = "delegation.transition.invalid";
    private static final String UNRESOLVED_NAME = "%s %s";
    private static final int MAX_REASON_LENGTH = 500;
    private static final Set<DelegationStatus> OPEN = Set.of(SENT, ACCEPTED);

    public static Delegation create(
            String id,
            String reportId,
            DelegationTarget target,
            Institution institution,
            Instant expiresAt,
            Instant now
    ) {
        return institution == null ?
                unresolved(id, reportId, target, expiresAt, now) :
                resolved(id, reportId, target, institution, expiresAt, now);
    }

    public boolean isDelivered() {
        return status.isDelivered();
    }

    public boolean isFallback() {
        return institutionKind == FALLBACK;
    }

    public Delegation via(DeliveryRoute route) {
        return new Delegation(
                id,
                reportId,
                institutionId,
                institutionKind,
                institutionName,
                reason,
                route.channel(),
                route.address(),
                null,
                status,
                sentAt,
                respondedAt,
                rejectionReason,
                expiresAt,
                createdAt
        );
    }

    public Delegation sent(String reference, Instant now) {
        return new Delegation(
                id,
                reportId,
                institutionId,
                institutionKind,
                institutionName,
                reason,
                channel,
                address,
                reference,
                SENT,
                now,
                respondedAt,
                rejectionReason,
                expiresAt,
                createdAt
        );
    }

    public Delegation sendFailed() {
        return with(SEND_FAILED, null, respondedAt, rejectionReason);
    }

    public Delegation accept(Instant now) {
        requireStatusIn(Set.of(SENT));
        return with(ACCEPTED, sentAt, now, null);
    }

    public Delegation reject(String reason, Instant now) {
        requireStatusIn(OPEN);
        return with(REJECTED, sentAt, now, truncated(reason));
    }

    public boolean isOpen() {
        return OPEN.contains(status);
    }

    public Delegation transfer(String reason, Instant now) {
        requireStatusIn(OPEN);
        return with(TRANSFERRED, sentAt, now, truncated(reason));
    }

    public Delegation withRoutingReason(RoutingReason correctedReason) {
        return new Delegation(id, reportId, institutionId, institutionKind, institutionName, correctedReason,
                channel, address, deliveryReference, status, sentAt, respondedAt, rejectionReason, expiresAt, createdAt);
    }

    public Delegation cancel(String reason, Instant now) {
        requireStatusIn(OPEN);
        return with(CANCELLED, sentAt, now, truncated(reason));
    }

    public Delegation close(Instant now) {
        requireStatusIn(OPEN);
        return with(CLOSED, sentAt, now, null);
    }

    private static Delegation unresolved(
            String id,
            String reportId,
            DelegationTarget target,
            Instant expiresAt,
            Instant now
    ) {
        return new Delegation(
                id,
                reportId,
                null,
                target.lookup().primary().kind(),
                unresolvedName(target.lookup()),
                target.reason(),
                null,
                null,
                null,
                NO_ADDRESS,
                null,
                null,
                null,
                expiresAt,
                now
        );
    }

    private static Delegation resolved(
            String id,
            String reportId,
            DelegationTarget target,
            Institution institution,
            Instant expiresAt,
            Instant now
    ) {
        return new Delegation(
                id,
                reportId,
                institution.id(),
                institution.key().kind(),
                institution.name(),
                target.reason(),
                null,
                null,
                null,
                institution.isDeliverable() ? PENDING : NO_ADDRESS,
                null,
                null,
                null,
                expiresAt,
                now
        );
    }

    private void requireStatusIn(Set<DelegationStatus> allowed) {
        if (!allowed.contains(status)) {
            throw conflict(TRANSITION_INVALID_KEY);
        }
    }

    private Delegation with(DelegationStatus newStatus, Instant newSentAt, Instant newRespondedAt, String reason) {
        return new Delegation(
                id,
                reportId,
                institutionId,
                institutionKind,
                institutionName,
                this.reason,
                channel,
                address,
                deliveryReference,
                newStatus,
                newSentAt,
                newRespondedAt,
                reason,
                expiresAt,
                createdAt
        );
    }

    private static String unresolvedName(InstitutionLookup lookup) {
        var key = lookup.primary();
        return lookup.nameHint() != null ? lookup.nameHint() : UNRESOLVED_NAME.formatted(key.kind(), key.areaKey());
    }

    private static String truncated(String reason) {
        var value = reason == null ? "" : reason.strip();
        return value.length() > MAX_REASON_LENGTH ? value.substring(0, MAX_REASON_LENGTH) : value;
    }
}
