# Guía de Git (contribución individual)

La evaluación revisa el historial de Git para comprobar tu contribución individual.

1. Instala Git y configura tu identidad (solo una vez):
   `git config --global user.name "Tu Nombre"` y `git config --global user.email "tu_correo@ejemplo.com"`
2. Verifica que `.env` NO se suba (ya está en `.gitignore`).
3. Opción rápida: ejecuta `scripts\commits_por_etapas.ps1` para crear commits por etapas lógicas.
   Mejor aún: haz tus propios commits pequeños cada vez que cambies algo (`git add .` y `git commit -m "mensaje"`).
4. Crea un repositorio vacío en GitHub y sube el proyecto:
   `git remote add origin https://github.com/TU_USUARIO/comedores-app.git` y `git push -u origin main`.
5. Pon la URL del repositorio en la portada del informe.

Importante: los commits deben reflejar trabajo que tú realmente revisaste y entendiste.
