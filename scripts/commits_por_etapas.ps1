# Crea commits por etapas con TU identidad de Git (historial de contribucion individual).
# Uso (en la raiz del proyecto):  powershell -ExecutionPolicy Bypass -File scripts\commits_por_etapas.ps1
# Antes configura tu identidad (una sola vez):
#   git config --global user.name  "Tu Nombre"
#   git config --global user.email "tu_correo@ejemplo.com"
$ErrorActionPreference = "Stop"
if (-not (Test-Path ".git")) { git init -b main }
function Etapa($mensaje, $rutas) {
  foreach ($r in $rutas) { if (Test-Path $r) { git add -- $r } }
  git diff --cached --quiet
  if ($LASTEXITCODE -ne 0) { git commit -m $mensaje } else { Write-Host "Sin cambios para: $mensaje" }
}
Etapa "chore: estructura base del proyecto (pom, Maven wrapper, gitignore, licencia)" @("pom.xml",".mvn","mvnw","mvnw.cmd",".gitignore","LICENSE",".env.example")
Etapa "feat: modelo de datos y repositorios JPA" @("src/main/java/com/example/comedores/model","src/main/java/com/example/comedores/repository","db/script.sql")
Etapa "feat: configuracion de Spring Security (roles, CSRF, cabeceras, limite de peticiones)" @("src/main/java/com/example/comedores/seguridad","src/main/resources/application.properties")
Etapa "feat: DTOs, validaciones y manejo de errores" @("src/main/java/com/example/comedores/dto","src/main/java/com/example/comedores/exception")
Etapa "feat: servicios de negocio y auditoria con cadena de hashes" @("src/main/java/com/example/comedores/service","src/main/java/com/example/comedores/mapper","src/main/java/com/example/comedores/config","src/main/java/com/example/comedores/ComedoresApplication.java")
Etapa "feat: controladores REST" @("src/main/java/com/example/comedores/controller")
Etapa "feat: interfaz web responsive (HTML, CSS, JS, Bootstrap local)" @("src/main/resources/static")
Etapa "ops: Docker, respaldos y script SQL de minimo privilegio" @("docker-compose.yml","Dockerfile","scripts/backup.sh","scripts/backup.ps1","scripts/restore.sh","scripts/restore.ps1","db/seguridad.sql")
Etapa "test: pruebas unitarias y script de pruebas de seguridad" @("src/test","scripts/pruebas_seguridad.ps1")
Etapa "docs: README y guia de Git" @("README.md","docs","scripts/commits_por_etapas.ps1")
git status --short
git log --oneline
