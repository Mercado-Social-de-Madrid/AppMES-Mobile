# custom-specboot

Harness genérico para Spec-Driven Development (SDD). Clónalo junto a tu workspace, ejecuta `setup.sh` para generar la estructura de symlinks, y personaliza `docs/` y `ai-specs/agents/` para tu stack concreto.

Funciona junto con [OpenSpec](https://github.com/Fission-AI/OpenSpec) para un flujo de desarrollo dirigido por especificaciones.

**¿Qué es SDD?** Spec-Driven Development es un flujo donde el agente trabaja siempre contra artefactos escritos (propuesta, especificación, diseño, tareas) en lugar de instrucciones sueltas en el chat. Cada feature empieza con una spec revisada por el humano y termina con esa spec archivada como fuente de verdad. Los artefactos los genera y mantiene el agente; el humano los revisa y aprueba.

**¿Qué hace OpenSpec?** OpenSpec (desarrollado por Fission-AI) es el motor de workflow: proporciona las skills `/openspec-propose`, `/openspec-apply-change`, `/openspec-archive-change` (y `/openspec-explore`, `/openspec-sync-specs`, `/openspec-update-change`) y el formato estándar de los artefactos. Desde OpenSpec 2.0 solo hay skills: los antiguos comandos `/opsx:*` de la 1.x ya no se generan. **custom-specboot** es el harness que va encima: define el contexto técnico del proyecto, los agentes especializados y las skills del equipo.

→ Para la guía completa del sistema: [GUIA-SDD.md](GUIA-SDD.md)

---

## Estructura

**¿Qué es un symlink?** Un symlink es un acceso directo del sistema de ficheros: apunta a un fichero o directorio real en otro lugar, sin duplicar contenido. Se usan para que Claude Code, Cursor y el CLI de OpenSpec encuentren los artefactos en las rutas que esperan. La fuente real de todo está en `custom-specboot/`; los symlinks en el workspace (`CLAUDE.md`, `AGENTS.md`, `openspec/`, `.claude/agents`, `.claude/skills/*`) son solo punteros a ella.

```
custom-specboot/                     ← este repo [genérico — personalizable]
├── CLAUDE.md                        ← punto de entrada del agente [editable]
│                                      (referenciado desde [workspace]/CLAUDE.md → symlink)
├── AGENTS.md                        ← punto de entrada para OpenCode, Codex y agentes genéricos
│                                      (referenciado desde [workspace]/AGENTS.md → symlink)
├── GEMINI.md                        ← punto de entrada para Gemini
├── codex.md                         ← punto de entrada para GitHub Copilot
├── docs/                            ← estándares técnicos [editable — personalizar]
│   ├── base-standards.md            ← principios core (leer siempre)
│   ├── backend-standards.md         ← [rellenar con tu stack backend]
│   ├── frontend-standards.md        ← [rellenar con tu stack frontend]
│   ├── data-model.md                ← [rellenar con tu modelo de datos]
│   ├── knowledge-format.md          ← convención OKF (para repos/bundles de conocimiento)
│   ├── spreadsheet-format.md        ← convención de hojas de cálculo (entregables .xlsx)
│   └── openspec-tasks-mandatory-steps.md  ← pasos obligatorios en tasks.md
├── ai-specs/
│   ├── agents/                      ← roles especializados [editable — personalizar]
│   │   ├── backend-developer.md       (referenciados desde .claude/agents/, .cursor/agents/
│   │   │                               y .opencode/agents/ → symlinks de dir)
│   │   ├── frontend-developer.md
│   │   └── devops.md
│   └── skills/                      ← skills invocables con /nombre [editable]
│       ├── commit/                    (referenciadas desde .claude/skills/* → symlinks)
│       ├── enrich-us/
│       ├── adversarial-review/
│       ├── refine-change/
│       ├── improve-harness/
│       ├── update-docs/
│       ├── code-auditing/
│       ├── using-git-worktrees/
│       ├── writing-skills/
│       ├── explain/
│       ├── meta-prompt/
│       ├── show-spec-working/
│       ├── okf-bundle/
│       ├── xlsx-workbook/
│       ├── ui-verify/
│       └── web-capture/
├── playwright/                      ← navegación web real (Playwright + Chromium headless)
│   ├── helper.js                    ← núcleo: navegador, hook de login, capturas [harness]
│   ├── snapshot.js                  ← CLI de captura de URLs/rutas [harness]
│   ├── package.json                 ← única dependencia: playwright [harness]
│   ├── login.js                     ← hook de auth de TU app [rellenar — capa proyecto]
│   └── .env.template                ← copia a .env (git-ignorado): BASE_URL, credenciales
├── openspec/                        ← motor de workflow [OpenSpec + config del proyecto]
│   ├── config.yaml                  ← contexto del proyecto + reglas por artefacto [editable]
│   ├── specs/                       ← specs archivadas (conocimiento acumulado) [OpenSpec]
│   └── changes/                     ← features en curso [OpenSpec]
│                                      (referenciado desde [workspace]/openspec → symlink)
└── setup.sh                         ← crea todos los symlinks en el workspace [editable]

.claude/      (en tu workspace, fuera de este repo)
├── agents/                          ← symlink → ../custom-specboot/ai-specs/agents/
├── skills/
│   ├── commit/ → ...                ← symlinks → ../../custom-specboot/ai-specs/skills/<nombre>/
│   └── openspec-*/                  ← skills de OpenSpec (openspec init; o en ~/.claude/skills/ con --scope global)

.cursor/      (Cursor)
├── agents/                          ← symlink → ../custom-specboot/ai-specs/agents/
└── skills/commit/ → ...

.opencode/    (OpenCode)
├── agents/                          ← symlink → ../custom-specboot/ai-specs/agents/
└── skills/commit/ → ...            (+ las skills openspec-* si openspec init eligió OpenCode)

.kilocode/    (Kilocode)
└── skills/commit/ → ...

.agents/      (raíz compartida — ver nota abajo)
└── skills/commit/ → ...
```

> **Sobre `.agents/`.** No pertenece a ninguna herramienta concreta: es la raíz
> *vendor-neutral* que leen Antigravity, Codex, Zed Agent y GitHub Copilot,
> además del target genérico «Shared .agents skills» de OpenSpec. Enlazar ahí
> las skills las pone al alcance de todas de una vez.
>
> `openspec init` también escribe en ese directorio, y ambas capas conviven: él
> instala sus `openspec-*` como directorios reales y `setup.sh` solo reclama los
> nombres de las skills del harness. Como una raíz compartida solo admite una
> versión renderizada de cada skill, OpenSpec elige un único propietario y lo
> anota en `.agents/skills/.openspec-target`.
>
> Hasta la v0.15.0 el harness enlazaba además en `.agent/` (singular), creyéndolo
> genérico. No lo es: es el directorio propio de Antigravity, que migró a
> `.agents/` en su v1.20.5. Mantenerlo hacía que `openspec init` preseleccionase
> Antigravity en todos los proyectos por un directorio creado por el propio
> harness. Desde la v0.15.0, `setup.sh` retira sus symlinks de `.agent/` y borra
> el directorio si queda vacío; si guardas ahí algo más, lo conserva y te avisa.

> **Sobre OpenCode.** OpenCode (v2) solo lee `AGENTS.md` como instrucciones del
> proyecto: no usa `CLAUDE.md`. Por eso, desde la v0.15.2, `setup.sh` enlaza
> también `AGENTS.md` en la raíz del proyecto. Los agentes los carga de
> `.opencode/agents/` (no lee `.claude/agents/`), y `setup.sh` enlaza ahí
> `ai-specs/agents/`. Las skills las encuentra en `.opencode/skills/`. Las
> skills de OpenSpec (`openspec-propose`, `openspec-apply-change`,
> `openspec-archive-change`…) las instala `openspec init` cuando eliges OpenCode.
> OpenSpec 2.x ya no genera los comandos `/opsx-*` de la 1.x.

---

## Las dos capas (importante para actualizar)

custom-specboot separa lo reutilizable de lo tuyo. Esta línea es lo que permite
propagar mejoras del harness sin pisar tu personalización.

- **Capa harness** (`ai-specs/skills/`, `setup.sh`, `docs/base-standards.md`,
  `docs/knowledge-format.md`, `docs/spreadsheet-format.md`,
  `docs/openspec-tasks-mandatory-steps.md`,
  `README.md`, `GUIA-SDD.md`) — maquinaria reutilizable. **Nunca la edites
  por-proyecto**: `specboot update` la sobrescribe. Tus añadidos van a la capa
  proyecto.
- **Capa proyecto** (`openspec/config.yaml`, `docs/backend-standards.md`,
  `frontend-standards.md`, `data-model.md`, `project-standards.md`,
  `project-mandatory-steps.md`, `ai-specs/agents/`, los entry points) — es tuya.
  `specboot update` **nunca la toca**.

La clasificación exacta vive en `specboot.manifest`. Regla: lo no listado se trata
como capa proyecto (conservador — nunca se sobrescribe lo desconocido).

---

## Instalación

> **¿Estás clonando un proyecto que ya usa custom-specboot?** Entonces esta
> sección no es la tuya: la instalación se hace **una vez por proyecto** y ya
> está hecha. Salta a
> [Clonar un proyecto que ya usa custom-specboot](#clonar-un-proyecto-que-ya-usa-custom-specboot).

Instalar el harness en un proyecto son **3 pasos**. Cada uno tiene una vía
**automática** (recomendada) y una **manual** equivalente — usa la que prefieras,
el resultado es el mismo.

```
Requisito previo  →  Paso 1: specboot init  →  Paso 2: openspec init  →  Paso 3: /init-custom-specboot
   (una vez)          (implantar harness)       (instalar OpenSpec)      (adaptar a tu proyecto)
```

> **Modelo:** el harness vive como **un directorio dentro de tu proyecto**
> (`tu-proyecto/custom-specboot/`). Solo en workspaces multi-repo muy complejos
> (varios repos que comparten un mismo harness) tiene sentido ponerlo como repo
> hermano; en ese caso la raíz del workspace hace de "proyecto".

### Requisito previo (una sola vez)

Para ejecutar el comando `specboot` del Paso 1 necesitas tener el harness a mano.
Si es tu primera vez, clónalo donde quieras (fuera del proyecto):

```bash
git clone <url-de-custom-specboot> ~/tools/custom-specboot
```

Si ya lo usas en otro proyecto, reutiliza esa copia — no necesitas clonarlo de nuevo.

### Paso 1 — Implantar el harness · `specboot init`

Desde la **raíz de tu proyecto**:

```bash
bash ~/tools/custom-specboot/specboot init .
```

En un solo comando: copia el harness a `./custom-specboot/` (aditivo, no pisa
nada tuyo), guarda el origen en `.specboot.source` (para futuros `specboot update`),
y ejecuta `setup.sh`, que crea los symlinks de integración —
`CLAUDE.md`, `AGENTS.md`, `openspec`, y los directorios por herramienta
`.claude/`, `.cursor/`, `.opencode/`, `.kilocode/` y `.agents/`.

> **Manual equivalente:** copia el harness a `tu-proyecto/custom-specboot/`
> (`git clone <url> custom-specboot` desde la raíz del proyecto) y ejecuta
> `bash custom-specboot/setup.sh`.

**Proyecto con config agéntica preexistente (brownfield):** si ya tienes un
`CLAUDE.md` propio, `setup.sh` **no lo pisa** — le añade automáticamente (y de
forma idempotente) la línea `@custom-specboot/CLAUDE.md` (sintaxis de import de
Claude Code) al final, para cargar la guía del harness junto a la tuya. Puedes
mover esa línea a donde prefieras dentro del fichero; mientras exista, no se
vuelve a añadir. Un `.claude/` existente convive sin problema: `setup.sh` añade
`agents/` y `skills/*` junto a lo que ya haya.

Con un `AGENTS.md` propio pasa lo mismo: `setup.sh` no lo pisa y le añade al
final, una sola vez, una frase que pide al agente leer
`custom-specboot/AGENTS.md` antes de cualquier tarea. No es una línea de import
con `@` porque no consta que OpenCode ni los demás lectores de `AGENTS.md` la
expandan. Puedes moverla dentro del fichero o redactarla a tu manera: mientras
el fichero mencione `custom-specboot/AGENTS.md`, no se vuelve a añadir.

### Paso 2 — Instalar OpenSpec · `openspec init`

```bash
npm install -g @fission-ai/openspec@latest
openspec init
```

Instala los slash commands de OpenSpec. Ve tu `openspec/config.yaml` a través del
symlink del Paso 1 e instala **solo los comandos, sin tocar tu configuración**.
(No hay vía manual: OpenSpec siempre se instala así.)

<a id="eacces"></a>

> **¿`npm error code EACCES` al instalar en global?** El `npm` de esa máquina
> apunta a un prefijo del sistema (`/usr/lib/node_modules`), propiedad de root —
> típico cuando Node viene del gestor de paquetes del SO. Mueve el prefijo global
> a tu `$HOME` y repite; **no** hace falta `sudo`:
>
> ```bash
> npm config set prefix ~/.npm-global
> echo 'export PATH="$HOME/.npm-global/bin:$PATH"' >> ~/.bashrc
> export PATH="$HOME/.npm-global/bin:$PATH"   # para la sesión actual
>
> npm install -g @fission-ai/openspec@latest
> which openspec && openspec --version       # comprobación
> ```
>
> Alternativa de fondo: instalar Node con [nvm](https://github.com/nvm-sh/nvm),
> que ya deja el prefijo global dentro de tu `$HOME` y evita el problema para
> siempre.
>
> Lo que **no** funciona como atajo: `npx @fission-ai/openspec …`. Las skills
> `openspec-*` invocan el binario `openspec` (`status`, `instructions`, `store`,
> `list`, `archive`, `new`), así que tiene que estar en el `PATH`. Y `sudo npm
> install -g` deja el paquete bajo root: cada `npm update -g` volverá a pedirlo.

### Paso 3 — Adaptar el harness a tu proyecto · `/init-custom-specboot`

Abre el proyecto en tu IDE (Claude Code carga `CLAUDE.md` solo) y ejecuta la skill:

```
/init-custom-specboot
```

Detecta el tipo de proyecto (software, o repo documental) y su stack, te lo muestra
para que lo **confirmes o corrijas**, y rellena la **capa proyecto**: `docs/`, los
agentes, `openspec/config.yaml` y los cuatro entry points. Es idempotente: vuelve a
ejecutarla cuando el stack evolucione y actualizará solo lo que cambió.

Sin este paso, el agente trabaja con placeholders y no conoce tu stack.

#### Equivalente manual del Paso 3

Solo si prefieres hacerlo a mano en vez de ejecutar la skill; con `/init-custom-specboot` ya está hecho.

**a) Rellena `docs/`** (capa proyecto):
- `docs/backend-standards.md` — tu framework, ORM, patrones de auth, testing
- `docs/frontend-standards.md` — tu framework UI, estado, routing, testing
- `docs/data-model.md` — tus entidades principales y relaciones
- `docs/project-standards.md` — invariantes y convenciones del proyecto, y la sección `Git & Platform` (plataforma, CLI, rama base, fórmula de ramas — fuente única de verdad para git, ver `base-standards.md §9`)
- `docs/project-mandatory-steps.md` — pasos específicos de tu stack (migraciones, regeneración de cliente, etc.)

**b) Adapta los agentes** en `ai-specs/agents/`. Puedes pedírselo al agente:

> "Lee docs/backend-standards.md y docs/data-model.md que acabo de rellenar. Adapta ai-specs/agents/backend-developer.md para que refleje el stack real del proyecto ([STACK]). Elimina todos los placeholders."

Repite para `frontend-developer.md` y `devops.md`.

**c) Actualiza `openspec/config.yaml`** (bloque `context:`) con el nombre del proyecto, el mapa de repos y los invariantes clave. **No toques el bloque `rules:` ni la sección `## Harness Guarantees` de `context:`**: son garantías del harness. `rules:` solo admite como claves IDs de artefacto (`proposal`, `specs`, `design`, `tasks`) y no llega a apply ni a archive, así que una regla que deba cumplirse siempre va en `context:`.

**d) Actualiza los entry points** `CLAUDE.md`, `AGENTS.md`, `GEMINI.md`, `codex.md` con la descripción del proyecto, la estructura de repos y los comandos para arrancarlo.

> Recuerda: rellenas **solo la capa proyecto**. No edites ficheros de la capa
> harness (skills, `setup.sh`, `base-standards.md`…) — `specboot update` los
> sobreescribe. Ver [Las dos capas](#las-dos-capas-importante-para-actualizar).

### Requisitos adicionales según lo que entregue tu proyecto

Estos **no** los cubre `/init-custom-specboot` — por eso están fuera del
desplegable de arriba, y hay que hacerlos tanto si usaste la skill como si
hiciste el Paso 3 a mano. Salta el que no aplique.

#### Si tu proyecto tiene UI

Copia `playwright/.env.template` a `playwright/.env` (git-ignorado) con la `BASE_URL` y credenciales de tu app, e implementa el hook de login en `playwright/login.js` (trae ejemplos comentados). Con eso `/ui-verify` puede verificar tus flujos en un navegador real. `/web-capture` (páginas públicas) funciona sin nada de esto.

<a id="hojas-de-calculo"></a>

#### Si entregas hojas de cálculo

Rellena `## Spreadsheet Conventions` en `docs/project-standards.md` (tipografía y un color por rol de
celda — es capa proyecto, `specboot update` no la toca) e instala las
dependencias externas que la skill `/xlsx-workbook` necesita. **No van
empaquetadas**: la skill las detecta y falla nombrando la que falte, en vez de
producir un libro sin verificar.

```bash
sudo apt install libreoffice-calc python3-uno python3-openpyxl

# comprobación (dice también con qué intérprete corre)
python3 custom-specboot/ai-specs/skills/xlsx-workbook/scripts/preflight.py
```

**Las tres van en el Python del sistema.** `specboot verify` lanza los scripts
con `python3 <script>`, así que el intérprete que cuenta es **el que resuelva
`python3` en ese momento**. Y ahí está la trampa: si tienes activado el venv del
proyecto (`source .venv/bin/activate`, lo normal trabajando en un proyecto uv o
poetry), `python3` **es el del venv**, no el del sistema — y un venv normal no ve
los paquetes del sistema, así que no encontrará `uno` por muchas veces que
instales `python3-uno`.

`preflight.py` te dice en su primera línea qué intérprete está usando y si es un
venv; si detecta que el paquete sí está en el Python del sistema pero el venv no
lo alcanza, te lo dice en vez de repetirte el `apt install`.

**Pero no tienes que acertar tú con el intérprete.** Los scripts se reubican
solos: cada uno declara lo que necesita y, si con el que lo lanzaste no puede,
se reejecuta con otro que sí y lo anuncia.

```
$ .venv/bin/python3 scripts/recalc.py libro.xlsx
recalc.py: this interpreter (.../.venv/bin/python3) cannot import uno;
           re-running with /usr/bin/python3
```

Si ningún intérprete disponible cumple, no se ejecuta nada y el error nombra
cuáles probó y qué le faltaba a cada uno. `preflight.py` es la excepción y nunca
se reubica: su trabajo es describir el entorno desde el que lo llamaste.

Dos consecuencias prácticas:

- **`pip install openpyxl` contra el Python del sistema falla** en Debian/Ubuntu
  24.04+ (`error: externally-managed-environment`, PEP 668). Por eso arriba va
  `python3-openpyxl` por `apt`. Dentro de un virtualenv, `pip install openpyxl`
  sí funciona con normalidad.
- **`python3-uno` solo existe en el Python del sistema**: un virtualenv lo ve
  únicamente si se creó con `--system-site-packages`. Si prefieres trabajar
  desde un venv, tiene que ser uno así, y entonces `openpyxl` puedes instalarlo
  con `pip` dentro:

  ```bash
  python3 -m venv --system-site-packages .venv && .venv/bin/pip install openpyxl
  ```

  Ojo si tu proyecto ya tiene venv (uv, poetry, …): por defecto **no** incluye
  los paquetes del sistema, así que verá `openpyxl` pero no `uno`. El caso
  típico es acabar con las dos mitades repartidas y ninguna completa.

Las reglas (puerta de recálculo, fórmulas en vez de valores, referencias
robustas, reversibilidad, verificación semántica) están en
`docs/spreadsheet-format.md`.

> Las tres dependencias son **por máquina**, no por proyecto — como el CLI de
> OpenSpec. Rellenar `## Spreadsheet Conventions`, en cambio, es **por proyecto**
> y se hace una sola vez: es capa proyecto y sobrevive a los `specboot update`.

### Comprobación rápida

Tras los 3 pasos, `bash custom-specboot/setup.sh` debe terminar sin el aviso de
`[PROJECT_NAME]` (señal de que la capa proyecto ya está personalizada), y
`openspec list` debe funcionar.

### ¿Qué versionar en tu proyecto?

`specboot init` ya añade el bloque recomendado a tu `.gitignore`. La regla:

- **SÍ versionar** — `custom-specboot/` **entero**: ahí viven tus
  personalizaciones (config, docs, agentes, entry points) y tus artefactos
  OpenSpec (`custom-specboot/openspec/specs` y `changes`). Sin esto, un `clone`
  del proyecto pierde tu contexto SDD. También tus ficheros propios (incluido tu
  `CLAUDE.md` si ya tenías uno).
- **NO versionar** — la capa de integración que regeneran `setup.sh` y
  `openspec init`: `openspec` (symlink), `.claude/ .cursor/ .opencode/
  .kilocode/ .agents/`, y los symlinks `CLAUDE.md` y `AGENTS.md` **solo si son
  los generados** (greenfield). En brownfield, tu `CLAUDE.md` o tu `AGENTS.md`
  es tuyo y **sí** se versiona (`specboot init` lo detecta y deja esa línea
  comentada en el `.gitignore`).

Tras un `clone`, se recrea todo con `bash custom-specboot/setup.sh && openspec init`
— receta completa en [Clonar un proyecto que ya usa custom-specboot](#clonar-un-proyecto-que-ya-usa-custom-specboot).

#### Alternativa: exclusiones locales en `.git/info/exclude`

Si prefieres **no tocar el `.gitignore` versionado** del proyecto —por ejemplo en
un repo de equipo donde no quieres imponer estas reglas a los demás, o donde otra
persona gestiona ese fichero— puedes poner las mismas exclusiones en
`.git/info/exclude`. Es un ignore **local a tu clon**: git lo respeta igual que
`.gitignore` pero no se versiona ni se comparte.

```bash
# Desde la raíz del proyecto — capa de integración regenerable (no versionar)
cat >> .git/info/exclude <<'EOF'

# ── custom-specboot: capa de integración regenerable (local a este clon) ──
/openspec
/.claude/
/.cursor/
/.opencode/
/.kilocode/
/.agent/
/.agents/
# solo greenfield: si tu CLAUDE.md es tuyo (brownfield), NO lo excluyas
/CLAUDE.md
# solo greenfield: si tu AGENTS.md es tuyo (brownfield), NO lo excluyas
/AGENTS.md
EOF
```

Contrapartida: al ser local, **no viaja en un `clone`**. Quien clone el proyecto
tendrá que repetir estas exclusiones (o el repo debe llevar el bloque en el
`.gitignore` versionado). Por eso, si quieres que las exclusiones apliquen a todo
el equipo, usa el `.gitignore` que escribe `specboot init`; usa
`.git/info/exclude` solo cuando quieras mantenerlas **estrictamente en tu copia**.

---

## Clonar un proyecto que ya usa custom-specboot

La sección anterior es la **adopción**: se hace **una vez por proyecto**. Esto es
lo otro: el proyecto ya lleva el harness dentro y versionado, y tú acabas de
clonarlo en otra máquina (o te acabas de incorporar al equipo).

**No repitas la instalación.** `specboot init` y `/init-custom-specboot` ya se
ejecutaron y su resultado —`custom-specboot/` con la config, los `docs/`, los
agentes y los artefactos OpenSpec— viaja en el clon. Lo que **no** viaja es la
capa de integración (symlinks + comandos de OpenSpec), git-ignorada a propósito
porque se regenera en local. Por eso un clon recién hecho no tiene `CLAUDE.md`
ni `openspec/` y nada del flujo SDD funciona hasta que la regeneras.

```bash
# Requisito de la máquina (una sola vez, no por proyecto)
npm install -g @fission-ai/openspec@latest

# Desde la raíz del proyecto recién clonado
bash custom-specboot/setup.sh   # symlinks: CLAUDE.md, AGENTS.md, openspec, .claude/ .cursor/ .opencode/ …
openspec init                   # skills openspec-* (/openspec-propose…)
```

Si el `npm install -g` falla con `EACCES`, no es cosa del harness: es el prefijo
global de esa máquina — [cómo arreglarlo sin `sudo`](#eacces) (nota del Paso 2).

Con eso ya puedes abrir el proyecto en tu IDE: el agente carga `CLAUDE.md` y los
estándares de `custom-specboot/docs/` solo.

**Comprobación rápida:** `openspec list` funciona y `setup.sh` termina sin el
aviso de `[PROJECT_NAME]`.

`setup.sh` es idempotente: reejecutarlo cuando algo parezca roto nunca hace daño.
Si hay `npm`, también deja listos Playwright y Chromium para `/ui-verify` y
`/web-capture`.

**Si el proyecto entrega hojas de cálculo**, hay un segundo requisito de máquina,
por el mismo motivo que el CLI de OpenSpec: `/xlsx-workbook` necesita LibreOffice,
`python3-uno` y `openpyxl`, y esos no viajan en el repo.

```bash
sudo apt install libreoffice-calc python3-uno python3-openpyxl

# comprobación
python3 custom-specboot/ai-specs/skills/xlsx-workbook/scripts/preflight.py
```

Detalles y la nota del virtualenv, en [Si entregas hojas de cálculo](#hojas-de-calculo). Lo que
**sí** viaja en el clon es el `## Spreadsheet Conventions` del proyecto: es capa
proyecto versionada, así que no tienes que rellenarlo tú.

### Cosas que suelen morder tras un clone

| Síntoma | Causa | Arreglo |
|---------|-------|---------|
| No hay `CLAUDE.md`, `AGENTS.md` ni `openspec/` en el clon | Son symlinks git-ignorados (capa de integración) | `bash custom-specboot/setup.sh` |
| Las skills `/openspec-propose`, `/openspec-apply-change`… no existen en el IDE, o `/opsx:*` da "Unknown command" | Falta la capa de OpenSpec, o es la sintaxis de OpenSpec 1.x (la 2.x solo instala skills) | `openspec init` — requiere el binario `openspec` en el `PATH`; si el `npm install -g` dio `EACCES`, ver [la nota del Paso 2](#eacces) |
| `/ui-verify` no autentica contra la app | `playwright/.env` lleva secretos: está git-ignorado y **no viaja** | Copia `custom-specboot/playwright/.env.template` a `custom-specboot/playwright/.env` y rellena `BASE_URL` y credenciales |
| Git quiere versionar `.claude/`, `openspec`… | El proyecto puso las exclusiones en `.git/info/exclude`, que es **local a cada clon** | Repite el bloque de exclusiones en este clon, o pásalo al `.gitignore` versionado (ver [Alternativa: exclusiones locales](#alternativa-exclusiones-locales-en-gitinfoexclude)) |
| Falta la sección `Git & Platform` en `project-standards.md` | Proyecto adoptado antes de la v0.8.0 | Ninguno: el primer `/commit` la detecta y ofrece persistirla |
| `/xlsx-workbook` falla nada más arrancar | LibreOffice, `python3-uno` y `openpyxl` son **por máquina** y no viajan en el repo, igual que el CLI de OpenSpec | `sudo apt install libreoffice-calc python3-uno python3-openpyxl`; comprueba con `python3 custom-specboot/ai-specs/skills/xlsx-workbook/scripts/preflight.py` (ver [Si entregas hojas de cálculo](#hojas-de-calculo)) |

### ¿Y actualizar el harness?

Clonar no actualiza nada: traes la versión del harness que el proyecto tenga
versionada. Para traer mejoras de la semilla es otro verbo distinto —
[`specboot update`](#propagar-mejoras-del-harness-specboot-update), y su
resultado se commitea como cualquier otro cambio del proyecto.

> **Nota para quien adopta el harness:** si seguiste el Paso 3,
> `/init-custom-specboot` escribe esta misma receta en el **README del propio
> proyecto** — que es donde la busca quien clona, no aquí.

---

## Flujo de trabajo SDD

Para cada feature, el ciclo habitual es:

```
/enrich-us <descripción>          ← Opcional: enriquece la idea antes de proponer
/openspec-propose <descripción>       ← Genera proposal + specs + design + tasks
                                  ← 👤 REVISAR artefactos generados
/openspec-apply-change <change-name>         ← Implementa las tareas
                                  ← 👤 PROBAR resultado. Si hay gaps: /refine-change
/adversarial-review <change-name> ← Revisión crítica antes de archivar
/commit                           ← Propuesta de commit → 👤 CONFIRMAR → commit + PR/MR
                                  ← 👤 CODE REVIEW del equipo
/openspec-archive-change <change-name>       ← Fusiona delta specs → openspec/specs/
```

→ Ver [GUIA-SDD.md](GUIA-SDD.md) para el detalle de cada fase.

### Skills disponibles

| Skill | Cuándo usarlo |
|-------|--------------|
| `/init-custom-specboot` | Al incorporar el harness a un proyecto: detecta el stack y rellena docs/, agentes, config y entry points |
| `/enrich-us` | Antes de proponer, para enriquecer una idea vaga |
| `/refine-change` | Después de apply, al probar y detectar gaps en los artefactos |
| `/improve-harness` | Al detectar que algo que debería ser autónomo requirió intervención manual |
| `/adversarial-review` | Antes de archivar, revisión crítica independiente |
| `/commit` | Al finalizar: muestra propuesta (ficheros + mensaje) → usuario confirma → commit + PR/MR. Usa la config `Git & Platform` de `project-standards.md`; la primera vez la detecta y la deja persistida. Sin autoría de IA. |
| `/update-docs` | Después de implementar, para mantener docs/ actualizados |
| `/show-spec-working` | Demo en vivo de una spec (navegador real vía `playwright/` para frontend, curl para API) |
| `/ui-verify` | Tras implementar UI: ejercita los flujos en un navegador real y reporta con evidencia (capturas + aria snapshots) |
| `/web-capture` | Consultoría/documentación: captura páginas web (PNG + snapshot de accesibilidad) como material de análisis fechado; integra con bundles OKF |
| `/explain` | Para entender conceptos o áreas del código en profundidad |
| `/meta-prompt` | Para mejorar un prompt o skill existente |
| `/code-auditing` | Auditoría de calidad antes de releases o revisiones de deuda técnica |
| `/using-git-worktrees` | Para aislar el trabajo de una feature en un worktree git |
| `/writing-skills` | Para crear o mejorar skills en `ai-specs/skills/` |
| `/okf-bundle` | Mantiene un bundle de conocimiento OKF: regenera `index.md`/`log.md` y corre el checklist de conformidad |
| `/xlsx-workbook` | Entregables en hoja de cálculo: recalcula con motor real, inserta/borra filas y columnas sin romper referencias, ingesta CSV/TSV a tabla tipada y verifica valores esperados |

---

## Mantenimiento del harness

### Propagar mejoras del harness (`specboot update`)

Cuando la semilla custom-specboot mejora (nuevas skills, correcciones en el core),
propaga esos cambios a un proyecto ya adoptado:

```bash
# Desde la raíz del proyecto (o pasando la ruta del harness)
bash custom-specboot/specboot update
```

Hace `git pull` de la semilla y **sobrescribe solo la capa harness**; la capa
proyecto (tu `config.yaml`, docs de stack, agentes, entry points) queda intacta.
Reporta versión `old → new` y cuántos ficheros cambiaron. Sobre un proyecto ya
adoptado además **reconcilia la capa de integración** de forma idempotente:

- **Rellena el bloque `.gitignore`** recomendado si falta (proyectos adoptados
  antes de la v0.5.0 no lo tenían).
- **Re-ejecuta `setup.sh`** siempre, para crear o limpiar los symlinks de las
  skills sin paso manual (es idempotente: si no hay nada que cambiar, no cambia nada).

Los proyectos adoptados antes de la v0.8.0 no tienen la sección `Git & Platform`
en su `docs/project-standards.md` (capa proyecto, `update` no la crea). No hace
falta ningún paso manual: el primer `/commit` tras actualizar detecta la
plataforma, el CLI y la rama base, y ofrece persistirlos ahí (self-healing,
ver `base-standards.md §9`).

#### Lo que `update` **no** puede traerte

`update` solo toca la capa harness, así que cuando una versión añade una
capacidad que necesita algo de la capa proyecto o de la máquina, ese trozo se
queda fuera por diseño. Conviene saber cuáles son, porque no siempre hay
self-healing que lo detecte por ti.

**v0.12.0 — capacidad de hojas de cálculo.** Al actualizar recibes la convención
`docs/spreadsheet-format.md`, la skill `xlsx-workbook` con sus scripts y tests, y
los symlinks (los crea el `setup.sh` que `update` re-ejecuta). Faltan **tres
cosas**, y ninguna se arregla sola:

1. **La sección `## Spreadsheet Conventions` en tu `docs/project-standards.md`.**
   Es capa proyecto, así que `update` no la crea, y —a diferencia de
   `Git & Platform`— **ninguna skill la detecta ni se ofrece a rellenarla**. Sin
   ella la convención apunta a un sitio que en tu proyecto no existe: su §8 dice
   que la tipografía y el color por rol de celda se declaran ahí. Pégala en tu
   `docs/project-standards.md` (encaja bien justo antes de `## Project
   invariants`) y rellena los `[FILL IN]`:

   ```markdown
   ## Spreadsheet Conventions

   > Estilo visual de este proyecto para entregables `.xlsx`. Las reglas están
   > en `base-standards.md` → `spreadsheet-format.md` y no se repiten aquí.
   > Al editar un libro existente mandan las convenciones de ese fichero.

   - **Font**: [FILL IN]
   - **Editable input cells**: [FILL IN]
   - **Formula cells**: [FILL IN]
   - **Cross-sheet reference cells**: [FILL IN]
   - **Header cells**: [FILL IN]
   - **Borders**: [FILL IN]
   ```

   (La plantilla completa, con los comentarios de cada rol, está en el
   `docs/project-standards.md` de la semilla. Tu copia no la trae porque tu
   proyecto se instaló antes de la v0.12.0.)

2. **Las dependencias externas**, que son por máquina y no van empaquetadas:
   `libreoffice-calc`, `python3-uno` y `openpyxl`. Instálalas y comprueba —
   ver [Si entregas hojas de cálculo](#hojas-de-calculo), que trae los comandos
   y la nota del virtualenv.

   ```bash
   python3 custom-specboot/ai-specs/skills/xlsx-workbook/scripts/preflight.py
   ```

3. **La línea de `/xlsx-workbook` en tus entry points** (`CLAUDE.md`, `AGENTS.md`,
   `GEMINI.md`, `codex.md`). También son capa proyecto. Volver a pasar
   `/init-custom-specboot` los regenera, o añade la línea a mano a la lista de
   skills.

Nada de esto rompe el resto del harness si lo dejas sin hacer: la skill
sencillamente falla nombrando lo que falta en vez de entregar un libro sin
verificar. Pero hasta entonces `/xlsx-workbook` no es utilizable en ese proyecto.

**v0.15.2 — `AGENTS.md` y OpenCode.** Al actualizar, el `setup.sh` que `update`
re-ejecuta crea el symlink `AGENTS.md` en la raíz del proyecto (o, si ya tienes
un `AGENTS.md` propio, le añade la frase que apunta a la guía del harness) y el
symlink `.opencode/agents`. Quedan **dos cosas** a mano:

1. **Las rutas antiguas dentro de tu `custom-specboot/AGENTS.md`.** Es capa
   proyecto, así que `update` no lo reescribe. La plantilla anterior decía que
   los agentes y las skills se enlazaban en `.agent/agents/` y `.agent/skills/`,
   y el harness ya no crea `.agent/` desde la v0.15.0. Busca esas dos líneas (si
   pasaste `/init-custom-specboot`, el texto puede haber cambiado: busca
   `.agent/`) y déjalas así:

   ```markdown
   - **Agents**: `custom-specboot/ai-specs/agents/` (→ `.opencode/agents/`, read by OpenCode)
   - **Skills**: `custom-specboot/ai-specs/skills/` (→ `.agents/skills/` and `.opencode/skills/`)
   ```

2. **`/AGENTS.md` en el `.gitignore`.** La pasada de `update` que trae la
   v0.15.2 corre todavía con la lógica del `specboot` anterior (ver
   [Estrenar `update` en un proyecto con un harness antiguo](#estrenar-update-en-un-proyecto-con-un-harness-antiguo)),
   así que el symlink nuevo aparece en `git status` como fichero sin seguimiento.
   El siguiente `specboot update` añade `/AGENTS.md` al bloque si es el symlink
   generado; también puedes añadir la línea tú. Si tu `AGENTS.md` es propio, no
   hay nada que hacer: nunca se añade al `.gitignore` y sigue versionado.

Ambas acciones se activan solo si existe el marcador de instalación
`.specboot.source`. Ejecutar `update` contra un checkout de la propia semilla
(repo git sin ese marcador, p. ej. el workspace envoltorio de desarrollo) no
copia nada: el script lo detecta y remite a `git pull`.

Origen del pull (en este orden): `$SPECBOOT_REPO`, `custom-specboot/.specboot.source`
(escrito por `init`), o el remoto git del harness.

**Patrón recomendado**: el harness es un **directorio dentro del proyecto**
(no un repo hermano). El repo hermano solo se justifica en workspaces multi-repo
muy complejos que comparten un único harness.

#### Estrenar `update` en un proyecto con un harness antiguo

`specboot` está clasificado como capa harness, así que `update` **se sobrescribe a
sí mismo**. El detalle importante: el proceso en marcha termina con la lógica
antigua ya cargada; el script nuevo (y por tanto la reconciliación de `.gitignore`
+ `setup.sh` de la v0.7.0) solo entra **en la siguiente ejecución**. Si tu proyecto
tiene una versión previa a esa funcionalidad, tienes dos vías:

**A) Ejecutar el `update` desde un clon fresco de la semilla** (recomendado — una
sola pasada, sin el problema de auto-sobrescritura, la lógica nueva aplica ya):

```bash
git clone git@gitlab.com:simbiotica-coop/asistencia-ia/custom-specboot.git /tmp/cs-seed
bash /tmp/cs-seed/specboot update /ruta/al/proyecto/custom-specboot
```

**B) Usar el `specboot` del propio proyecto y ejecutarlo dos veces**: la primera
pasada trae la versión nueva al disco; la segunda ya corre con la lógica nueva y
reconcilia la capa de integración.

```bash
bash custom-specboot/specboot update   # 1ª: actualiza el script en disco
bash custom-specboot/specboot update   # 2ª: rellena .gitignore + re-ejecuta setup.sh
```

> Con un `specboot` anterior a la v0.7.0, la 1ª pasada puede terminar con un
> `error de sintaxis` al reescribirse a sí mismo (copia no atómica: bash sigue
> leyendo el fichero por offset y cae en el contenido nuevo). Es inofensivo — los
> ficheros ya están copiados y el estado final es correcto. Desde la v0.7.0 la
> auto-actualización es atómica (`cp` a temporal + `mv`) y ya no ocurre; por eso
> el método A, que corre desde un script v0.7.0+, no lo sufre.
>
> La 2ª pasada re-ejecuta `setup.sh` aunque no reporte cambios: es lo que crea los
> symlinks de las skills que llegaron en la 1ª pasada. Requiere `specboot` ≥ v0.7.1;
> con la v0.7.0 exacta hay que lanzar `bash custom-specboot/setup.sh` a mano.

En ambos casos la reconciliación requiere el marcador `custom-specboot/.specboot.source`.
Si el proyecto es tan antiguo que no lo tiene (instalado antes de la v0.2.0),
créalo una vez antes de actualizar:

```bash
echo 'git@gitlab.com:simbiotica-coop/asistencia-ia/custom-specboot.git' > custom-specboot/.specboot.source
```

### Verificar sin agente (`specboot verify`)

Algunas skills traen **verificadores**: scripts que comprueban de forma
independiente que un artefacto cumple lo que la convención exige (hoy, el
checklist de conformidad OKF de `/okf-bundle`, y la puerta de recálculo y las
aserciones de `/xlsx-workbook`). `specboot verify` es el único
punto de entrada para ejecutarlos **sin agente en el bucle** — desde CI, desde un
hook de pre-commit, o desde la terminal.

```bash
# Listar qué se puede verificar (no ejecuta nada)
bash custom-specboot/specboot verify

# Ejecutar los verificadores de una skill, pasándoles los argumentos que necesiten
bash custom-specboot/specboot verify okf-bundle docs/conocimiento
bash custom-specboot/specboot verify xlsx-workbook modelo.xlsx
```

> `xlsx-workbook` corre tres verificadores sobre el mismo libro: la puerta de
> recálculo, las aserciones semánticas y el linter de referencias. Las aserciones
> se leen de un sidecar `modelo.assertions.json` junto al libro, y **si no existe
> el verificador falla a propósito** — un recálculo sin errores no es verificación
> (`spreadsheet-format.md` §7). No es que esté roto: es que ese libro no está
> verificado. El linter es advisory y nunca bloquea.

Códigos de salida, sin ambigüedad entre ellos:

| Código | Significado |
|--------|-------------|
| `0` | Todos los verificadores declarados se ejecutaron y pasaron |
| `1` | Al menos uno se ejecutó y falló |
| `2` | El verbo no pudo hacer su trabajo: skill desconocida, skill sin verificadores declarados, ruta declarada que no existe, o frontmatter ilegible |

Un verificador que no puede arrancar (falta un intérprete o una dependencia)
cuenta como **fallo**, nunca como salto: lo no verificado no está verificado.

**El contrato de descubrimiento.** Una skill declara sus verificadores como datos
en el frontmatter de su `SKILL.md`, con rutas relativas a la carpeta de la skill:

```yaml
---
name: okf-bundle
description: ...
verifiers:
  - scripts/check_conformance.sh
---
```

También se acepta la forma en línea (`verifiers: [scripts/check_conformance.sh]`).
Debe ser una **lista plana de rutas relativas simples**; cualquier otra cosa
(valor escalar, mapa anidado) se rechaza con código 2 en vez de adivinar.

Reglas que conviene tener claras:

- Solo se ejecuta lo declarado. Un script en `scripts/` que no esté en la lista
  **nunca** se ejecuta, se llame como se llame.
- Los argumentos se pasan **tal cual a todos** los verificadores de la skill, y se
  interpretan desde la raíz del proyecto (el directorio que contiene
  `custom-specboot/`), que es también el directorio de trabajo desde el que se
  ejecutan.
- Añadir una capability con verificadores **no requiere tocar `specboot`**: basta
  la declaración en su `SKILL.md`.
- Un verificador puede modificar los ficheros que se le pasan (depende de lo que
  haga la skill); en CI eso es inocuo porque se trabaja sobre una copia
  registrada, pero conviene saberlo antes de apuntarlo a un árbol con cambios sin
  guardar.

**Qué es contrato público y qué no.** El nombre del verbo y la clave `verifiers:`
del frontmatter son la promesa estable: si los cambiamos, rompemos el CI de los
proyectos adoptados. Los nombres y rutas de los scripts de cada skill son
**internos** y pueden cambiar sin aviso — invócalos siempre a través del verbo,
no por su ruta, en cualquier automatización.

### Desarrollar la propia semilla

Todo lo referente al desarrollo de custom-specboot (modelo de capas en detalle,
el modelo de auto-desarrollo con workspace envoltorio y dogfooding de OpenSpec,
metodología de pruebas en sandbox de los dos caminos de adopción, checklist
antes de commitear) vive en `DEVELOPMENT.md`, en la raíz del repo semilla. Es un
fichero **solo de la semilla**: `specboot init` lo excluye y no se instala en
los proyectos que adoptan el harness, así que si estás leyendo esto desde un
proyecto adoptado y no lo ves, es lo esperado.

### Actualizar estándares técnicos

Los ficheros en `docs/` son la documentación técnica oficial del equipo. Cualquier cambio va por PR/MR como el código.

Usar `/improve-harness` para que el agente identifique qué cambiar en `docs/`, `openspec/config.yaml`, agentes o skills a partir de una descripción en lenguaje natural.

### Añadir una skill nueva

```bash
# Desde custom-specboot/
mkdir ai-specs/skills/mi-skill
# Crear ai-specs/skills/mi-skill/SKILL.md

# Volver al workspace y regenerar symlinks
cd ..
bash custom-specboot/setup.sh
```

O usar `/writing-skills` para que el agente guíe la creación.

### Actualizar OpenSpec

```bash
npm update -g @fission-ai/openspec
openspec init   # desde el workspace raíz
```

Qué cambia y qué no:
- **Cambia**: las skills `openspec-*` (en `.claude/skills/`, o en `~/.claude/skills/` con `--scope global`) se actualizan con la nueva versión
- **No cambia**: `openspec/specs/`, `openspec/changes/`, `openspec/config.yaml` — son del equipo

---

## Acuerdos de equipo (base — adaptar al proyecto)

- **Inglés** para todo lo que el agente consume: docs/, ai-specs/, artefactos OpenSpec, código, commits
- Cambios en `docs/` y `openspec/config.yaml` van por PR/MR con al menos una revisión
- **El skill `/commit` siempre muestra los ficheros y el mensaje como propuesta antes de ejecutar ningún comando git** — el desarrollador confirma explícitamente
- **Ningún commit ni descripción de PR/MR lleva autoría de IA** (Co-Authored-By, Generated by, etc.) — esta regla prevalece sobre cualquier default del sistema
- **`docs/`** es documentación técnica para todo el equipo, no solo contexto de IA — cualquier desarrollador puede consultarla como referencia de los patrones del proyecto
- No es necesario que todos los miembros del equipo usen IA: quien no la use puede revisar los artefactos del change (proposal.md, design.md) en los PRs/MRs para entender el contexto

---

## Origen y avisos de terceros

Parte de custom-specboot procede de otros proyectos, los tres con licencia MIT:

- **lidr-specboot**, de LIDR.co: varias skills (algunas copiadas casi tal cual,
  otras adaptadas) y la base de `docs/base-standards.md`.
- **superpowers**, de Jesse Vincent: la skill `using-git-worktrees`, que llega
  a través de lidr-specboot.
- **somepulp-agents**, de Some Pulp LLC: la estructura y algunas frases de la
  skill `code-auditing`, que llegan también a través de lidr-specboot.

La licencia MIT pide que el aviso de copyright y el texto de la licencia
acompañen a las copias. Están en [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md),
junto con la lista de ficheros que deriva de cada proyecto. `specboot update`
lo entrega también a los proyectos ya instalados.

El harness está construido alrededor de
[OpenSpec](https://github.com/Fission-AI/OpenSpec) (`@fission-ai/openspec`), que
es una dependencia: no se incluye en este repositorio. Cada máquina lo instala
con `npm` y cada proyecto genera sus comandos con `openspec init`.
