package com.assinafy.sdk.resources;

import com.assinafy.sdk.Logger;
import com.assinafy.sdk.exceptions.ValidationException;
import com.assinafy.sdk.http.ApiHttpClient;
import com.assinafy.sdk.models.Document;
import com.assinafy.sdk.models.DocumentEnvelope;
import com.assinafy.sdk.models.Team;
import com.assinafy.sdk.models.TeamCredentialReach;
import com.assinafy.sdk.models.TeamMembersResult;
import com.assinafy.sdk.models.TeamMoveResult;
import com.assinafy.sdk.models.Template;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Team membership and document visibility. Owners see all teams. OAuth applications need
 * {@code teams:read} to list and {@code teams:write} to manage teams. Member credential
 * settings are owner-only and unavailable to OAuth applications.
 *
 * <p>All methods unwrap HTTP 200 {@code {"status":200,"message":"","data":...}}.
 * Invalid input raises {@link ValidationException} before sending. HTTP 400 indicates an
 * invalid field or destination, 401 invalid credentials, 403 insufficient permissions or
 * plan, 404 a missing resource and 500 a server failure. A nonempty team can also return
 * 409 on deletion. Creating or editing teams, adding members and filing into a team need
 * the Teams feature. Removing restrictions can expose items to the entire workspace.</p>
 */
public final class TeamResource extends BaseResource {
    /**
     * Creates team operations.
     * @param http API transport
     * @param defaultAccountId default workspace
     * @param logger diagnostic logger
     */
    public TeamResource(ApiHttpClient http, String defaultAccountId, Logger logger) {
        super(http, defaultAccountId, logger);
    }

    /**
     * Uses the configured workspace. See {@link #list(String)} for the wire contract.
     * @return workspace teams
     */
    public List<Team> list() {
        return list(null);
    }

    /**
     * GET /v1/accounts/{accountId}/teams without a body, sorted by name.
     * @param accountId workspace ID or null for the default
     * @return teams, for example {@code [{"id":"t","name":"Legal","visibility":"team","member_ids":[]}]}
     */
    public List<Team> list(String accountId) {
        return callList("Failed to list teams", () -> http.get(teamsPath(accountId)), Team.class).getData();
    }

    /**
     * Uses the configured workspace. See {@link #create(String, String, String)} for the wire contract.
     * @param name nonblank team name of up to 64 characters
     * @param visibility team (all members), sender (sender only), or null for team
     * @return created team
     */
    public Team create(String name, String visibility) {
        return create(name, visibility, null);
    }

    /**
     * POST /v1/accounts/{accountId}/teams with {@code {"name":"Legal","visibility":"sender"}}.
     * @param name nonblank team name of up to 64 characters
     * @param visibility team (all members), sender (sender only), or null for team
     * @param accountId workspace ID or null for the default
     * @return team with ID, name, visibility, empty member_ids, created_at and updated_at
     */
    public Team create(String name, String visibility, String accountId) {
        return create(name, visibility, accountId, null);
    }

    /**
     * Creates a team with a key that makes a retry return the first one.
     * See {@link #create(String, String, String)} for the payload and failures. The key is sent as
     * {@code Idempotency-Key} and belongs to this user or app, workspace and route. A repeat
     * ignores the body. 404 means the team was deleted; 409 {@code IdempotencyKeyInUse} means the
     * first request is still running. An OAuth token without {@code teams:read} makes the API ignore the key.
     * @param name nonblank team name of up to 64 characters
     * @param visibility team (all members), sender (sender only), or null for team
     * @param accountId workspace ID or null for the default
     * @param idempotencyKey new key per intended team, or null to omit it
     * @return the created team, or its current state on a repeat request
     * @throws ValidationException for invalid input or a blank or nonprintable key
     */
    public Team create(String name, String visibility, String accountId, String idempotencyKey) {
        SigningRules.validateIdempotencyKey(idempotencyKey);
        String body = teamBody(requireId(name, "Team name"), visibility);
        return call("Failed to create team", () -> http.post(teamsPath(accountId), body, idempotencyKey), Team.class);
    }

    /**
     * Uses the configured workspace. See {@link #update(String, String, String, String)} for the wire contract.
     * @param teamId team to change
     * @param name new name, up to 64 characters or null to leave unchanged
     * @param visibility team or sender, or null to leave unchanged
     * @return updated team
     */
    public Team update(String teamId, String name, String visibility) {
        return update(teamId, name, visibility, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/teams/{teamId} with changed fields, e.g. {@code {"visibility":"sender"}}.
     * @param teamId team to change
     * @param name new name, up to 64 characters or null to leave unchanged
     * @param visibility team or sender, or null to leave unchanged
     * @param accountId workspace ID or null for the default
     * @return updated team in the same form as {@link #list(String)}
     */
    public Team update(String teamId, String name, String visibility, String accountId) {
        String body = teamBody(name, visibility);
        return call("Failed to update team", () -> http.put(teamPath(teamId, accountId), body), Team.class);
    }

    /**
     * Uses the configured workspace. See {@link #delete(String, String)} for the wire contract.
     * @param teamId team to delete
     */
    public void delete(String teamId) {
        delete(teamId, null);
    }

    /**
     * DELETE /v1/accounts/{accountId}/teams/{teamId} without a body. Discards {@code {"deleted":true}}.
     * A nonempty team returns 409. Use {@link #deleteAndMove(String, String, String)} to refile its contents.
     * @param teamId team to delete
     * @param accountId workspace ID or null for the default
     */
    public void delete(String teamId, String accountId) {
        callVoid("Failed to delete team", () -> http.delete(teamPath(teamId, accountId)));
    }

    /**
     * Uses the configured workspace. See {@link #deleteAndMove(String, String, String)} for the wire contract.
     * @param teamId team to delete
     * @param targetTeamId another team ID, or null to remove all team restrictions
     */
    public void deleteAndMove(String teamId, String targetTeamId) {
        deleteAndMove(teamId, targetTeamId, null);
    }

    /**
     * DELETE /v1/accounts/{accountId}/teams/{teamId}?team_id=target without a body.
     * Discards {@code {"deleted":true}}. An empty query value makes all contents workspace-visible.
     * @param teamId team to delete
     * @param targetTeamId another team ID, or null to remove all team restrictions
     * @param accountId workspace ID or null for the default
     */
    public void deleteAndMove(String teamId, String targetTeamId, String accountId) {
        String path = teamPath(teamId, accountId) + "?team_id=" + encode(destination(teamId, targetTeamId));
        callVoid("Failed to move contents and delete team", () -> http.delete(path));
    }

    /**
     * Uses the configured workspace. See {@link #moveAll(String, String, String)} for the wire contract.
     * @param teamId source team
     * @param targetTeamId another team ID, or null for workspace-wide visibility
     * @return counts of moved items
     */
    public TeamMoveResult moveAll(String teamId, String targetTeamId) {
        return moveAll(teamId, targetTeamId, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/teams/{teamId}/move with {@code {"team_id":"target"}} or
     * {@code {"team_id":null}}. Existing scheduled sends keep their execution times.
     * @param teamId source team
     * @param targetTeamId another team ID, or null for workspace-wide visibility
     * @param accountId workspace ID or null for the default
     * @return moved counts, e.g. {@code {"documents":2,"envelopes":1,"templates":3}}
     */
    public TeamMoveResult moveAll(String teamId, String targetTeamId, String accountId) {
        String body = moveBody(teamId, targetTeamId);
        return call("Failed to move team contents",
                () -> http.put(teamPath(teamId, accountId) + "/move", body), TeamMoveResult.class);
    }

    /**
     * Uses the configured workspace. See {@link #addMembers(String, List, String)} for the wire contract.
     * @param teamId destination team
     * @param userIds one or more workspace user IDs
     * @return team and member access flags
     */
    public TeamMembersResult addMembers(String teamId, List<String> userIds) {
        return addMembers(teamId, userIds, null);
    }

    /**
     * POST /v1/accounts/{accountId}/teams/{teamId}/members with {@code {"user_ids":["u"]}}.
     * @param teamId destination team
     * @param userIds one or more workspace user IDs
     * @param accountId workspace ID or null for the default
     * @return updated team and per-member access, e.g.
     * {@code {"team":{"id":"t","member_ids":["u"]},"credentials":[{"user_id":"u","api_key":false,"oauth_grants":[]}]}}.
     * OAuth callers receive an empty credentials list.
     */
    public TeamMembersResult addMembers(String teamId, List<String> userIds, String accountId) {
        if (userIds == null || userIds.isEmpty()) throw new ValidationException("Member IDs are required");
        var ids = userIds.stream().map(id -> requireId(id, "User ID")).toList();
        String body = serialise(Map.of("user_ids", ids));
        return call("Failed to add team members",
                () -> http.post(teamPath(teamId, accountId) + "/members", body), TeamMembersResult.class);
    }

    /**
     * Uses the configured workspace. See {@link #removeMember(String, String, String)} for the wire contract.
     * @param teamId team ID
     * @param userId workspace user ID
     * @return updated team
     */
    public Team removeMember(String teamId, String userId) {
        return removeMember(teamId, userId, null);
    }

    /**
     * DELETE /v1/accounts/{accountId}/teams/{teamId}/members/{userId} without a body.
     * @param teamId team ID
     * @param userId workspace user ID
     * @param accountId workspace ID or null for the default
     * @return team as in {@link #list(String)}, with the user removed from member_ids
     */
    public Team removeMember(String teamId, String userId, String accountId) {
        String path = teamPath(teamId, accountId) + "/members/" + pathSegment(userId, "User ID");
        return call("Failed to remove team member", () -> http.delete(path), Team.class);
    }

    /**
     * PUT /v1/documents/{documentId}/team with {@code {"team_id":"t"}} or {@code {"team_id":null}}.
     * Move an envelope's documents together through {@link #moveEnvelope(String, String)}.
     * @param documentId standalone document ID
     * @param teamId destination ID or null for workspace-wide visibility (owners only)
     * @return unexpanded document with the new team_id, e.g. {@code {"id":"d","team_id":"t"}}
     */
    public Document moveDocument(String documentId, String teamId) {
        String path = "/documents/" + pathSegment(documentId, "Document ID") + "/team";
        return call("Failed to move document", () -> http.put(path, moveBody(null, teamId)), Document.class);
    }

    /**
     * Uses the configured workspace. See {@link #moveEnvelope(String, String, String)} for the wire contract.
     * @param envelopeId envelope to move with its documents
     * @param teamId destination ID or null for workspace-wide visibility (owners only)
     * @return updated envelope
     */
    public DocumentEnvelope moveEnvelope(String envelopeId, String teamId) {
        return moveEnvelope(envelopeId, teamId, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/envelopes/{envelopeId}/team with {@code {"team_id":"t"}} or
     * {@code {"team_id":null}}. A non-owner must have sent every document ever in the envelope.
     * @param envelopeId envelope to move with its documents
     * @param teamId destination ID or null for workspace-wide visibility (owners only)
     * @param accountId workspace ID or null for the default
     * @return updated envelope, e.g. {@code {"id":"e","team_id":"t","documents":[{"id":"d"}]}}
     */
    public DocumentEnvelope moveEnvelope(String envelopeId, String teamId, String accountId) {
        String path = accountPath(accountId) + "/envelopes/" + pathSegment(envelopeId, "Envelope ID") + "/team";
        return call("Failed to move envelope", () -> http.put(path, moveBody(null, teamId)), DocumentEnvelope.class);
    }

    /**
     * Uses the configured workspace. See {@link #moveTemplate(String, String, String)}.
     * @param templateId template to move
     * @param teamId team ID or null for workspace-wide visibility (owners only)
     * @return updated template
     */
    public Template moveTemplate(String templateId, String teamId) {
        return moveTemplate(templateId, teamId, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/templates/{templateId}/team with {@code {"team_id":"t"}}
     * or {@code {"team_id":null}}. Future documents inherit the team. Existing documents stay put.
     * Owners may move any template. Its creator may file it in a team they belong to.
     * OAuth requires {@code templates:write}. Invalid destinations return 400, invalid credentials
     * 401, permission or plan restrictions 403, hidden or missing templates 404 and server errors 500.
     * @param templateId template to move
     * @param teamId team ID or null for workspace-wide visibility (owners only)
     * @param accountId workspace ID or null for the configured workspace
     * @return updated template, e.g. {@code {"id":"tpl","team_id":"t","name":"Agreement"}}
     */
    public Template moveTemplate(String templateId, String teamId, String accountId) {
        String path = accountPath(accountId) + "/templates/" + pathSegment(templateId, "Template ID") + "/team";
        return call("Failed to move template", () -> http.put(path, moveBody(null, teamId)), Template.class);
    }

    /**
     * Uses the configured workspace. See {@link #getCredentialReach(String, String)} for the wire contract.
     * @param userId workspace member
     * @return member access flags
     */
    public TeamCredentialReach getCredentialReach(String userId) {
        return getCredentialReach(userId, null);
    }

    /**
     * GET /v1/accounts/{accountId}/members/{userId}/credentials without a body. Owners only, no OAuth.
     * @param userId workspace member
     * @param accountId workspace ID or null for the default
     * @return visibility flags, e.g.
     * {@code {"api_key":false,"oauth_grants":[{"id":"g","client":"CRM","workspace_wide":false}]}}
     */
    public TeamCredentialReach getCredentialReach(String userId, String accountId) {
        return call("Failed to read member access",
                () -> http.get(credentialsPath(userId, accountId)), TeamCredentialReach.class);
    }

    /**
     * Uses the configured workspace. See {@link #setCredentialReach(String, Boolean, Map, String)} for the wire contract.
     * @param userId workspace member
     * @param apiKey workspace-wide visibility flag or null to leave unchanged
     * @param oauthGrants grant IDs mapped to visibility flags or null to leave unchanged
     * @return updated access flags
     */
    public TeamCredentialReach setCredentialReach(String userId, Boolean apiKey, Map<String, Boolean> oauthGrants) {
        return setCredentialReach(userId, apiKey, oauthGrants, null);
    }

    /**
     * PUT /v1/accounts/{accountId}/members/{userId}/credentials with e.g.
     * {@code {"api_key":false,"oauth_grants":{"g":true}}}. Owners only, no OAuth.
     * True grants visibility into every team and requires the Teams feature. False restores
     * member visibility. This changes access only and never creates or returns a key.
     * @param userId workspace member
     * @param apiKey workspace-wide visibility flag or null to leave unchanged
     * @param oauthGrants grant IDs mapped to visibility flags or null to leave unchanged
     * @param accountId workspace ID or null for the default
     * @return updated flags as in {@link #getCredentialReach(String, String)}
     */
    public TeamCredentialReach setCredentialReach(String userId, Boolean apiKey, Map<String, Boolean> oauthGrants,
                                                   String accountId) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (apiKey != null) body.put("api_key", apiKey);
        if (oauthGrants != null) {
            var grants = new LinkedHashMap<>(oauthGrants);
            for (Map.Entry<?, ?> entry : grants.entrySet()) {
                if (!(entry.getKey() instanceof String id) || id.isBlank() || !(entry.getValue() instanceof Boolean)) {
                    throw new ValidationException("Grant IDs require boolean visibility flags");
                }
            }
            if (!grants.isEmpty()) body.put("oauth_grants", grants);
        }
        if (body.isEmpty()) throw new ValidationException("Member access changes are required");
        return call("Failed to update member access",
                () -> http.put(credentialsPath(userId, accountId), serialise(body)), TeamCredentialReach.class);
    }

    private String accountPath(String account) {
        return "/accounts/" + pathSegment(accountId(account), "Account ID");
    }

    private String teamsPath(String account) {
        return accountPath(account) + "/teams";
    }

    private String teamPath(String teamId, String account) {
        return teamsPath(account) + "/" + pathSegment(teamId, "Team ID");
    }

    private String credentialsPath(String userId, String account) {
        return accountPath(account) + "/members/" + pathSegment(userId, "User ID") + "/credentials";
    }

    private String teamBody(String name, String visibility) {
        Map<String, String> body = new LinkedHashMap<>();
        if (name != null) body.put("name", requireText(name, "Team name", 64));
        if (visibility != null) {
            if (!visibility.equals("team") && !visibility.equals("sender")) {
                throw new ValidationException("Visibility must be team or sender");
            }
            body.put("visibility", visibility);
        }
        if (body.isEmpty()) throw new ValidationException("Team changes are required");
        return serialise(body);
    }

    private static String destination(String source, String target) {
        if (target == null) return null;
        if (target.equals(source)) throw new ValidationException("Destination must differ from the source team");
        return requireId(target, "Destination team ID");
    }

    private String moveBody(String source, String target) {
        return serialise(Collections.singletonMap("team_id", destination(source, target)));
    }
}
