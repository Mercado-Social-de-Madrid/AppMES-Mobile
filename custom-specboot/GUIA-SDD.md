# Guía de SDD con custom-specboot

Esta guía explica cómo trabajar con Spec-Driven Development usando custom-specboot: qué es el sistema, cómo fluye una feature de principio a fin, cuándo usar cada skill y cómo mantener el harness.

Para el setup inicial y la estructura del repo, ver [README.md](README.md).

---

## 1. Qué es SDD y por qué usarlo

**Spec-Driven Development** es un flujo de trabajo donde el agente de IA trabaja siempre contra artefactos escritos —propuesta, especificación, diseño, lista de tareas— en lugar de instrucciones sueltas en el chat. Antes de escribir código, el agente genera una spec que el humano revisa y aprueba. Después de implementar, esa spec queda archivada como fuente de verdad.

El beneficio no es burocrático: es que el agente mantiene coherencia a lo largo de una feature compleja. Sin artefactos escritos, cada sesión empieza de cero. Con SDD, el agente retoma el contexto leyendo los artefactos del change y continúa donde lo dejó, con las mismas decisiones técnicas que se tomaron al principio.

La otra razón clave: **los artefactos son revisables por el equipo**. Un `design.md` puede revelar un problema arquitectónico que costaría horas deshacer después de implementar. El PR/MR va acompañado de la propuesta y el diseño: cualquier miembro del equipo puede revisar el código sabiendo exactamente qué se intentaba hacer y por qué, sin necesidad de usar IA.

### Desarrollo manual y desarrollo agéntico conviven

No todo el equipo tiene que usar IA para que el sistema aporte valor. Los roles son complementarios:

- **El desarrollador que usa IA** genera los artefactos y la implementación con el flujo SDD.
- **Cualquier miembro del equipo** puede revisar el `proposal.md` y el `design.md` antes del PR/MR para dar feedback sobre el enfoque, y el código en el PR/MR como siempre.
- **Los `docs/`** son los estándares técnicos del proyecto, útiles como referencia para cualquier desarrollador independientemente de si usa IA.

La adopción puede ser gradual: si solo una persona usa IA, el resto del equipo se beneficia de los artefactos (mejor contexto en los PRs/MRs) y de los `docs/` (estándares escritos y mantenidos).

---

## 2. Los dos componentes del sistema

### OpenSpec (externo — Fission-AI)

[OpenSpec](https://github.com/Fission-AI/OpenSpec) es el motor de workflow. Proporciona:
- Las skills `/openspec-propose`, `/openspec-apply-change`, `/openspec-sync-specs`, `/openspec-archive-change` (y `/openspec-explore`, `/openspec-update-change`). Desde OpenSpec 2.0 solo hay skills; los comandos `/opsx:*` eran de la 1.x
- El formato estándar de los artefactos (`proposal.md`, `specs/`, `design.md`, `tasks.md`)
- La lógica de aplicar tareas una a una y actualizar el estado

OpenSpec se instala con npm y no se modifica.

### custom-specboot (propio — tu equipo)

Es el harness del proyecto. Proporciona el contexto específico que OpenSpec no puede conocer:
- **`docs/`** — Estándares técnicos del proyecto: patrones del framework, convenciones de la API, modelo de datos. El agente los carga como contexto en cada sesión; cualquier desarrollador puede consultarlos como referencia.
- **`ai-specs/agents/`** — Roles especializados por área (backend, frontend, devops). El agente adopta el rol correcto según el tipo de tarea.
- **`ai-specs/skills/`** — Capacidades reutilizables invocables con `/nombre`.
- **`openspec/config.yaml`** — Le dice a OpenSpec qué reglas aplicar al generar artefactos para este proyecto.

custom-specboot se mantiene como cualquier otro repo del proyecto: cambios por PR/MR, revisión del equipo.

---

## 3. El flujo completo de una feature

```
/enrich-us <descripción>        → Opcional — enriquece la idea antes de proponer
/openspec-propose <descripción>     → Genera proposal + specs + design + tasks
   👤 REVISAR artefactos        → ¿El scope es correcto? ¿El diseño tiene sentido?
/openspec-apply-change <change>            → Implementa tarea a tarea, ejecuta tests
   👤 PROBAR resultado          → Pruebas locales, revisar la implementación
   /refine-change (si hay gaps) → Actualiza artefactos y relanza apply
/adversarial-review <change>    → Revisión crítica independiente
   👤 REVISIÓN FINAL            → ¿Cumple la spec? ¿Hay issues críticos?
/commit                         → Propuesta (ficheros + mensaje) → 👤 CONFIRMAR → commit + PR/MR
   👤 CODE REVIEW del equipo    → PR/MR abierto
/openspec-archive-change <change>          → Delta specs → openspec/specs/ — change completado
```

### Fase por fase

**`/enrich-us`** — Opcional pero recomendable cuando la descripción inicial es vaga. El agente hace preguntas para clarificar scope, casos extremos y criterios de aceptación antes de generar la spec. Evita propuestas que hay que rechazar y relanzar.

**`/openspec-propose`** — El agente genera cuatro artefactos en `openspec/changes/<nombre>/`:
- `proposal.md` — Qué se construye, qué repos afecta, qué queda fuera
- `specs/` — Requisitos y criterios de aceptación
- `design.md` — Decisiones técnicas, diagramas de flujo y datos
- `tasks.md` — Lista de tareas ordenadas y ejecutables

**Revisar artefactos** — Este es el punto de control más importante. Antes de implementar, verificar: ¿El proposal identifica correctamente los repos afectados? ¿El design.md tiene sentido con la arquitectura del proyecto? ¿Las tasks son realizables? Si algo no cuadra, corregirlo ahora cuesta segundos; corregirlo después de implementar cuesta horas.

**`/openspec-apply-change`** — El agente implementa las tareas una a una, ejecuta los tests que puede y actualiza `tasks.md` marcando el progreso. Puede necesitar varias sesiones para changes grandes.

**Probar el resultado** — Cuando apply termina, el humano revisa la implementación y ejecuta las pruebas que requieren contexto local. Si se detectan gaps en la spec o en las tareas, usar `/refine-change`.

**`/refine-change`** — Se usa *después* de que apply termina, al probar. Describe el gap en lenguaje natural; el skill identifica qué artefacto actualizar (tasks.md, specs, design.md o proposal.md) sin que tengas que especificarlo. Después de actualizar los artefactos, relanzar apply para implementar lo que faltaba.

**`/adversarial-review`** — Revisión crítica independiente buscando problemas que no están en los artefactos.

**`/commit`** — Presenta los ficheros en scope y el mensaje de commit propuesto. El skill **espera confirmación explícita del desarrollador antes de ejecutar ningún comando git**. Si el mensaje o el scope no cuadran, se puede pedir un cambio y el skill vuelve a proponer. Una vez confirmado, ejecuta `git commit`, `git push` y crea el PR/MR con el CLI correspondiente (GitHub o GitLab, según la sección `Git & Platform` de `project-standards.md`; la primera vez lo detecta y lo deja persistido ahí). Los commits nunca llevan autoría de IA (Co-Authored-By, Generated by…).

**`/openspec-archive-change`** — Una vez el PR/MR está mergeado, archiva las delta specs en `openspec/specs/`. Ese conocimiento queda disponible como contexto para futuros changes del mismo área.

---

## 4. Features cross-repo: el patrón base

Cuando una feature abarca varios repos, OpenSpec lo maneja con un único change que tiene artefactos unificados. El `tasks.md` se estructura por repo:

```markdown
## 0. Setup
- [ ] 0.1 Crear rama `feature/nombre` en [repo-1], [repo-2], [repo-3]

## 1. [Repo-1: backend] — trabajar en [repo-1]/
- [ ] 1.1 Implementar [componente A]
- [ ] 1.2 Tests unitarios
- [ ] 1.3 Verificación manual

## 2. [Repo-2: frontend] — trabajar en [repo-2]/
- [ ] 2.1 [Actualizar cliente si hay cambios de API]
- [ ] 2.2 Implementar [componente B]
- [ ] 2.3 Tests E2E

## N+5. Actualizar docs/
- [ ] Ejecutar /update-docs si el change introduce o modifica patrones técnicos
```

Claves del patrón:
- El **Step 0** crea la misma rama en todos los repos afectados antes de tocar código
- Cada sección especifica el directorio de trabajo explícitamente
- Cualquier paso que depende de otro repo va después del paso que lo genera

---

## 5. Skills: cuándo usar cada una

| Skill | Qué hace | Cuándo usarla |
|-------|----------|---------------|
| `/init-custom-specboot` | Detecta el stack del proyecto y rellena docs/, agentes, config y entry points (con checkpoint de confirmación) | Al incorporar el harness a un proyecto existente, y para refrescarlo cuando el stack evoluciona |
| `/enrich-us` | Hace preguntas para enriquecer una idea vaga | Antes de `/openspec-propose`, si la descripción es incompleta o el scope no está claro |
| `/refine-change` | Actualiza los artefactos del change activo (tasks.md, specs, design, proposal) | Después de apply, al probar y detectar gaps. Describe el problema en lenguaje natural |
| `/improve-harness` | Mejora el propio harness (docs/, config.yaml, agentes, skills) | Al detectar fricción sistémica: algo que debería ser autónomo requirió intervención manual |
| `/adversarial-review` | Revisión crítica independiente de la implementación | Antes de archivar, siempre. Busca lo que el agente que implementó no cuestionó |
| `/commit` | Propone commit (ficheros + mensaje) → espera confirmación → commit + PR/MR. Sin autoría de IA. | Al finalizar la implementación y las pruebas |
| `/update-docs` | Actualiza `docs/` cuando la implementación introduce o cambia un patrón | Cuando el change añade algo que otros deberían saber para futuras features |
| `/show-spec-working` | Demo en vivo de una spec: navegador real vía `playwright/` (frontend) o curl (API) | Al querer verificar o mostrar visualmente que una feature funciona |
| `/ui-verify` | Ejercita los flujos implementados en un navegador real (Playwright headless) y reporta con evidencia: aria snapshots + capturas | Tras implementar UI — el build prueba que compila, esto prueba que funciona. Requiere `playwright/.env` y el hook `login.js` si la app tiene login |
| `/web-capture` | Captura páginas web (PNG + snapshot de accesibilidad en texto) como material de análisis fechado y citable; propone su encaje en bundles OKF | Consultoría/documentación: analizar o documentar páginas web públicas. No requiere configuración |
| `/explain` | Explica conceptos con modelos mentales y quiz de verificación | Cuando el equipo quiere entender algo en profundidad, no solo desbloquearse |
| `/meta-prompt` | Reescribe un prompt con best practices de prompt engineering | Al querer mejorar la calidad de un skill o prompt existente |
| `/code-auditing` | Auditoría de calidad de código (complejidad, patrones, deuda técnica) | Antes de releases importantes o revisiones de deuda técnica planificadas |
| `/using-git-worktrees` | Crea un worktree git aislado para trabajar en paralelo | Para features largas que no quieres tener en la rama de trabajo habitual |
| `/writing-skills` | Crea o modifica skills en `ai-specs/skills/` | Al añadir una nueva capacidad al harness |
| `/okf-bundle` | Regenera `index.md` y `log.md` de un bundle de conocimiento y ejecuta el checklist de conformidad OKF | Tras añadir, editar o eliminar un concepto en un bundle que sigue `docs/knowledge-format.md` |
| `/xlsx-workbook` | Crea, modifica y verifica libros `.xlsx`: recálculo con motor real, inserción/borrado de filas y columnas sin romper referencias, ingesta de CSV/TSV a tabla tipada, y aserciones de valores esperados | Cuando el entregable es una hoja de cálculo, o hay que editar una existente. Requiere LibreOffice, `python3-uno` y `openpyxl` (la skill los detecta) |

### La diferencia entre `/refine-change` e `/improve-harness`

- **`/refine-change`** arregla *este change*: actualiza los artefactos del change activo para reflejar algo que se descubrió durante la implementación o las pruebas.
- **`/improve-harness`** evita que el problema se repita en *futuros changes*: actualiza los docs/, el config.yaml, los agentes o las skills para que el sistema sea más autónomo la próxima vez.

Ambos pueden usarse tras detectar un gap. Si el gap es solo de este change, `/refine-change`. Si revela un patrón que el harness debería conocer, también `/improve-harness`.

---

## 6. Testing: qué prueba el agente y qué prueba el humano

La regla general: el agente ejecuta lo que puede sin intervención humana; lo que requiere contexto externo o acceso a infraestructura específica lo documenta y espera.

### Qué puede hacer el agente de forma autónoma

- Ejecutar la suite de tests del proyecto (`pytest`, `npm test`, etc.) si el entorno local está configurado
- Ejecutar curl para verificar endpoints de la API arrancada localmente
- Navegar la webapp en un navegador real (`/ui-verify`, Playwright headless) para verificar comportamiento frontend
- Crear el PR/MR con el CLI correspondiente (GitHub o GitLab, autodetectado)

### Qué hace el humano

- Operaciones que requieren infraestructura específica del equipo (K8s, cloud, servicios externos)
- Verificación E2E en entornos de staging o preproducción
- Confirmación del commit/PR antes de que el agente ejecute git

El agente documenta los pasos manuales con el comando exacto y el resultado esperado. El humano los ejecuta y reporta el resultado.

```markdown
- [ ] [PASO MANUAL] <comando exacto>
      # Verificar: <qué comprobar y resultado esperado>
```

### Verificación sin agente: `specboot verify`

Hay un tercer caso que no es "el agente prueba" ni "el humano prueba": la
comprobación que debe correr **sin nadie en el bucle** — en CI, en un hook de
pre-commit, en un cron. Ahí no hay quien cargue una skill ni quien lea su
SKILL.md, y precisamente ahí es donde más importa que la verificación se ejecute
de verdad y no se narre.

Para eso está `specboot verify`, el punto de entrada genérico del harness:

```bash
bash custom-specboot/specboot verify                      # lista qué hay, no ejecuta nada
bash custom-specboot/specboot verify okf-bundle docs/     # ejecuta los verificadores de la skill
bash custom-specboot/specboot verify xlsx-workbook modelo.xlsx   # puerta de recálculo + aserciones
```

Sale `0` si todo pasó, `1` si algún verificador falló, y `2` si el verbo no pudo
hacer su trabajo (skill desconocida, sin verificadores, ruta declarada
inexistente, frontmatter ilegible). Un verificador que no arranca cuenta como
fallo: lo no verificado no está verificado. Eso hace que valga como gate de CI
sin envolverlo en lógica adicional — una línea en el pipeline basta.

**Cómo enchufa una capability.** Una skill declara sus verificadores como datos en
el frontmatter de su `SKILL.md` (rutas relativas a la carpeta de la skill):

```yaml
verifiers:
  - scripts/check_conformance.sh
```

Eso es todo: no hay que tocar `specboot` ni añadir un verbo por capability. Solo
se ejecuta lo declarado — un script auxiliar en `scripts/` que no esté en la lista
nunca se ejecuta. Los argumentos que pases van tal cual a todos los verificadores
de esa skill, interpretados desde la raíz del proyecto. El nombre del verbo y la
clave `verifiers:` son contrato público (los usa tu CI); las rutas concretas de
los scripts de cada skill son internas — invoca siempre a través del verbo.

Wiring de CI/hooks: cada proyecto decide el suyo, el harness no lo genera.

[FILL IN: adaptar esta sección al flujo de testing específico del proyecto]

---

## 7. Adaptar custom-specboot al proyecto

Este es el trabajo de onboarding que convierte el harness genérico en el harness de tu proyecto. Hacerlo bien es lo que determina la calidad de los artefactos que generará OpenSpec.

**La forma automatizada es la skill `/init-custom-specboot`**: detecta el stack de los repos, te lo muestra para confirmar y rellena todo (docs/, agentes, `config.yaml`, entry points). El resto de esta sección describe qué hace por debajo y en qué orden, útil si prefieres revisarlo o hacerlo a mano.

### Qué personalizar y en qué orden

1. **`openspec/config.yaml`** — Empieza aquí. Añade el nombre del proyecto, la lista de repos con sus stacks y los invariantes técnicos críticos. Este fichero se inyecta en cada prompt de OpenSpec.

2. **`docs/backend-standards.md`** y **`docs/frontend-standards.md`** — Rellena los placeholders con los patrones reales de tu stack. Cuanto más específico, mejor: no "usa PostgreSQL" sino "modelos con SQLAlchemy declarativo, migraciones con Alembic, nunca raw SQL".

3. **`docs/data-model.md`** — Las entidades principales, sus campos clave y las relaciones entre ellas. El agente lo consulta cada vez que toca datos.

4. **`docs/openspec-tasks-mandatory-steps.md`** — Añade los pasos específicos de tu stack: regeneración de cliente, pasos de migración, comandos de verificación.

5. **`ai-specs/agents/`** — Una vez tienes los docs rellenos, pídele al agente que adapte cada agente al stack real. Los agentes son quienes ejecutan el trabajo; sin contexto de stack, son genéricos.

6. **`CLAUDE.md`** (y `AGENTS.md`, `GEMINI.md`, `codex.md`) — Rellena la descripción del proyecto, la estructura de repos y los comandos básicos para arrancar el proyecto.

### Señal de que el harness está bien calibrado

- El proposal de una feature menciona los patrones específicos del proyecto (ORM, framework de auth, etc.) sin que hayas tenido que explicarlos
- El `tasks.md` generado tiene el Step 0 con ramas en todos los repos afectados y los mandatory steps de testing para tu stack
- El agente selecciona el agente correcto (backend-developer vs frontend-developer) según el tipo de tarea
- Cuando pides `/improve-harness` con una descripción de un gap, el agente identifica el fichero correcto sin que tengas que decírselo

---

## 8. Mantener y mejorar el harness

### Propagar mejoras de la semilla (`specboot update`)

El harness está separado en dos capas: **harness** (reutilizable, actualizable) y
**proyecto** (tuya, intocable) — ver la clasificación en `specboot.manifest`.
Cuando la semilla custom-specboot mejora, trae esos cambios con:

```bash
bash custom-specboot/specboot update
```

Sobrescribe solo la capa harness (skills, `setup.sh`, core genérico) y deja
intacta la capa proyecto (`config.yaml`, docs de stack, agentes, entry points).
Nunca edites ficheros de la capa harness por-proyecto: `update` los sobrescribiría.
Tus añadidos van a `project-standards.md`, `project-mandatory-steps.md`, los docs
de stack y `config.yaml`.

### Actualizar estándares técnicos (`docs/`)

Los ficheros en `docs/` son la documentación técnica oficial del equipo. Un cambio en los estándares va por PR/MR como cualquier cambio de código.

Para identificar qué actualizar sin tener que saber el fichero exacto: usar `/improve-harness` con una descripción en lenguaje natural del gap detectado.

### Añadir una skill nueva

```bash
# Desde custom-specboot/
mkdir ai-specs/skills/mi-skill
# Crear ai-specs/skills/mi-skill/SKILL.md

# Desde el workspace, regenerar symlinks
bash custom-specboot/setup.sh
```

O usar `/writing-skills` para que el agente guíe la creación del SKILL.md con la estructura correcta.

### Actualizar OpenSpec cuando evoluciona

```bash
npm update -g @fission-ai/openspec
openspec init   # desde el workspace raíz
```

Qué cambia y qué no:
- **Cambia**: las skills `openspec-*` (en `.claude/skills/`, o en `~/.claude/skills/` con `--scope global`) se actualizan con la nueva versión
- **No cambia**: `openspec/specs/`, `openspec/changes/`, `openspec/config.yaml` — son tuyos

Antes de actualizar en un workspace activo, revisar el [changelog de OpenSpec](https://github.com/Fission-AI/OpenSpec/) para ver si hay cambios en el formato de artefactos que requieran adaptar `config.yaml`.

### Señales de que hay que afinar el harness

- **El proposal habla de tecnologías que no usas** → el contexto del agente no es suficientemente específico. Revisar `docs/` y `openspec/config.yaml`.
- **Los artefactos generados son genéricos** → revisar `openspec/config.yaml`, especialmente `rules:` y el bloque `context:`.
- **El agente no sabe cómo probar algo** → añadir el procedimiento en `docs/` y un paso obligatorio en `docs/openspec-tasks-mandatory-steps.md`. Usar `/improve-harness`.
- **Tuviste que explicar algo manualmente que debería estar en el harness** → señal clara de que hay que usar `/improve-harness`. Si lo explicaste en el chat para este change, estará en el contexto de esta sesión pero no en la siguiente.
- **El agente ejecutó `git commit` sin esperar confirmación** → recordar al agente que debe presentar la propuesta y esperar "ok" explícito. Si el patrón se repite, usar `/improve-harness` para reforzar la regla.

---

## 9. Formato de conocimiento: la convención OKF

Cuando un proyecto (o parte de él) es principalmente conocimiento curado — análisis,
guías, notas de diseño, un `docs/` extenso — el harness provee una convención
adicional: **OKF** (Open Knowledge Format), documentada en
`custom-specboot/docs/knowledge-format.md`.

**¿Qué es un bundle?** Un directorio (o un repo entero) cuyos ficheros markdown
siguen la convención: cada fichero no reservado ("concepto") lleva frontmatter YAML
con, como mínimo, un campo `type` no vacío, más `title`, `description`, `tags` y
`timestamp` recomendados. Dos ficheros reservados, `index.md` y `log.md`, actúan
como catálogo y como historial cronológico respectivamente.

**¿Cuándo usarla?** Cuando el valor del repo (o de un subdirectorio) es el
conocimiento en sí, no el código — típicamente un repo documental como este mismo
lab, o un árbol `docs/` grande dentro de un proyecto de software. No tiene sentido
aplicarla a código fuente ni a artefactos de OpenSpec.

**Lo que aporta:**
- **Disclosure progresivo**: un `index.md` catalogado por `type` permite a un
  agente (o a una persona) decidir qué abrir sin cargar todo el repo en contexto.
- **Enlaces normalizados**: forma canónica `[texto](/ruta.md)` (absoluta relativa
  al bundle), la misma en todo el ecosistema OKF y legible en GitHub/GitLab.
- **Checklist de conformidad ejecutable**: tres comprobaciones (definidas en
  `docs/knowledge-format.md` §6) que detectan `[[wikilinks]]`, enlaces relativos
  residuales, y frontmatter mal formado o sin `type`. Se ejecutan como paso
  **independiente** de quien redactó el contenido — nunca autocertificado por el
  mismo agente que escribió el concepto — y vienen ya como script:
  `bash custom-specboot/specboot verify okf-bundle <raíz-del-bundle>` (ver §6,
  "Verificación sin agente").

**Skill de mantenimiento**: `/okf-bundle` regenera `index.md` y `log.md`, y corre
el checklist de conformidad. Es bookkeeping y validación, no autoría: no decide la
taxonomía de `type` ni redacta el contenido de un concepto — eso es una decisión de
capa proyecto, propia de cada repo adoptante.

La convención se propaga vía `specboot update` (capa harness) igual que cualquier
otra mejora del harness; los valores de `type`, `tags` y frontmatter concretos que
cada proyecto define son capa proyecto y `update` nunca los toca.

---

## 10. Hojas de cálculo: la convención `spreadsheet-format`

Cuando el entregable de una tarea es una **hoja de cálculo** —modelos de precios,
catálogos, cuadros de puntuación, presupuestos— el harness provee una convención
propia, `custom-specboot/docs/spreadsheet-format.md`, y una skill que la ejecuta,
`/xlsx-workbook`.

**El problema que resuelve.** Una hoja de cálculo estropeada no avisa. Un libro
al que se le insertó una columna en la hoja que otra referencia con un rango fijo
(`$S$2:$S$300`) abre perfectamente, muestra números y se imprime: simplemente
están mal. Esa es una avería real que motivó la convención, no un supuesto.

**Cuándo usarla.** En consultoría y documentación, siempre que se produzca o se
modifique un `.xlsx` — incluido el caso frecuente de partir de un CSV/TSV
entregado por el cliente en vez de un libro existente.

**Las cinco reglas** (la convención las define; la skill las aplica):

- **Puerta de recálculo**: ningún libro está terminado hasta que un motor real
  recalcula sus fórmulas y alguien lee el resultado. Tres desenlaces que no se
  confunden entre sí: limpio, con errores, y *no se pudo recalcular* — este
  último nunca cuenta como aprobado.
- **Fórmulas, no valores**: lo que el libro debe calcular se guarda como fórmula,
  y los parámetros de negocio viven en celdas etiquetadas que las fórmulas
  referencian, no incrustados como literales.
- **Referencias robustas**: las fórmulas que cruzan hojas no dependen de letras
  de columna ni de rangos de tamaño fijo. Referencias estructuradas de tabla
  (recomendado) o rangos con nombre (equivalente aceptado).
- **Reversibilidad**: antes de cada edición estructural se toma una copia
  recuperable y se dice dónde está.
- **Verificación semántica**: un recálculo sin errores prueba que las fórmulas
  evalúan, no que sean correctas. Hay que afirmar valores esperados en celdas
  clave, en un fichero, ejecutado y leído — nunca narrado por el agente que
  escribió el libro.

**El reparto de motores** es la decisión técnica que conviene conocer: `openpyxl`
escribe valores, fórmulas, estilos, tablas y validaciones; **todo lo que cambia
la forma de la cuadrícula** (insertar o borrar filas y columnas) va por
LibreOffice vía UNO, porque `openpyxl` mueve las celdas y deja fórmulas,
validaciones y rangos con nombre apuntando a las coordenadas antiguas.

**Estilo: capa proyecto.** La convención fija el *contrato* (cada proyecto
declara su tipografía y un color por rol de celda: entrada editable, fórmula,
referencia entre hojas, cabecera, bordes) y ningún valor concreto. Esos valores
van en `## Spreadsheet Conventions` de `docs/project-standards.md`, que es capa
proyecto y `specboot update` nunca sobrescribe. Y al editar un libro existente,
las convenciones de ese fichero mandan sobre las del proyecto.

**Dependencias externas, declaradas y no empaquetadas**: LibreOffice (`soffice`),
`python3-uno` y `openpyxl`. La skill las prueba antes de operar y falla nombrando
la que falte — nunca degrada a producir un libro sin verificar. Instalación y
comprobación en el paso **f)** de `README.md` § "Adaptar el harness".

**Sin agente en el bucle**: `bash custom-specboot/specboot verify xlsx-workbook
<libro.xlsx>` corre la puerta de recálculo, las aserciones (del sidecar
`<libro>.assertions.json`) y el linter de referencias (ver §6).
