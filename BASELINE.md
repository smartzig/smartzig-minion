# Smartzig Minion — Baseline do Projeto

**Projeto base** para replicação. Documento de decisões técnicas e convenções. **Java 21** + **Spring Boot 3.5.x**.

---

## Stack e versões

| Item | Decisão |
|------|--------|
| **Java** | 21 (LTS) |
| **Spring Boot** | 3.5.x (mais inovadora e estável na linha 3.x) |
| **Base package** | `com.smartzig.minion` |
| **Lombok** | Não usar |
| **Injeção** | Constructor injection |

---

## Estrutura de pacotes

- `activity` — módulo Activity: launch (orquestrador), interaction (resolver de resposta)
- `config` — configurações (Slack, WebClient, Async, activities JSON)
- `controllers` — REST *Controller
- `domain` — entidades e value objects (ex.: Activity, ChannelAndTs)
- `exceptions` — *Exception + global exception handler
- `helpers` — utilitários (ex.: montagem de blocos Slack)
- `messaging` — módulo Messaging: api (gateway, DTOs, resolver), impl (gateway Slack)
- `persistence` — entidades JPA
- `repository` — *Repository (Spring Data JPA) e fontes de dados (ex.: ActivityDefinitionSource)
- `repository.impl` — *RepositoryImpl somente quando houver método customizado
- `rest` — clientes HTTP externos (SlackClient)
- `scheduling` — jobs agendados
- `services` — interfaces *Service
- `services.impl` — *ServiceImpl
- `vo` — *RequestVo / *ResponseVo (objetos de API; sem sufixo DTO)

---

## Convenções de nome

- Controller: *Controller
- Service: *Service + *ServiceImpl
- Repository: *Repository (+ *RepositoryCustom + *RepositoryImpl só se custom)
- Converter: *Converter
- VO: *RequestVo, *ResponseVo
- Exception: *Exception
- Validator: *Validator (ConstraintValidator)

---

## VOs e imutabilidade

- **Records** para RequestVo/ResponseVo imutáveis.
- Entidades e objetos mutáveis: classes normais.

---

## Exceções e erro global

- Global exception handler (`@ControllerAdvice`).
- Resposta de erro padronizada com **código de negócio** (`code`) além de `message`; opcional: `path`, `timestamp`.
- Regras de negócio já previstas no desenho do handler.

---

## Validação

- Por enquanto: apenas Bean Validation padrão (**@NotNull**, etc.).
- Validadores customizados e anotações do projeto quando surgir necessidade.

---

## MDC / logging

- **Apenas** `X-Request-Trace-Id` no MDC.
- Não incluir Authorization no MDC.
- Não incluir X-Country por hora.

---

## Audit e soft delete

- Campos de auditoria quando aplicável: `createdAt`, `updatedAt`, `deletedAt`, **createdBy**, **updatedBy** (userId).
- Soft delete: uso de `deletedAt` (ou equivalente) com filtro para não retornar deletados.

---

## OpenAPI / Swagger

- Anotações preparadas desde o início.
- Testes da documentação apenas no **fim da entrega** do projeto.
- SpringDoc: dependência e versão compatível com Spring Boot 3.5.x (ex.: springdoc-openapi-starter-webmvc-ui 2.8.x).

---

## New Relic

- Projeto preparado (sem conflitos com agent).
- Placeholder ou comentário no projeto indicando “New Relic ready”; integração real quando necessário.

---

## Resumo de escolhas fechadas

1. Java 21  
2. Spring Boot 3.5.x  
3. Package: `com.smartzig.minion`  
4. Records para VOs imutáveis  
5. Repository impl só com método customizado  
6. VO suficiente; nome do objeto basta (sem DTO)  
7. Resposta de erro com `code` de negócio  
8. Validação: só @NotNull por momento  
9. MDC: só X-Request-Trace-Id (sem Authorization, sem X-Country)  
10. Audit com userId (createdBy/updatedBy)  
11. OpenAPI anotações preparadas; testar no fim  
12. New Relic: preparado + placeholder  

---

*Última atualização: baseline consolidado conforme decisões do time.*
