# Changelog

All notable changes to `com.assinafy:assinafy-sdk` will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [2.16.0] - 2026-12-31

### Changed

- The default transport sends every request that changes data once. Reads, estimates and field
  validations may still be re-sent after a connection failure or a `503` with `Retry-After: 0`.
- All clients in a process share one connection pool, so an application serving many workspaces
  reuses its connections.
- Document tag requests and template documents accept at most 1,000 tag names, the API's limit.
- Update Okio to 3.19.0, the Maven Enforcer plugin to 3.8.0 and the Maven Wrapper to 3.4.0.

### Fixed

- An API key or token with a line break, space or non-ASCII character is refused when the client is
  built. Its value no longer appears in exception messages.
- Envelope creation refuses `maxTotalCredits` on a document instead of ignoring it.
- An embed `parentOrigin` over 255 characters is refused before sending.
- Document that field patterns need delimiters (`/^[A-Z]+$/`), that upload `metadata` is not
  stored by the API, the `location` of webhook events, and the refusals for replaced signers,
  abandoned identity checks and embed session limits.

**Migration:** trim API keys and tokens loaded from files. Set the envelope credit ceiling on
`CreateEnvelopeRequest`; `maxTotalCredits` on `EnvelopeDocumentRequest` applies to
`envelopes().addDocument(...)`. Handle `NetworkException` on writes by reading the current state or
repeating the call with its saved creation key.

## [2.15.0] - 2026-12-29

### Added

- Hide signers from each other with `hideSigners(true)`, and how many there are with
  `hideSignerCount(true)`, on assignments, template documents, envelopes, scheduled sends,
  estimates and the upload workflow. Requires a paid plan.
- Rename a placed field or change whether it is required on one document with `field_name` and
  `field_required` in `entries`. Read the name with `AssignmentItem.getFieldName()`.
- Pass an idempotency key when creating workspaces, documents by upload, signers, fields, tags
  and teams. Repeating a request with its key returns the item it created.
- Replace signing links already sent to an old contact with `cancelPreviousLinks(true)` on signer updates.
- Read tag usage with `documents().listTags(documentId, accountId, params)`, activity locations
  with `ActivityOrigin.getLocation()`, and `getPageCount()` and `getCreatedBy()` on public documents.
- Upload WebP logos, and clear a workspace color by passing an empty string.

### Changed

- Assignment estimates accept steps with gaps and `collect` without entries.
- Template estimates send `embedded` and `step`, so they return the same refusals as creation.
- Template editor fields accept numbers and `true` as well as text.
- Signer and workspace names are limited to 255 characters and email addresses to 254 before sending.

### Fixed

- Contract amendments may set an end date without the SDK comparing it to the start date.
- Contract renewal and termination accept a null `updatedAt`.
- GIF logos and malformed certified-copy tokens are refused before sending, as the API never accepts them.

**Migration:** convert GIF logos to PNG, JPEG or WebP. Pass certified-copy tokens exactly as they
appear in the link (64 lowercase hexadecimal characters). A template estimate with `embedded(true)`
now requires the Embed feature. A custom `ApiHttpClient` must override the new `postMultipart`
overload to accept upload keys.

## [2.14.0] - 2026-12-24

### Added

- Pass a saved idempotency key to `assignments().create(documentId, request, key)` to recover
  the assignment after a lost response. OAuth requires both `documents:write` and `documents:read`.
- Set `requireSignatureImage(true)` on assignments, envelopes, template documents and the
  upload workflow. Scheduled sends preserve the requirement. Digital certificates are exempt.
- Filter and paginate signer document searches with `searchDocumentsWithFilters(...)` and
  `searchDocumentsWithFiltersAsWorkspace(...)`.
- Read and update `SignerEmailFailed` in email preferences and workspace notification policy.

### Fixed

- The default transport prevents automatic resubmission of document uploads, template document
  creation, envelope creation and additions to envelopes.
- Template creation checks tag names before sending, using the same 64-character limit as document tags.

## [2.13.0] - 2026-12-22

### Added

- Require approval before signing with `approvers` on assignments, estimates, scheduled
  assignments and the upload workflow. Verified reviewers can use `signers().approve(...)`.
- Enable one recipient transfer with `allowHandoff(true)` on assignments and envelopes,
  including scheduled sends. Read eligibility with `signers().getWorkflow(...)` and transfer
  pending documents with `signers().handoff(...)`.
- Preview the affected documents and invitation price with `assignments().previewReplacement(...)`.
  Replace a pending signer with `assignments().replaceSigner(...)` and an optional credit ceiling.

### Fixed

- The default transport sends assignment creation and individual or bulk rejections only once,
  even when the server returns HTTP 503 with `Retry-After: 0`.
- Tag changes validate the 64-character limit after trimming and collapsing whitespace.
  List filters reject collections, maps and arrays. Use comma-separated text for multiple expansions.

## [2.12.0] - 2026-12-18

### Added

- Manage document retention with `retention()`. Workspace owners can set the period,
  keep individual documents and restore hidden documents before erasure.
- Read `awaiting_certification` in expanded document searches, `is_readable` in signer
  document lists and `erased_at` during hash verification.
- Configure monthly Free plan email notices with `PlanLimitNear` and `PlanLimitReached`.

### Fixed

- Collect estimates for one contact in two capacities reject malformed field signer IDs
  before sending the request.

## [2.11.0] - 2026-12-17

### Added

- Move templates with `teams().moveTemplate(...)`. New documents inherit the template's team.
  Bulk team moves return the number of templates moved.
- Set `requireScrollToEnd(true)` on assignments, scheduled assignments and the upload workflow.
  Read the requirement on signer views and submit the scroll declaration with individual,
  bulk or digital certificate signatures.
- Assign signing capacities to template roles and envelope signers. One contact can sign
  an assignment in two capacities with a single signature.
- Read and update the workspace MFA policy. Use `uploadLogoWithMetadata` for the stored
  image type, version and update time.

### Fixed

- Assignment estimates preserve contact IDs, signing order and embedded settings so that
  two capacities for one contact can be priced together.
- The default transport no longer repeats individual, bulk or certificate signing requests.

Migration: Include the trailing `templates` component in `TeamMoveResult` record patterns.
The two-argument constructor remains available. Supply valid signer steps and embedded
settings on estimates, which now validate them as on creation.

## [2.10.0] - 2026-12-14

### Added

- Create and update choice fields with `choices(...)` and `display(...)`. Choose a menu or radio buttons.
- Read expanded tag usage and counts, assignment signer language, user MFA status and the
  resource type on teams and workspace identities.

### Fixed

- Signing accepts checkbox booleans, numbers, exact choice labels and optional empty values.
- The default transport no longer repeats expiration changes after a delivery failure.
- Certified PDF and PAdES downloads validate the link token before making a request.

Migration: Pass the 64 lowercase hexadecimal characters from the download link to
`downloadCertifiedCopy`. Invalid tokens now raise `ValidationException` locally.
The original team and identity constructors remain available. Record patterns must include
the new trailing `resource` component.

## [2.9.0] - 2026-12-12

### Added

- `teams()` manages teams, membership, document and envelope filing, and the visibility of
  existing credentials. OAuth applications can request `teams:read` and `teams:write`.
- File documents under a team during upload, the signing workflow or template creation.
  Documents and envelopes expose `getTeamId()`.
- Workspace owners can read and update their identity with `getIdentity` and `updateIdentity`.
  Workspace usage now includes the subscription type and features.
- `signers().setLanguage(...)` saves the signer's preference. User and signer responses expose
  `getLanguage()`. The `acceptLanguage(...)` client option selects the language of API messages.
- `documents().delete(id, true)` refuses deletion when the document has an assignment.
- Direct `collect` assignments can infer signers from placed fields. The SDK validates field
  geometry and rejects duplicate or unplaced signer IDs before sending.

### Fixed

- Assignment creation and scheduled assignments send `copyReceivers(...)` as `copy_receiver_ids`
  so the API includes the intended copy recipients. Pass existing workspace signer IDs.
- Failed signing workflows use guarded document deletion and retain created signers if document
  cleanup fails.

## [2.8.0] - 2026-12-08

### Added

- Assignment, envelope and scheduled-send requests support `daily` or `weekly` automatic e-mail
  reminders through `.reminder(...)`; envelope estimates validate the setting without pricing it.
- `signers().stopReminders(accessCode)` lets a signer stop automatic reminders for their request or
  envelope while leaving manual reminders and the deadline notice enabled.

## [2.7.0] - 2026-12-02

### Changed

- The API reference lists the four current app-managed authentication operations. The SDK exposes
  all 143 integration operations and does not expose login, password or API-key creation.

## [2.6.0] - 2026-11-30

### Added

- `documents().cancel(documentId)` cancels a document out for signature or held for an identity
  review and keeps it, its files and its history.
- `ApiException.getCode()` and `getFieldErrors()` expose the error envelope's refusal code and its
  per-field `FieldError` entries. A blank envelope message falls back to the first field error.
- The `Bypass` verification method, gated by the workspace's `VerificationBypass` signing feature.
  A Bypass signer accepts no channel, `Email`, `Whatsapp` or `Bypass`; embedded signers accept
  `Bypass`, `Email` or `Whatsapp` verification.
- `ScheduledSend.getNextAttemptAt()` for sends postponed by the free plan's daily signer e-mail limit.

### Changed

- Scheduled sends, signer capacities, notification history, watchers and envelope reminder
  estimates are generally available.
- Javadoc lists every documented HTTP status with its refusal codes, including
  `FreePlanSignerLimit`, `FreePlanEmailLimit`, `DocumentClosed`, `EnvelopeOpen`,
  `TermsNotAccepted` and `InvalidEmail`.
- Envelope and scheduled-send listings forward a `per-page` above 50; the API returns at most 50.
- The default transport never replays webhook secret rotation, signer verification-code
  submission, certified-copy delivery, signed-download and reminder resends, signer token resends,
  identity-verification starts, certificate signature completion, or OAuth token and revocation
  requests.
- The `String`-returning `rotateEndpointSecret` overloads send `keep_previous: false` explicitly.
- Jackson 2.21.9 on the 2.21 LTS line, Maven 3.10.2 and setup-java 6.3.0. Dependabot keeps Jackson
  on its LTS line.
- Duplicate-signer detection matches only a `409` or a `400` whose message says the contact already
  exists, and never an `InvalidEmail` refusal.
- `BaseResource.requireId` and `requireText` are static.

### Fixed

- Signer-code document downloads default to and accept only `original`; other artifacts are
  refused before the request.
- Envelope collect documents accept pages without fields.
- Contract set requests with a `relation_type` refuse terms that relation cannot change.
- Document downloads validate the artifact name, document listing validates `method`, and
  template creation validates each `editor_fields` entry.
- `confirmSignerData` validates a supplied e-mail address before the request.
- `OAuthResource` requires its credential-free transport and rejects a null one.

### Removed

- User-session operations: `authentication()` (login, social login, password change and reset,
  two-factor login), `apiKeys()`, and the two-factor methods of `users()` (`listMfaMethods`,
  `startTotpEnrollment`, `confirmTotpEnrollment`, `regenerateRecoveryCodes`, `removeMfaMethod`),
  with the `AuthSession`, `AuthAccount`, `MfaMethod`, `MfaStatus`, `TotpEnrollment` and `ApiKey`
  models.
- `SignerResource.downloadDocument(signerId, documentId, artifactName)` without an access code; the
  API redirects such requests to an expired-link page.
- `isReadOnly` and `isVisible` on `CreateFieldRequest` and `UpdateFieldRequest`; the API ignores
  them. `FieldDefinition` still returns both.
- The `cpf` JSON alias on `CreateSignerRequest` and `UpdateSignerRequest`; request JSON uses
  `government_id`. The deprecated `cpf(...)` builder methods remain.

### Deprecated

- `Document.getActivities()` and `Template.getAccountId()`: the API does not return these fields.

### Migration

- Authenticate with `AssinafyClientOptions.apiKey(...)` or an OAuth access token from `oauth()`.
  Sign-in, passwords, two-factor methods and API keys are managed in the Assinafy web app.
- Call `downloadDocument(signerId, documentId, "original", signerAccessCode)`, or
  `documents().download(documentId, artifactName)` with workspace credentials for other artifacts.
- Remove `isReadOnly(...)` and `isVisible(...)` from field request builders.
- Signer request JSON must use `government_id`; Java callers use `governmentId(...)` (the deprecated
  `cpf(...)` builder methods still set it).
- A signer-code download without an artifact name now returns `original` instead of requesting
  `certificated`, which the API refused.
- Recompile subclasses of `BaseResource`, and pass a non-null credential-free transport when
  constructing `OAuthResource` directly.

## [2.5.0] - 2026-11-24

### Added

- PDF, DOC, DOCX and ODT uploads use their matching multipart media types.
- Scheduled assignments and envelopes, including listing, cancellation and immediate sending.
- Document watchers, signer capacities through `sign_as`, notification delivery/open timestamps,
  and envelope reminder cost estimates.

### Fixed

- Scheduled-send mutations cannot replay request bodies after transient HTTP responses.
- OAuth callbacks reject malformed UTF-8 percent escapes instead of replacing their bytes.
- Contract lists and nested amendments decode when the API omits the optional resource discriminator.

### Changed

- Jackson uses the maintained 2.21.8 LTS line; Maven Wrapper is 3.10.1 and setup-java is 6.2.0.

## [2.4.0] - 2026-11-11

### Added

- Document envelopes with cost estimation, idempotent creation, document management, reminders,
  cancellation, activity history and ZIP downloads.
- Embedded signing origins and single-use sessions, signer branding and certified-copy delivery.
- Workspace usage and notification policy, user push preferences, webhook test deliveries and
  secret rotation with an optional 24-hour overlap.
- Credit ceilings and embedded signers for assignments and template documents; optional envelope
  and related-document expansions, envelope search and certificated page renders.

### Fixed

- Signer data confirmation accepts the current empty success payload and older signer responses.
- Signer updates accept empty email and WhatsApp strings to clear contact fields.
- Signer lookup follows pagination before creating a contact with an existing email.
- Template copy-receiver roles no longer cause false signing-order validation failures.
- Empty notification-preference updates fail locally, matching the API's required changes.

### Changed

- Okio is 3.18.2 and Maven Enforcer is 3.7.0.

## [2.3.0] - 2026-11-02

### Added

- `WebhookResource.listEndpointsByUrl(...)` filters endpoints by the exact registered URL while
  retaining compatibility with HTTP URLs stored before HTTPS became mandatory.

### Changed

- Assignment and template deadlines accept ISO 8601 dates, UTC date-times without an offset, and
  offset-aware date-times while retaining the one-hour minimum. Date-only values end at 23:59 UTC.
- Template documents can reuse an existing signer by email without also supplying a name. Inline
  template, signer create/update, and high-level workflow WhatsApp numbers are validated as E.164
  before a request is sent.
- New and changed webhook endpoint URLs require HTTPS. Endpoint updates expose the one-time secret
  returned when signing is enabled, and OAuth applications can rotate a secret with
  `webhooks:write`; the secret-read route remains unavailable to OAuth.
- OkHttp is 5.5.1, including its updated compromised-certificate blocklist. Maven Surefire and
  Failsafe are 3.6.1.

## [2.2.0] - 2026-10-28

### Added

- `ContractResource` exposes list, get, partial set, related-family, renewal and termination for
  document contracts, with typed `DocumentContract`, `DocumentContractAmendment`, request and
  external-reference models, local validation, and optimistic-concurrency timestamps.
- Template-document creation can select an existing signer by ID or reuse/create one from inline
  name, email and optional WhatsApp number.
- `DocumentResource.activities(documentId, params)` returns paginated activity results with `id`
  sorting.
- Contract lifecycle email switches, webhook hold/retry metadata, workspace webhook-endpoint
  limits, document contract/verification fields, and assignment document/timestamp fields.

### Changed

- Template `DigitalCertificate` signers are accepted for virtual templates; the API rejects
  templates with placed signer fields because they produce collect assignments.
- `AssignmentResource.estimateResendCostTyped(...)` returns `ResendCostEstimate`, matching the
  resend response's credit-only payload. Migration: replace `CostEstimate` with
  `ResendCostEstimate` and use `getTotal()`, `getCreditBalance()` and
  `getHasSufficientCredits()`.
- `WhatsappNotification.getSentAt()` and `setSentAt(...)` use the API's ISO 8601 `String` value
  instead of `Long`. Migration: parse the returned string with `OffsetDateTime` or `Instant` when
  date arithmetic is needed.
- Jackson BOM is 2.22.4 and the CI Java setup action is 6.1.0.

## [2.1.0] - 2026-10-19

### Fixed

- Reject `DigitalCertificate` signers unless a direct assignment is `virtual`, before creation or
  cost estimation can invite or charge for an unusable `collect` assignment. Template creation and
  estimation reject certificate signers until the API enforces its server-derived method. All paths
  expose the stable `digital_certificate_requires_virtual_method` validation code.

## [2.0.0] - 2026-10-16

### Added

- `IdDocumentFaceMatchBasic` verification for assignment and template-document creation and cost
  estimates, with either Email or WhatsApp notifications.
- `SignerResource.identityVerification(...)` and `startIdentityVerification(...)` expose hosted
  identity capture with explicit biometric consent. `AssignmentResource.identityVerification(...)`,
  `identityVerificationImage(...)` and `reviewIdentityVerification(...)` provide account review,
  evidence downloads and approval or rejection.
- `SignerIdentityVerification` and `SignerIdentityReview` expose session and review payloads.
  `Signer.getVerificationMethod()`, `AssignmentSigner.getIdentityVerificationStatus()` and
  `DocumentStatus.PENDING_IDENTITY_REVIEW` expose the identity-verification lifecycle.
- `WebhookResource.deleteEndpointByUrl(...)` removes an endpoint by its exact registered URL.

### Fixed

- `WebhookEndpoint.getSecret()` preserves the one-time signing secret returned at creation so
  OAuth applications can store it without access to the secret-read endpoint.
- `WhatsappNotification.Button.getUrl()` preserves simulated sandbox signing and verification links;
  production responses continue to omit these credentials.
- `DocumentResource.waitUntilReady(...)` returns processed documents in `pending_identity_review`
  or `certificating` instead of timing out while waiting for final certification.
- The signing guides state the current certificate-signature price of 0.5 credits plus notification.

### Changed

- Maven Wrapper uses Maven 3.10.0; CI artifact uploads use `actions/upload-artifact` 7.0.2.

### Security

- `OAuthAuthorizationRequest.toString()` redacts the consent URL, PKCE verifier, state and nonce.

## [1.14.1] - 2026-10-12

### Added

- `ApiException.getRateLimitLimit()`, `getRateLimitRemaining()`, `getRateLimitReset()` and
  `getRetryAfter()` return the `X-Rate-Limit-Limit`, `X-Rate-Limit-Remaining` and `X-Rate-Limit-Reset`
  quota and the `Retry-After` delay (seconds) of a `429`, so `RateLimitException` handlers can wait
  the time the API asks for.
- `SignerResource.listDocumentsAsWorkspace(...)` and `searchDocumentsAsWorkspace(...)` read a
  signer's documents with the workspace API key or bearer token.
- `FieldResource.validateAsWorkspace(...)` and `validateMultipleAsWorkspace(...)` validate field
  values with the workspace API key or bearer token.
- `PublicDocumentResource.sendTokenTyped(documentId, email)` returns the `{document, channel,
  recipient}` result as the new `TokenDelivery` record.
- `CreateSignerRequest.governmentId(...)`, `AssignmentSigner.getGovernmentId()` and
  `OAuthTokens.getIssuedTokenType()`.

### Changed

- `PublicDocumentResource.sendToken(documentId, email)` and `sendToken(documentId, recipient, channel)`
  send the required `{"channel": "email", "recipient": "<signer email>"}` body and return the
  `{document, channel, recipient}` data. A channel other than `email` raises `ValidationException`.
  The bodyless `sendToken(documentId)` is removed because the API requires both fields. Migration:
  call `sendToken(documentId, signerEmail)`.
- `SignerResource.create(...)` sends `government_id` in the create request instead of a follow-up
  update, so a signer with a CPF/CNPJ is created in one call. CPF/CNPJ values are sent as given; the
  API accepts formatting and normalizes them, which keeps alphanumeric CNPJs intact.
  `CreateSignerRequest.cpf(...)` and `getCpf()`/`setCpf()` are deprecated aliases of `governmentId`.
  Migration: use `governmentId(...)`.
- `AssignmentResource.resetExpiration(documentId, assignmentId, null)` is documented as removing the
  expiration; it sends `{"expires_at": null}`.

### Security

- Every method that takes a signer access code rejects a null or blank code before sending anything
  and sends only that code, never the API key or bearer token. `FieldResource.validate(...)` and
  `validateMultiple(...)` no longer fall back to the workspace credential when the code is null or
  blank. Migration: call `validateAsWorkspace(...)` or `validateMultipleAsWorkspace(...)` for
  workspace access.

## [1.14.0] - 2026-10-11

### Added
- Published to Maven Central as `com.assinafy:assinafy-sdk`. Installing no longer needs a repository entry
  or a GitHub token; GitHub Packages keeps receiving the same versions.

## [1.13.0] - 2026-10-07

### Added

- Webhook endpoints: an account has 1 endpoint, or up to 3 on paid plans. `WebhookResource` gains `listEndpoints`, `createEndpoint`, `getEndpoint`, `updateEndpoint`, `deleteEndpoint`, `getEndpointSecret` and `rotateEndpointSecret`, with the `WebhookEndpoint` model and the `WebhookEndpointRequest` builder. `createEndpoint` applies the same default events as `register` when none are given; `updateEndpoint` sends only the fields that are set.
- `WebhookSignature.verify(...)` checks signed deliveries (Standard Webhooks HMAC-SHA256 over `{webhook-id}.{webhook-timestamp}.{body}`) using the JDK alone, in constant time, with a 5-minute replay window.
- Two-factor login: `AuthSession.getMfaToken()` carries the challenge `login` returns for users with a confirmed method, and `AuthenticationResource.verifyMfa(mfaToken, code)` completes it. The default transport sends `verifyMfa` without workspace credentials.
- Two-factor management on `UserResource`: `listMfaMethods`, `startTotpEnrollment`, `confirmTotpEnrollment`, `regenerateRecoveryCodes` and `removeMfaMethod`, with the `MfaStatus`, `MfaMethod` and `TotpEnrollment` models.
- `WebhookDispatch.getEndpointId()` identifies the endpoint a delivery was sent to.
- `Signer.getGovernmentId()` returns the signer's CPF/CNPJ from `government_id`.

### Changed

- `register`, `get` and `inactivate` on `WebhookResource` act on the account's oldest webhook endpoint.
- `Signer.getCpf()` remains deprecated; signer responses carry the value as `government_id`. Migration: read `getGovernmentId()`.
- Docs: certificate (A1/A3) signers must confirm their data and accept the terms before `GET /v1/sign` returns the document; one `confirmSignerData` call with `has_accepted_terms: true` satisfies both.

## [1.12.0] - 2026-10-05

### Changed

- Workspace credentials are omitted from public, login, password-reset, OAuth grant and signer-access-code requests by the default transport.
- Assignment and template-document creation and estimates share delivery validation: at most one notification channel, matching Email/WhatsApp verification when a channel is selected. Digital-certificate verification permits either channel; empty notification arrays remain supported. Migration: replace multiple or incompatible channels with a compatible single channel.
- Document names and decline reasons enforce the API's 255 and 2,000 character limits. Creation and expiration reset require an ISO 8601 timestamp with an offset at least one hour ahead. Migration: supply a future timestamp instead of a date-only value.
- OAuth callbacks reject repeated parameters, malformed percent encoding and an issuer that differs from the stored issuer. OAuth URLs reject embedded credentials and fragments.
- An upload response without a document ID raises `AssinafyException`. Migration: handle this malformed server response as an SDK failure instead of a local input-validation error.
- Jackson dependencies use BOM 2.22.3.
- The signing guide explains asynchronous processing, recipient verification, certificate generation, final artifact storage and webhook handling. Certificate endpoints are available in production and sandbox when enabled by the workspace plan.

## [1.11.0] - 2026-09-25

- `DocumentVerification.getAgreementCode()` exposes `agreement_code`, the agreement code printed on the document certificate.
- The transport behind the OAuth token and revocation endpoints sends each request once. OkHttp no longer re-sends it on its own — after a connection failure, or when the server answers `408` or `503` with `Retry-After: 0` — because a re-sent refresh replays a refresh token the first attempt may already have retired, which ends the user's whole connection. A dropped token call now raises `NetworkException`, and such a response `ApiException` with its status. `OkHttpApiClient` gains a constructor that takes `allowRetries`.
- `refreshToken` throws `ValidationException` when a successful response carries no new refresh token — missing, blank, or the one sent — instead of returning a token set with nothing safe to store. Migration: handle it like `invalid_grant` and ask the user to reconnect.
- `readAuthorizationCallback` rejects a stored request that has no issuer instead of skipping the `iss` check, and redirect URIs must use `https://` — Assinafy does not accept `http://localhost`. Migration: keep the whole `OAuthAuthorizationRequest` returned by `createAuthorizationUrl`, including `issuer()`.
- Docs: a refresh token is valid for 30 days and every refresh returns a new one with a fresh 30 days, so a connection only expires after 30 days without a refresh. `OAuthTokens.getIdToken()` states that the SDK does not validate the `id_token`.
- Docs: after a refresh, the examples build the connected client from the renewed access token and revoke the most recently saved refresh token. Never re-send a refresh token after a failure that may have reached the server: re-read storage, and if it still holds the token you sent, ask the user to reconnect. Only a DNS failure, a refused connection or a failed TLS handshake is safe to retry.

## [1.10.1] - 2026-09-25

- The SDK's own HTTPS client now requires TLS 1.2 or newer; TLS 1.0 and 1.1 are refused. Clients supplied by the caller are unchanged.

## [1.10.0] - 2026-09-23

`OAuthScope.WEBHOOKS_WRITE` requests permission to configure and deactivate a workspace webhook subscription.

## [1.9.0] - 2026-09-21

Every cost estimate now requires at least one signer. The published contract marks `signers` as
required only for `virtual`, but the API prices per signer in both modes and answers a signer-less
estimate with `400 "Pelo menos um signatários precisa ser informado."` The payload builder dropped
the `signers` key entirely when the list was empty, so a `collect` estimate could never be priced.
`estimateCost` now raises `ValidationException` locally instead of failing upstream.

## [1.8.0] - 2026-09-20

OAuth 2.1 with mandatory PKCE, so an application can act inside a customer's workspace with that
customer's permission instead of their API key. ICP-Brasil A1/A3 certificate signing is now
reachable from the SDK rather than only described in the README.

### Added

- **`AssinafyClient.oauth()` — OAuth 2.1 and OpenID Connect.** `OAuthResource` covers the whole
  connection lifecycle:
  - `createAuthorizationUrl(AuthorizationUrlRequest)` mints an RFC 7636 verifier and its `S256`
    challenge, a `state`, and an OIDC `nonce` when `openid` is requested, and returns the consent
    URL together with the values to keep in the user's session.
  - `readAuthorizationCallback(...)` validates the response on your redirect URI: `state` in
    constant time, then RFC 9207 `iss`, and only then the server's own `error`. Accepts a full
    callback URL, a bare query string, or a parameter map.
  - `exchangeCode(...)` and `refreshToken(...)` call `POST /oauth/token`; `revokeToken(...)` calls
    `POST /oauth/revoke`; `userInfo()` calls `GET /oauth/userinfo`.
  - `protectedResourceMetadata()` and `authorizationServerMetadata(...)` read the RFC 9728 and
    RFC 8414 documents, so endpoint URLs are discovered rather than hardcoded. The
    authorization-server document is rejected when its own `issuer` disagrees with where it was
    fetched from (RFC 8414 `3.3).
  - `createCodeVerifier()` and `codeChallengeFor(String)` are public statics for callers minting
    PKCE themselves.
- **`OAuthScope`**, the nine published permissions, and **`OAuthClient`**, which carries a
  `client_id` with an optional `client_secret` (`OAuthClient.confidential(...)` /
  `OAuthClient.publicClient(...)`). Its `toString()` never discloses the secret.
- **`OAuthException`**, a subtype of `ApiException` exposing the RFC 6749 `getError()` and
  `getErrorDescription()`. Raised for a flat `{error, error_description}` token or revocation body
  and for an `?error=` authorization response, so a declined consent is a typed outcome rather than
  a generic HTTP failure.
- **`OAuthTokens`, `OAuthUserInfo`, `OAuthAuthorizationRequest`, `OAuthProtectedResourceMetadata`,
  and `OAuthAuthorizationServerMetadata`** model the flat, un-enveloped payloads that RFC 6749 `5.1,
  OIDC Core `5.3.2 and RFC 8615 require.
- **`SignerResource.startCertificateSignature(String)` and
  `completeCertificateSignature(String, String)`** drive the two-step Web PKI handshake that
  produces an ICP-Brasil A1/A3 signature. Signers whose verification method is
  `DigitalCertificate` are rejected by the ordinary signing endpoint, so these were the one
  documented flow the SDK could not complete. Both routes are production-only deployed extensions.

### Changed

- **The OAuth token and revocation endpoints are called over a credential-free transport.** They
  authenticate the application through `client_id`/`client_secret`, so the client's own
  `X-Api-Key`/`Authorization` header is no longer attached to them; sending a workspace credential
  to a route with no use for it would leak it.
- **`TemplateResource.get(...)` documents its route accurately.** `GET
  /accounts/{accountId}/templates/{templateId}` is live on production and sandbox but absent from
  the published OpenAPI document, so the Javadoc now says exactly that instead of suggesting the
  route may not exist.
- Build: `maven-compiler-plugin` 3.16.0, `maven-surefire-plugin` and `maven-failsafe-plugin` 3.6.0,
  `maven-deploy-plugin` and `maven-install-plugin` 3.2.0, `actions/setup-java` v6.0.1.
- CI: dropped a `queue` key from the sandbox job's `concurrency` block. GitHub Actions defines only
  `group` and `cancel-in-progress` there, so the key never did anything.

### Removed

- **`WebhookResource.delete()` and `delete(String accountId)`**, deprecated since 1.6.0. `DELETE
  /v1/accounts/{accountId}/webhooks/subscriptions` answers `404` on production, exactly as an
  unrouted path does, so the methods could only ever fail. Migration: call `inactivate()`, which
  stops delivery through the documented `PUT /v1/accounts/{accountId}/webhooks/inactivate`.

## [1.7.0] - 2026-08-27

### Removed

- **`WebhookVerifier`**, `AssinafyClient.webhookVerifier()`, and
  `AssinafyClientOptions.webhookSecret`. Assinafy publishes no webhook signature header, no signing
  scheme, and nowhere on the subscription to register a shared secret, so there is nothing in a
  delivery for a client library to verify. The class implemented a conventional
  HMAC-SHA256-over-raw-body check against a secret the platform never issues, which invited callers
  to treat a `false` result as evidence of forgery when it only ever meant "no secret configured".
  Authenticate deliveries at a trusted network boundary instead, and re-read the affected entity
  through the API before acting on it.

  Migration: deserialize the delivery body into `WebhookPayload` with your own Jackson mapper
  (`FAIL_ON_UNKNOWN_PROPERTIES=false`), then read `getEvent()`, `getSubject()`, and `getObject()`
  directly. `WebhookPayload` is unchanged.

## [1.6.0] - 2026-08-27

Supersedes the unreleased 1.5.2 source; every change below is relative to the published 1.5.1
artifact. One Java type now models each API resource, signer/assignment placement rules are
single-sourced, request fields the API never accepted are gone, and the release pipeline publishes
signed build provenance.

### Removed

- **`DocumentListItem`, `DocumentUploadResponse`, and `DocumentDetails` are replaced by a single
  `Document`.** The API returns one document schema from upload, list, search, get, rename, and
  create-from-template, so the SDK now returns one type from all of them. `Document` carries the
  union of the previous three field sets; a field a given response does not populate is `null`.
  Migration: replace all three type names with `Document`. `Document.getAssignment()` is typed
  `Assignment` everywhere, so `DocumentUploadResponse.getAssignmentDetails()` is gone — call
  `getAssignment()`.
- **`WorkspaceListItem` is replaced by `Workspace`; `TemplateListItem` is replaced by `Template`.**
  Each pair carried identical fields. `workspaces().list()` now returns `PaginatedResult<Workspace>`
  and `templates().list()` returns `PaginatedResult<Template>`.
- **`DocumentResource.confirmSignerData(...)`**, deprecated in 1.5.1, is removed. Use
  `signers().confirmSignerData(...)`, which returns the server-normalized `Signer`.
- **`CreateSignerRequest.metadata` and `UploadAndRequestSignaturesRequest.SignerEntry.metadata`.**
  Signer creation has no metadata field, so these values were accepted and then dropped. Removing
  them turns a silent no-op into a compile error.
- **`Signer.metadata`.** The signer payload has no metadata field, so the accessor always returned
  `null`.
- **`AssignmentSigner.getNotificationHistoryEntries()` / `setNotificationHistoryEntries(...)`.**
  `getNotificationHistory()` is now typed `List<NotificationHistoryEntry>` directly, so the
  converting accessors have no purpose. Migration: rename `getNotificationHistoryEntries()` to
  `getNotificationHistory()`.

### Changed

- **`signers().create(...)` always issues the create request.** In 1.5.1 it silently returned an
  existing signer when the email matched. Use `signers().findOrCreate(...)` for the reusing
  behavior; it returns an exact case-insensitive email match unchanged.
- **`publicDocuments().getBasicInfo(...)`** returns `Document` instead of `Map<String,Object>`.
- **`users().get()`** accepts both the `{user, accounts}` and the flat user response shapes.
- Statistics field names follow the API: `signature_requests_notification_email`,
  `..._notification_whatsapp`, `..._notification_bypass`, `..._verification_email`,
  `..._verification_whatsapp`, `..._verification_bypass`, and
  `..._verification_digital_certificate`, plus `signature_requests_viewed`. The former
  `getSignatureRequestsEmail()` and `getSignatureRequestsWhatsapp()` remain as deprecated aliases.
- A supplied `CreateSignerRequest.cpf` is persisted through the signer `government_id` update after
  creation; if that update fails, the new signer is deleted.
- `uploadAndRequestSignatures(...)` reconciles an indeterminate assignment or signer create response
  before rolling back, and retains resources whose outcome cannot be established rather than
  deleting a request that may already have been dispatched.

### Added

- **`documents().appendTagIds(...)` and `replaceTagIds(...)`** resolve workspace tag IDs before
  changing a document. `appendTags(...)` and `replaceTags(...)` continue to take tag names.
- **`signers().findOrCreate(...)`** — reuse-by-email creation, split out of `create`.
- **`authentication().changePasswordResult(...)`, `requestPasswordResetResult(...)`, and
  `resetPasswordResult(...)`** return the response payload; the `void` forms remain.
- `AssignmentMethod` is the source of the accepted `method` vocabulary, so the enum and the
  validation cannot drift apart.

### Fixed

- Signer-facing assignment calls (`sign`, `decline`, `getForSigner`) build the `signer-access-code`
  query through the same helper as every other signer route, so encoding is identical everywhere.
- Assignment and template signer placement share one implementation of the delivery-method
  vocabulary and the signing-order rules (all-or-nothing steps, contiguous from 1, a
  `DigitalCertificate` signer alone in its step), removing two divergent copies.

### Build and documentation

- Releases publish to GitHub Packages with `actions/attest-build-provenance` and create a GitHub
  release carrying the jars, so every published artifact has verifiable provenance.
- The release job runs only after the verification job succeeds; pull-request runs supersede each
  other while pushes, tags, and the scheduled sandbox run always finish.
- `README.md` is reorganized as a single read-through guide, and `docs/API_REFERENCE.md` documents
  every operation with its full request and response payload.

## [1.5.1] - 2026-08-20

### Build and documentation

- Tagged releases publish the jar, sources, and Javadoc to GitHub Packages. `README.md` documents
  the `~/.m2/settings.xml` credentials and the repository entry consumers need.
- The release job verifies that the pushed tag matches the project version before deploying.

## [1.5.0] - 2026-07-18

Fixes three non-functional signer/public endpoints, fills the remaining documented endpoint gaps,
and adds request/response payload documentation.

### Fixed

- **`SignerResource.acceptTerms`** put the access code in the JSON body and PUT to a bare path, so
  the endpoint (which authenticates via the `signer-access-code` **query** parameter) rejected the
  call with 400 "access-code parameter missing". It now sends the code as the query parameter with
  no body. Return type changed from `Signer` to `void` (the 200 response carries no `data`).
- **`SignerResource.verifyEmail`** likewise put the access code in the body. It now sends
  `signer-access-code` as the query parameter and only `verification-code` in the body.
- **`PublicDocumentResource.sendToken`** sent `{recipient, channel}`; the documented body is a
  single `email` field. New signature `sendToken(documentId, email)`; the old
  `sendToken(documentId, recipient, channel)` is retained as `@Deprecated` (delegates, channel
  ignored).
- **`SignerResource.create`** duplicate-email recovery only caught HTTP 409, but the live API
  returns **400** for a duplicate email. The fallback now re-queries by email on any 4xx and
  returns the existing signer, keeping `create()` idempotent.
- **`DocumentResource.download(id, artifact)`** now URL-encodes the artifact name (consistent with
  the signer-scoped download).
- `FieldResource.validate`/`validateMultiple` now reuse the shared `withAccessCode` helper.

### Added

- **`DocumentResource.rename(documentId, name)`** — `PATCH /documents/{id}` (rename).
- **`DocumentResource.search(ListParams)`** — `GET /accounts/{id}/documents/search` (lightweight
  compact search).
- **`SignerResource.searchDocuments(signerId, accessCode, search)`** —
  `GET /signers/{signerId}/documents/search`.
- **`AssignmentResource.list(ListParams)`** — `GET /assignments`. Documented caveat: the endpoint
  resolves the account from an interactive session and is **not** available to API-key clients
  (returns 400 "account context required"); use with a session/Bearer token.
- **`WorkspaceResource.getTheme` / `downloadLogo` / `uploadLogo` / `deleteLogo`** — the Accounts
  `theme` and `logo` operations, plus a new **`AccountTheme`** model.
- **`WorkspaceResource.delete(accountId, force)`** — sends the documented `{"force": true}` body to
  cancel a blocking paid subscription and delete immediately.
- **`SignerResource.uploadSignature(code, type, image, reuse)`** — the documented `reuse` query
  parameter (sets `is_signature_reusable`); `type` is now optional per the docs.
- **`notification_sender_type`** on `CreateWorkspaceRequest`/`UpdateWorkspaceRequest` and the
  `Workspace` model (plus `roles`, `is_delete_allowed`); **`is_signature_reusable`** on `Signer`.
- Transport: `patch`, `delete(path, body)` and `postFile` (single-file multipart) on
  `ApiHttpClient`/`OkHttpApiClient`.

### Changed

- **`SignerResource.confirmSignerData`** now returns the server-normalised `Signer` (was `void`);
  its Javadoc lists the documented body fields (`full_name`, `email`, `government_id`).
- **`PublicDocumentResource.getBasicInfo`** now returns the typed `DocumentDetails` (was
  `Map<String,Object>`) — the payload is the same document shape as `documents().details()`.
- `AssinafyClient.uploadAndRequestSignatures`, `WebhookResource.register`, the `AssignmentResource`
  and `FieldResource` CRUD methods, and the new methods above all gained Javadoc conveying their
  route, defaults and request/response contract.

### Behavior that intentionally differs from the written docs

Live behavior is authoritative in these places; the SDK follows it:

- **Document tag attach/replace take tag _names_ (auto-created), not IDs.** The API reference labels
  the `tags` array "Tag IDs", but attaching by name links the existing tag while an ID string
  creates a tag named after the ID. `appendTags`/`replaceTags` correctly send names; Javadoc now
  notes the discrepancy.
- **Field create/update accept more than the docs list:** `is_active` is honored on create, and
  `type`/`is_required` are mutable on update. The DTO fields were kept.
- **Assignment cost estimation requires at least one signer** (server-side) even for `collect`.
- **Deleting a tag still attached to a document returns 409** unless `force=true` — the Javadoc
  claim is accurate.

### Build and documentation

- Bumped `actions/checkout` to `v7` (`setup-java@v5`, `upload-artifact@v7` already current); build
  targets Java 25 (current LTS).
- README: corrected the changed method examples, documented the new endpoints, and added a
  **Request / Response Payloads** section with real wire shapes for the core operations.

## [1.4.1] - 2026-06-05

A non-breaking release focused on correctness and robustness.

### Fixed

- **Binary downloads no longer return the error body as file bytes.**
  `OkHttpApiClient.getBinary` ignored the HTTP status, so a 4xx/5xx (e.g.
  downloading the `certificated` artifact of an unsigned document, or a missing
  document) handed the JSON error envelope back as if it were the PDF/JPEG. It now
  throws `ApiException` (with the server message) on any non-2xx, so
  `documents().download/thumbnail/downloadPage` and
  `signers().downloadSignature/downloadDocument` fail loudly instead of producing a
  corrupt file.
- **`ResponseHandler.handleVoid`** now also honors an in-body error envelope
  (`{status,…}`) on an HTTP 200, consistent with the typed/list/map handlers.
- **`WebhookVerifier.verify(String, String)`** returns `false` (fail-closed) on a
  `null` payload instead of throwing a `NullPointerException`.
- **`BaseResource.serialise`** failures now throw `AssinafyException` instead of a
  raw `RuntimeException`, so every SDK error is catchable as `AssinafyException`.

### Added

- **`AuthenticationException`** (401/403) and **`RateLimitException`** (429),
  subtypes of `ApiException` — `ApiException.fromResponse` returns the most specific
  type so callers can react to auth/rate-limit without switching on the status code.
  Existing `catch (ApiException)` handlers are unaffected.
- **`DocumentArtifacts.thumbnail`** — the inline thumbnail URL the API returns on
  every document (previously silently dropped); reachable via
  `getArtifacts().getThumbnail()` with no extra round-trip.
- **`RenameTagRequest.builder().clearColor()`** — sends an explicit `"color": null`
  so a tag's colour can be cleared (the documented tri-state); a plain builder still
  leaves the colour unchanged.
- **`WebhookPayload.getPayloadRaw()`** — the raw payload exactly as delivered
  (object, array, or null).
- `WebhookDispatch.resource` field.

### Changed / hardened

- The response `ObjectMapper` now enables `ACCEPT_EMPTY_STRING_AS_NULL_OBJECT`, so a
  typed-object field returned as `""` (e.g. an activity `origin`) coerces to `null`
  rather than failing the whole parse.
- **`WebhookPayload.payload`** is now stored untyped internally so an empty-array
  payload (`[]`, delivered by some event types) no longer breaks `extractEvent`.
  `getPayload()` still returns `Map<String,Object>` (object-shaped, else `null`) —
  no source change for callers.
- `WebhookVerifier` Javadoc and the README webhook section now state plainly that the
  platform does not document a signature scheme, and that `verify() == false` does
  not by itself indicate forgery.
- `FieldResource.create` validates the documented-required `type`/`name` client-side
  (consistent with `TagResource`/`WebhookResource`/`SignerResource`).

### Documentation

- Fixed two non-compiling README examples (`ResendEmailResponse` →
  `ResendNotificationResponse`; `new CreateDocumentFromTemplateRequest(...)` → the
  builder form) and documented previously-undocumented methods (`activities`,
  `verify`, `isFullySigned`, `getSigningProgress`, `waitUntilReady`, `downloadPage`,
  `estimateCostFromTemplate`, `estimateResendCost`).
- Added Javadoc to the public `DocumentResource` methods; deprecated the
  never-populated `DocumentDetails.download_url`/`download_final_url` (use
  `getArtifacts()`); documented that signer `cpf`/`metadata` are sent but not
  persisted/returned by the current API.

## [1.4.0] - 2026-05-27

Adds the missing Tag and document-tag surfaces and API-key management, fixes
several response-parsing bugs, and tightens model conformance.

This release contains source-breaking changes (corrected public types). See
**Changed** below for migration notes.

### Added

- **`TagResource`** (`client.tags()`): `list`, `create`, `rename`, `delete`
  (with a `force` overload) for workspace tags — `GET/POST /accounts/{id}/tags`,
  `PUT/DELETE /accounts/{id}/tags/{tagId}`. New `Tag` model and `CreateTagRequest`
  / `RenameTagRequest`.
- **Document tags** on `DocumentResource`: `listTags`, `replaceTags`,
  `appendTags`, `detachTag` — `GET/PUT/POST /accounts/{id}/documents/{docId}/tags`
  and `DELETE .../tags/{tagId}`.
- **`ApiKeyResource`** (`client.apiKeys()`): `get` (masked), `create(password)`
  (full key, one-time), `delete` — `/users/api-keys`. New `ApiKey` model.
- **`AssignmentResource`** signer-flow endpoints: `getForSigner(accessCode)`
  (`GET /sign`) and `sign(documentId, assignmentId, accessCode, items)`
  (`POST /documents/{id}/assignments/{id}`).
- **`SignerResource.confirmSignerData(documentId, accessCode, data)`** — the
  signer self-service confirm-data endpoint, now properly URL-encoded.
- **`ListParams`** typed filters: `status`, `method`, `tags`, `includeInactive`,
  `includeStandard` (previously only reachable via the untyped `extra()` map).
- **`SignerReference.step` / `TemplateSigner.step`** for sequential signing order.
- **`CreateDocumentFromTemplateRequest.tags`** (auto-creates tags by name).
- New models: `Tag`, `ApiKey`, `SigningUrl`, `AssignmentSigner`, `AssignmentItem`,
  `ActivityOrigin`, `TemplatePage`, `TemplateFieldPlacement`,
  `ResendNotificationResponse`.
- Richer model fields: `DocumentDetails`
  (`template_id`, `tags`, `declined_by`, typed `pages`), `DocumentListItem`
  (`artifacts`, `signing_url`, `pages`, `tags`, `decline_reason`, `declined_by`),
  `Template`/`TemplateListItem` (`document_name`, `message`, `pages`, `roles`,
  `tags`, `default_document_tags`), `TemplateRole` (`assignment_type`,
  `created_at`, `updated_at`), `Assignment` (`resource`).
- `AssinafyClientOptions.SANDBOX_BASE_URL` constant.

### Changed (breaking)

- **`Assignment.signingUrls`** is now `List<SigningUrl>` (was `Map<String,String>`).
  The API returns an array of `{signer_id, url}` objects; the old type silently
  parsed to `null` and could throw on assignment responses.
- **`Assignment.signers`** is now `List<AssignmentSigner>` (was `List<Signer>`),
  exposing `verification_method`, `notification_methods`, `step`, `notified`,
  `completed` and `notification_history`. `Assignment.items` is now
  `List<AssignmentItem>`. The legacy `expiration` field was removed (use
  `expiresAt`).
- **`SignerResource.acceptTerms`** now returns `Signer` (was `Map<String,Object>`).
- **`FieldResource.validate`** returns `FieldValidationResult`; `validateMultiple`
  returns `List<FieldValidationResult>` (were `Map<String,Object>`). This also
  fixes `validateMultiple` mangling its JSON-array response.
- **`AssignmentResource.getWhatsappNotifications`** returns
  `List<Map<String,Object>>` (was `Map<String,Object>`); the API returns an array.
- **`AssignmentResource.resendNotification`** returns `ResendNotificationResponse`
  (renamed from `ResendEmailResponse`, since it applies to any channel).
- **`DocumentActivity.origin`** is now an `ActivityOrigin` object (`ip`,
  `user-agent`) instead of `String`, matching the live payload (the old `String`
  type would throw at runtime when `origin` was populated); added `payload`.
- **`DocumentUploadResponse.declinedBy`** is now `Object` (was `String`), matching
  the documented `object|null` shape.
- **`WebhookPayload`** now models the documented envelope: added `origin`,
  `subject`, `created_at`; removed the undocumented `type` and `data` fields
  (`getEventData` now returns the `object` entity, falling back to `payload`).
- **`WebhookSubscription`** dropped the phantom `id` and `created_at` fields
  (the API returns only `events`, `is_active`, `url`, `email`, `updated_at`).
- **`WebhookDispatch.createdAt`/`updatedAt`** are now `String` (ISO-8601) per the
  documented Dispatch object (were `Long`).

### Fixed

- **`SignerResource.create`** no longer requires an email: `email` is optional per
  the API, so WhatsApp-only signers can now be created. `full_name` is required
  (matches the documented contract). The email-based dedupe pre-check is skipped
  when no email is supplied.
- **`AssignmentResource.resetExpiration(..., null)`** no longer throws
  `NullPointerException`; passing `null` correctly clears the expiration.
- **`confirmSignerData`** now URL-encodes the `signer-access-code` query parameter
  (it previously appended it raw).
- **`decline` / `declineMultiple`** now require a non-blank `decline_reason`
  (documented as required) instead of silently omitting it.

### Deprecated

- **`DocumentResource.confirmSignerData`** — moved to
  `SignerResource.confirmSignerData` (signer self-service). The old method remains
  (now correctly encoded) but is deprecated.
- **`WebhookResource.delete`** — the `DELETE /accounts/{id}/webhooks/subscriptions`
  route is not served by the live API (returns 404). Use `inactivate()` to stop
  delivery.

### Notes

- The documented user-account/auth surface is intentionally limited to API-key
  management (`client.apiKeys()`). Login, social login, and password
  change/reset are web-app concerns and are out of scope for this server SDK.
- `TemplateResource.get(id)` is retained but the single-template GET path is not
  separately specified in the docs; verify availability before relying on it.

## [1.3.0] - 2026-05-11

Fixes a pagination bug, removes a broken endpoint, and adds the missing
Field Definition, Public Document, signer-self-service, and assignment
decline / WhatsApp-notification endpoints.

### Added

- **`FieldResource`** (`client.fields()`):
  - `create` / `list` / `get` / `update` / `delete` for field definitions.
  - `validate` and `validateMultiple` (with optional `signer-access-code`).
  - `listTypes` (`GET /field-types`).
- **`PublicDocumentResource`** (`client.publicDocuments()`):
  - `getBasicInfo` (`GET /public/documents/{id}`).
  - `sendToken` (`PUT /public/documents/{id}/send-token`).
- **`SignerResource` self-service additions**:
  - `getCurrentDocument`, `listDocuments`, `downloadDocument` (signer-scoped).
  - `signMultiple`, `declineMultiple` (bulk signer actions).
- **`AssignmentResource`**:
  - `decline(documentId, assignmentId, signerAccessCode, reason)` — signer-side
    reject (`PUT /documents/{id}/assignments/{id}/reject`).
  - `getWhatsappNotifications(documentId, assignmentId)` — delivery state.
- **`Signer` model**: `has_signature` and `has_initial` fields.
- New models: `FieldDefinition`, `FieldType`, `FieldValidationResult`.
- New request types: `CreateFieldRequest`, `UpdateFieldRequest`.
- `OkHttpApiClient.postSignature` now auto-detects PNG vs JPEG from the byte
  prefix and sets the correct `Content-Type`.

### Changed

- **`ListParams.toQueryParams`** now emits `per-page` (hyphen) instead of
  `per_page` (underscore). The Assinafy API silently ignored the underscore
  form, so all paginated calls were previously returning the default page size
  regardless of the configured `perPage`.
- Signer self-service endpoints (`getSelf`, `uploadSignature`,
  `downloadSignature`) now URL-encode the `signer-access-code` and `type`
  query parameters.

### Removed

- **`AssignmentResource.cancel(...)`** — the previous implementation called
  `/accounts/{id}/signature-requests/{docId}/cancel`, which is not a real
  endpoint (returns 404). The API does not document a sender-side cancel; use
  `DocumentResource.delete` or let the assignment expire.

### Fixed

- Stray indented closing braces in `AssignmentResource`, `WebhookResource`,
  and `WorkspaceResource`.
- Removed unused `ResponseHandler` imports across resources.
- `TemplateResource.list` now passes an empty map (not `null`) for query
  parameters when none are supplied, matching peer resources.

## [1.2.0] - 2026-05-06

Initial Java release of the SDK.

### Added

- `AssinafyClient` with builder-style `AssinafyClientOptions`.
- Resources: `DocumentResource`, `SignerResource`, `WorkspaceResource`,
  `AssignmentResource`, `WebhookResource`, `TemplateResource`.
- High-level `uploadAndRequestSignatures` helper.
- `WebhookVerifier` for HMAC-SHA256 signature verification.
- Typed exceptions: `AssinafyException`, `ApiException`, `ValidationException`,
  `NetworkException`.
- `cpf` field on signer create/update payloads with automatic non-digit
  stripping.
- `PaginatedResult<T>` with parsed `X-Pagination-*` header meta.
