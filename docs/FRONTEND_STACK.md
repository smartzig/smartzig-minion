# Stack do frontend

Decisão de stack para o frontend (CRUD de atividades, futuras tools e possível evolução para microfrontends).

---

## Stack definida

| Tecnologia | Versão / uso |
|------------|----------------|
| **React** | 19.x (estável) |
| **Build** | Vite 6.x |
| **Linguagem** | TypeScript 5.x |
| **UI / componentes** | **Ant Design** (design system único para todo o site e futuros microfrontends) |
| **Roteamento** | React Router 7.x (ou 6.x) |
| **Dados (API)** | TanStack Query (React Query) 5.x |
| **Formulários** | React Hook Form 7.x + Zod (validação) |

---

## Motivo da escolha

- **Ant Design:** pacote de componentes completo (Table, Form, Layout, Modal, etc.), adequado para várias páginas e tools; serve como base de design system compartilhado se houver microfrontends depois.
- **React 19 + Vite + TS:** stack atual e padrão para novos projetos React.

---

## Integração com o backend

- Frontend em pasta `frontend/` no mesmo repositório.
- Build de produção (`npm run build`) gera `frontend/dist/`; conteúdo copiado para `src/main/resources/static` do Spring Boot.
- Um único JAR serve API (`/api/*`) e SPA (fallback para `index.html`).
- API base para o frontend: mesma origem em produção (ex.: `/api/activities`, `/api/activity-types`).

---

## Padrão a manter

Ao criar ou evoluir o frontend:

- Usar **Ant Design** para todos os componentes de UI (não misturar com Bootstrap ou outra lib de componentes).
- Manter React 19, Vite, TypeScript; TanStack Query para chamadas à API; React Hook Form + Zod para formulários.
- Se no futuro houver microfrontends, usar este stack (e, se fizer sentido, um pacote `packages/ui` que re-exporte/estenda Ant Design) como base compartilhada.
