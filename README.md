# SDK Java da Assinafy

*Português · [Read in English](README.en.md)*

Cliente Java para as 171 operações de integração da [API Assinafy](https://api.assinafy.com.br/v1/docs).
Use chave de API ou OAuth 2.1. Gerencie senhas e chaves no app Assinafy.
A [referência](docs/API_REFERENCE.md) detalha rotas, campos, respostas e erros.

## Requisitos e instalação

- JDK 25 LTS (`>=25,<26`) e TLS 1.2 ou superior.
- Maven 3.10.3 via Maven Wrapper para compilar o projeto.
- OkHttp e Jackson como dependências de runtime.
```xml
<dependency>
  <groupId>com.assinafy</groupId>
  <artifactId>assinafy-sdk</artifactId>
  <version>2.16.0</version>
</dependency>
```

Gradle: `implementation("com.assinafy:assinafy-sdk:2.16.0")`.

## Fluxo completo de assinatura

Use uma chave de API para agir no próprio workspace. Guarde credenciais em variáveis de ambiente e
compartilhe uma única instância de `AssinafyClient` na aplicação.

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
        .fileData(Files.readAllBytes(Path.of("contrato.pdf")))
        .fileName("contrato.pdf")
        .signers(List.of(UploadAndRequestSignaturesRequest.SignerEntry.builder()
                .name("Pessoa Exemplo")
                .email("signer@example.invalid")
                .build()))
        .message("Por favor, assine o documento")
        .expiresAt(OffsetDateTime.now().plusDays(7).toString())
        .build()
);

String documentId = result.getDocument().getId();
String assignmentId = result.getAssignment().getId();
// Depois do webhook de certificação:
var finalDocument = client.documents().details(documentId);
if ("certificated".equals(finalDocument.getStatus())) {
    Files.write(Path.of("contrato-assinado.pdf"), client.documents().download(documentId));
    Files.write(Path.of("certificado.pdf"),
        client.documents().download(documentId, "certificate-page"));
}
```

O helper valida antes do upload, envia o PDF, espera os metadados, reutiliza ou cria signatários e
cria uma atribuição `virtual`. Em falha posterior, tenta remover apenas recursos cuja criação foi
confirmada. `delete(documentId, true)` protege documentos já atribuídos. Em `collect` direto, os campos podem definir os signatários. Estimativas e agendamentos exigem a lista explícita.
Em [campos de escolha](docs/API_REFERENCE.md#59-create-field), envie o rótulo exato. Em `checkbox`, use um booleano JSON.

1. Salve os IDs. Para estimar antes do envio, faça o upload separado e use `assignments().estimateCostTyped(...)`.
2. Trate o processamento inicial (`metadata_ready`) e a certificação final (`certificated`) como fases distintas.
3. Consuma webhooks de forma idempotente e espere `certificated` antes de baixar artefatos finais.
4. Guarde os arquivos finais. Para baixar o PAdES de um link recebido, use `signers().downloadCertifiedCopy(token, true)`.

Use prazos ISO 8601 pelo menos uma hora à frente. Datas terminam às 23:59 UTC. Sem fuso, vale UTC. Com fuso, vale o indicado.
O plano gratuito limita o número de signatários a três (`403 FreePlanSignerLimit`) e e-mails por dia (`429 FreePlanEmailLimit`). Respeite `getRetryAfter()`.

Uploads aceitam PDF, DOC, DOCX e ODT; a API converte Word/OpenDocument para PDF.
Para filas acima de 30 segundos, use `waitForReady(false)` com webhooks ou `documents().waitUntilReady(id, maxWaitMs, pollIntervalMs)`.

Em planos pagos, use `approvers(List.of(new ApproverReference(id, "Email")))` na atribuição ou no fluxo de upload.
Inclua os aprovadores na estimativa. Todos precisam aprovar antes das assinaturas.
Use `allowHandoff(true)` na atribuição ou no envelope para permitir uma transferência por signatário elegível.
Use `signers().getWorkflow(code)` após a verificação. Só chame `approve` ou `handoff` por decisão do participante.
Veja [aprovação, transferência e substituição pelo remetente](docs/API_REFERENCE.md#approvals-handoff-and-signer-replacement).

## Verificação e notificações
Passe IDs de signatários do workspace a `copyReceivers(...)` para enviar cópias certificadas.

| Verificação | Requisito | Notificação |
|---|---|---|
| `Email` | E-mail válido | `Email` |
| `Whatsapp` | Número E.164, por exemplo `+15555550123` | `Whatsapp` |
| `DigitalCertificate` | Recurso habilitado, CPF/CNPJ e atribuição `virtual` | `Email` ou `Whatsapp` |
| `IdDocumentFaceMatchBasic` | Recurso habilitado, CPF e consentimento biométrico explícito | `Email` ou `Whatsapp` |
| `Bypass` | Recurso `VerificationBypass`; assina sem código de verificação | `Email`, `Whatsapp` ou `Bypass` (sem convite) |

Cada signatário aceita no máximo um canal. `step` define ordem contígua a partir de 1; signatários
no mesmo passo assinam em paralelo. Uma lista vazia ou omitida permite a seleção automática do canal.
`requireScrollToEnd(true)` exige rolagem até o fim. `requireSignatureImage(true)` exige uma imagem de
assinatura salva no modo virtual, exceto com certificado digital. Consulte as [regras de assinatura](docs/API_REFERENCE.md#signing-behavior) para páginas próprias e o erro `SignatureMissing`. Em planos pagos, `hideSigners(true)` oculta os signatários uns dos outros e `hideSignerCount(true)` oculta também quantos são.

Biometria exige consentimento antes de `startIdentityVerification(accessCode, true)`. Não registre,
armazene no navegador nem altere o fragmento da URL de captura. Evidências existem somente durante
a revisão e não devem ser armazenadas em cache.

Assinatura ICP-Brasil A1/A3 usa `startCertificateSignature` e `completeCertificateSignature` com Web
PKI. Um certificado por passo; o endpoint comum de assinatura não conclui esse método. Confirme o
status `certificated` antes do download. Os fluxos completos e payloads estão na
[referência](docs/API_REFERENCE.md#deployed-extensions).

## Envelopes e assinatura incorporada

`envelopes().create(...)` envia até 20 documentos processados aos mesmos signatários; cada documento
mantém assinatura, status e artefatos próprios. Estime com `envelopes().estimateCost(...)`, use
`maxTotalCredits` para limitar a cobrança e persista uma chave de idempotência para a criação.
Salve a chave antes de chamar `assignments().create(documentId, request, key)`. Se perder a resposta, repita com o mesmo documento e a mesma chave para evitar novo convite ou cobrança.
Com OAuth, peça `documents:read` e `documents:write`. Só repita um upload com a mesma chave do primeiro envio.
Documentos de template, uploads, signatários, campos, tags, equipes e workspaces aceitam suas próprias [chaves de criação](docs/API_REFERENCE.md#creation-keys).

Para iframe, registre a origem com `embed().addOrigin(...)`, selecione `embedded(true)` no signatário
Email, Whatsapp ou Bypass e crie uma sessão com `embed().createSession(documentId, assignmentId, signerId)`.
Entregue a URL somente ao frontend autorizado; ela expira e só pode ser trocada uma vez pela página
Assinafy. Não registre a URL ou o código de acesso. Biometria e certificados usam o fluxo hospedado.
`documents().cancel(documentId)` cancela um documento pendente e o mantém com arquivos e histórico.
As [operações completas](docs/API_REFERENCE.md#api-operations) incluem reenvio,
download ZIP, preferências push, política de notificações e saldo do workspace.

## Envios agendados e acompanhamento

`scheduledSends().createAssignment(documentId, request, sendAt)` e
`createEnvelope(request, sendAt)` recebem um `java.time.Instant` entre uma hora e 90 dias no futuro.
A expiração deve ficar pelo menos duas horas depois. O mesmo recurso lista, cancela e envia agora;
OAuth exige `documents:write`, inclusive para listar. Confira o resultado de uma falha incerta antes de repetir.
Novos agendamentos exigem plano pago ativo ou contrato. Sem cota diária de e-mails, um envio já agendado fica `pending` com `getNextAttemptAt()`.

Use `documents().listWatchers(...)` / `setWatchers(...)` para até dez contatos com e-mail (somente com chave de API).
Ative `SignerEmailFailed` nas preferências de e-mail ou na política do workspace para receber avisos de falha na entrega dos convites.
`assignments().notificationHistory(...)` retorna horários de entrega/abertura; abertura não comprova leitura.
Use `signAs("Witness")` em atribuições, papéis de template ou signatários de envelope. Para assinar em
duas capacidades na mesma atribuição, repita o ID com capacidades distintas e opções iguais, inclusive na estimativa.
Consulte `assignments().signerCapacities(...)`. Estime lembretes com `envelopes().estimateResendCost(...)`.
[Filtre documentos do signatário](docs/API_REFERENCE.md#101-search-signers-documents) com `signers().searchDocumentsWithFiltersAsWorkspace(signerId, params)`.
Use `.reminder("daily")` ou `.reminder("weekly")` ao criar uma solicitação ou envelope.
[`signers().stopReminders(accessCode)`](docs/API_REFERENCE.md#scheduling-watchers-and-delivery-tracking) interrompe apenas lembretes automáticos. Lembretes manuais e avisos de prazo continuam.

## OAuth 2.1 para aplicativos de marketplace

Use Authorization Code + PKCE com redirect HTTPS. `oauth().createAuthorizationUrl(...)` devolve
URL, `state`, verificador PKCE, emissor e `nonce`; mantenha o objeto inteiro no servidor. No callback,
`readAuthorizationCallback(...)` valida parâmetros e devolve o código para `exchangeCode(...)`.

Tokens de acesso duram uma hora. Cada refresh gira o refresh token e inicia novos 30 dias: serialize
refreshes por conexão e salve o novo conjunto atomicamente. Nunca reenvie um refresh cujo resultado
é incerto; peça reconexão. Revogue o token mais recente e nunca registre tokens, PKCE, `state`,
`nonce`, URLs de consentimento ou URLs de assinatura. `offline_access` não volta em `scope`.

## Webhooks

Crie endpoints com URL HTTPS pública. Há um por conta e até três em planos pagos. Ative
`signing_enabled` e salve imediatamente o `WebhookEndpoint.getSecret()` retornado na criação ou ao
habilitar assinatura. OAuth não lê o segredo, mas pode girá-lo com `webhooks:write`; a rotação invalida
o anterior imediatamente por padrão. `rotateEndpointSecret(id, true)` mantém o anterior por
24 horas; armazene o novo segredo e respeite `previous_secret_expires_at`.

```java
byte[] rawBody = requestBodyBytes;
if (!com.assinafy.sdk.util.WebhookSignature.verify(secret, requestHeaders, rawBody)) {
    throw new SecurityException("Assinatura de webhook inválida");
}
```

Verifique o corpo bruto antes de desserializar, deduplique por `webhook-id`, confirme `account_id` e
processe assincronamente. Responda 2xx rápido: a API faz até seis tentativas, com cerca de dez minutos
entre elas, e pausa o endpoint após dez eventos consecutivos sem entrega.

## Equipes, contratos e idioma

Use `teamId(...)` no fluxo de upload ou na criação por template para restringir o acesso desde o início.
`teams()` gerencia membros e move documentos ou envelopes. Os escopos OAuth são `teams:read` e `teams:write`.
`teams().moveTemplate(id, teamId)` exige `templates:write` no OAuth. Documentos futuros herdam a equipe.
O proprietário pode exigir MFA no login com `UpdateWorkspaceRequest.builder().requireMfa(true)`.
Use a chave de API do proprietário para gerenciar o alcance das credenciais e usar `workspaces().getIdentity(accountId)`.
Use `contracts().set(...)` para contratos ou aditivos. Envie o último `updated_at` para detectar conflitos.
`signers().setLanguage(code, "en")` salva o idioma do signatário. `acceptLanguage("en")` muda as mensagens da API.
Consulte [requisições e respostas](docs/API_REFERENCE.md#teams-workspace-identity-and-signer-language).

Proprietários podem [gerenciar a retenção](docs/API_REFERENCE.md#document-retention) com `retention()`. Restaure documentos ocultos antes da eliminação, mesmo com o prazo desativado.
Configure os avisos mensais do plano gratuito com `PlanLimitNear` e `PlanLimitReached` em `users().updateNotificationPreferences(...)`.

## Erros

Sucessos retornam o `data` do envelope; OAuth retorna JSON plano e downloads retornam `byte[]`.
Entradas inválidas lançam `ValidationException` antes da rede. Respostas remotas usam
`AuthenticationException`, `RateLimitException`, `ApiException`, `OAuthException` ou
`NetworkException`. `ApiException.getCode()` traz o código da recusa (`DocumentClosed`,
`FreePlanSignerLimit`, `PlanRestricted`...) e `getFieldErrors()` os erros por campo. Consulte a [referência por operação](docs/API_REFERENCE.md) para todos os campos
de requisição/resposta e códigos documentados.

Compile com JDK 25 e `./mvnw clean verify`. Licença: [MIT](LICENSE).
