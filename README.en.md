# Assinafy Java SDK

*[Leia em português](README.md) · English*

A Java client for all 171 integration operations in the [Assinafy API](https://api.assinafy.com.br/v1/docs).
Use an API key or OAuth 2.1. Manage passwords and keys in the Assinafy app.
The [reference](docs/API_REFERENCE.md) covers each route, request, response and error.

## Requirements and installation

- JDK 25 LTS (`>=25,<26`) and TLS 1.2 or later.
- Maven 3.10.3 through the Maven Wrapper to build the project.
- OkHttp and Jackson as runtime dependencies.
```xml
<dependency>
  <groupId>com.assinafy</groupId>
  <artifactId>assinafy-sdk</artifactId>
  <version>2.15.0</version>
</dependency>
```

Gradle: `implementation("com.assinafy:assinafy-sdk:2.15.0")`.

## Complete signing flow

Keep the workspace key in an environment variable. Reuse one `AssinafyClient` per configuration.

```java
import com.assinafy.sdk.AssinafyClient;
import com.assinafy.sdk.request.UploadAndRequestSignaturesRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;

var client = AssinafyClient.create(System.getenv("ASSINAFY_API_KEY"), System.getenv("ASSINAFY_ACCOUNT_ID"));

var result = client.uploadAndRequestSignatures(
    UploadAndRequestSignaturesRequest.builder()
        .requireScrollToEnd(true).requireSignatureImage(true)
        .fileData(Files.readAllBytes(Path.of("contract.pdf")))
        .fileName("contract.pdf")
        .signers(List.of(UploadAndRequestSignaturesRequest.SignerEntry.builder()
                .name("Example Signer")
                .email("signer@example.invalid")
                .build()))
        .message("Please sign this document")
        .expiresAt(OffsetDateTime.now().plusDays(7).toString())
        .build()
);

String documentId = result.getDocument().getId();
String assignmentId = result.getAssignment().getId();
// After the certification webhook:
var finalDocument = client.documents().details(documentId);
if ("certificated".equals(finalDocument.getStatus())) {
    Files.write(Path.of("signed-contract.pdf"), client.documents().download(documentId));
    Files.write(Path.of("certificate.pdf"),
        client.documents().download(documentId, "certificate-page"));
}
```

The helper validates before upload, sends the PDF, waits for metadata, reuses or creates signers, and
creates a `virtual` assignment. After a later failure it attempts to remove only resources whose
creation was confirmed, using `delete(documentId, true)` to protect assigned documents.
Direct `collect` requests can infer signers from placed fields. Estimates and scheduled sends need a signer list.
For [choice fields](docs/API_REFERENCE.md#59-create-field), submit the exact label. For a checkbox, send a JSON boolean.

1. Persist IDs. To estimate before sending, upload separately and call `assignments().estimateCostTyped(...)`.
2. Treat initial processing (`metadata_ready`) and final certification (`certificated`) as separate stages.
3. Consume webhooks idempotently and wait for `certificated` before downloading final artifacts.
4. Store the final files. Use `signers().downloadCertifiedCopy(token, true)` for the PAdES PDF from a sent link.

Set an ISO 8601 deadline at least an hour ahead. Dates end at 23:59 UTC. Times use UTC unless you supply an offset.
Free workspaces limit signers to three (`403 FreePlanSignerLimit`) and daily emails (`429 FreePlanEmailLimit`). Honor `getRetryAfter()`.

Uploads accept PDF, DOC, DOCX and ODT; Word/OpenDocument files are converted to PDF by the API.
For queues over 30 seconds use `waitForReady(false)` with webhooks or `documents().waitUntilReady(id, maxWaitMs, pollIntervalMs)`.

On paid plans, set `approvers(List.of(new ApproverReference(id, "Email")))` on the assignment or upload workflow.
Include reviewers in the estimate. All must approve before signing starts.
Set `allowHandoff(true)` on an assignment or envelope to allow one transfer per eligible signer.
Read `signers().getWorkflow(code)` after verification. Call `approve` or `handoff` only on the participant's instruction.
See [approvals, handoff and sender replacement](docs/API_REFERENCE.md#approvals-handoff-and-signer-replacement).

## Verification and notifications

| Verification | Requirement | Notification |
|---|---|---|
| `Email` | Valid email | `Email` |
| `Whatsapp` | E.164 number, such as `+15555550123` | `Whatsapp` |
| `DigitalCertificate` | Enabled feature, CPF/CNPJ, and `virtual` assignment | `Email` or `Whatsapp` |
| `IdDocumentFaceMatchBasic` | Enabled feature, CPF, and explicit biometric consent | `Email` or `Whatsapp` |
| `Bypass` | `VerificationBypass` feature; signs without a verification code | `Email`, `Whatsapp`, or `Bypass` (no invitation) |

Pass workspace signer IDs to `copyReceivers(...)` for certified copies.
Each signer accepts at most one channel. `step` defines a contiguous order starting at 1; signers in
the same step sign in parallel. An empty or omitted list can trigger automatic channel selection.
`requireScrollToEnd(true)` asks the signer to scroll through the document. `requireSignatureImage(true)`
requires a stored signature image for virtual signing except with a digital certificate. See
[signing rules](docs/API_REFERENCE.md#signing-behavior) for custom pages and `SignatureMissing`. On paid plans, `hideSigners(true)` hides signers from each other and `hideSignerCount(true)` also hides how many there are.

Biometrics require consent before `startIdentityVerification(accessCode, true)`. Do not log, store in
browser storage, or alter the capture URL fragment. Evidence exists only during review and must not
be cached.

ICP-Brasil A1/A3 signing uses `startCertificateSignature` and `completeCertificateSignature` with Web
PKI. Allow one certificate signer per step; the ordinary signing endpoint does not complete this
method. Confirm `certificated` before download. Complete flows and payloads are in the
[reference](docs/API_REFERENCE.md#deployed-extensions).

## Envelopes and embedded signing

`envelopes().create(...)` sends up to 20 processed documents to shared signers; every document keeps
its own signature, status and artifacts. Estimate with `envelopes().estimateCost(...)`, set
`maxTotalCredits` to cap the charge, and persist an idempotency key for creation.
For direct assignments use `assignments().create(documentId, request, key)`. Save the key before sending.
Retry with the same document and key to recover the assignment without a second invitation or charge.
OAuth needs both `documents:read` and `documents:write` for this. Repeat an upload only with the key it was first sent with.
Template documents, uploads, signers, fields, tags, teams and workspaces accept their own [creation keys](docs/API_REFERENCE.md#creation-keys).

For an iframe, register its origin with `embed().addOrigin(...)`, select `embedded(true)` on an
Email, Whatsapp or Bypass signer, then call `embed().createSession(documentId, assignmentId, signerId)`.
Give the URL only to the authorized frontend; it expires and can be exchanged once by the Assinafy
page. Never log the URL or access code. Biometrics and certificates use the hosted flow.
`documents().cancel(documentId)` cancels a pending document and keeps it with its files and history.
Search with [signer filters](docs/API_REFERENCE.md#101-search-signers-documents) via `signers().searchDocumentsWithFiltersAsWorkspace(signerId, params)`.

## Scheduled sends and delivery tracking

`scheduledSends().createAssignment(documentId, request, sendAt)` and
`createEnvelope(request, sendAt)` accept a `java.time.Instant` one hour to 90 days ahead. Set any
expiration at least two hours later. List, cancel, or send now through the same resource;
OAuth requires `documents:write`, including listing. Reconcile uncertain outcomes before retrying.
Creating schedules requires an active paid plan or contract. A previously scheduled send without daily email capacity stays `pending` with `getNextAttemptAt()`.

Use `documents().listWatchers(...)` / `setWatchers(...)` for up to ten email contacts (API key only).
Set `SignerEmailFailed` in email preferences or workspace policy for undeliverable invitations.
`assignments().notificationHistory(...)` returns delivery/open times; opens are not proof of reading.
Use `signAs("Witness")` on assignments, templates or envelopes. For two capacities on an assignment, repeat the ID with distinct capacities and matching settings, including in estimates.
Read capacities with `assignments().signerCapacities(...)`. Envelope reminders have `envelopes().estimateResendCost(...)`.
Set `.reminder("daily")` or `.reminder("weekly")` when creating a request or envelope.
[`signers().stopReminders(accessCode)`](docs/API_REFERENCE.md#scheduling-watchers-and-delivery-tracking) stops automatic reminders. Manual reminders and the deadline notice continue.

## OAuth 2.1 for marketplace applications

Use Authorization Code + PKCE with an HTTPS redirect. `oauth().createAuthorizationUrl(...)` returns
the URL, `state`, PKCE verifier, issuer, and `nonce`; keep the entire object server-side. At the
callback, `readAuthorizationCallback(...)` validates parameters and returns the code for
`exchangeCode(...)`.

Access tokens last one hour. Every refresh rotates the refresh token and begins a fresh 30 days:
serialize refreshes per connection and save the new token set atomically. Never retry a refresh whose
result is uncertain; reconnect instead. Revoke the latest token, and never log tokens, PKCE, `state`,
`nonce`, consent URLs, or signing URLs. `offline_access` is not returned in `scope`.

## Webhooks

Create endpoints with a public HTTPS URL. Accounts have one endpoint or up to three on paid plans.
Enable `signing_enabled` and immediately store `WebhookEndpoint.getSecret()` when creation or an
update returns it. OAuth cannot read the secret but can rotate it with `webhooks:write`; rotation
invalidates the previous secret immediately by default. `rotateEndpointSecret(id, true)` keeps it
valid for 24 hours; store the new secret and honor `previous_secret_expires_at`.

```java
byte[] rawBody = requestBodyBytes;
if (!com.assinafy.sdk.util.WebhookSignature.verify(secret, requestHeaders, rawBody)) {
    throw new SecurityException("Invalid webhook signature");
}
```

Verify the raw body before deserializing, deduplicate by `webhook-id`, check `account_id`, and process
asynchronously. Return 2xx quickly: the API makes up to six attempts about ten minutes apart and holds
an endpoint after ten consecutive undelivered events.

## Teams, contracts and language

Set `teamId(...)` on uploads through the workflow or on template requests to restrict access from creation.
Use `teams()` to manage membership and move documents or envelopes. OAuth uses `teams:read` and `teams:write`.
`teams().moveTemplate(id, teamId)` requires `templates:write` for OAuth. Future documents inherit the team.
Owners set member login policy with `UpdateWorkspaceRequest.builder().requireMfa(true)`.
Use the owner’s API key for member access settings and `workspaces().getIdentity(accountId)`.
Use `contracts().set(...)` for terms or amendments. Pass the last `updated_at` on changes to detect conflicts.
`signers().setLanguage(code, "en")` saves the signer's preference. `acceptLanguage("en")` changes API messages.
See [requests and responses](docs/API_REFERENCE.md#teams-workspace-identity-and-signer-language).

Owners can [manage retention](docs/API_REFERENCE.md#document-retention) with `retention()`. Restore hidden documents before erasure, even if the period is disabled.
Set `PlanLimitNear` and `PlanLimitReached` through `users().updateNotificationPreferences(...)` for monthly Free plan emails.

## Errors

Success methods return envelope `data`; OAuth returns flat JSON and downloads return `byte[]`.
Invalid input raises `ValidationException` before the network. Remote failures use
`AuthenticationException`, `RateLimitException`, `ApiException`, `OAuthException`, or
`NetworkException`. `ApiException.getCode()` returns the refusal code (`DocumentClosed`,
`FreePlanSignerLimit`, `PlanRestricted`...) and `getFieldErrors()` the per-field errors. See the [operation reference](docs/API_REFERENCE.md) for every documented
request/response field and status code.

Build with JDK 25 and `./mvnw clean verify`. License: [MIT](LICENSE).
