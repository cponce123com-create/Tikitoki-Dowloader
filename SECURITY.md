# Seguridad

## Versiones

Hasta que exista una política de soporte por versión, solo se investigarán correcciones sobre la rama principal actual. Una compilación de depuración no se considera un lanzamiento de producción.

## Informar una vulnerabilidad

No publiques credenciales, enlaces privados, archivos personales ni instrucciones de explotación en incidencias públicas. Usa el canal de aviso privado de seguridad del repositorio en GitHub, si está habilitado. Si no aparece, solicita al mantenedor un canal privado antes de compartir detalles sensibles mediante una incidencia pública sin información confidencial.

Incluye la versión o commit, dispositivo y versión de Android, pasos mínimos de reproducción, impacto y registros anonimizados. Nunca adjuntes cookies, tokens o archivos personales. El mantenedor debe confirmar la recepción por el mismo canal y coordinar la divulgación cuando exista una corrección o mitigación; no se promete un plazo específico.

## Para mantenedores

Revisar permisos y enlaces entrantes, integridad y origen de dependencias y actualizaciones del extractor, límites de datos, almacenamiento y licencias antes de cada publicación. No incluir claves de firma, tokens ni secretos en el repositorio o en los registros de CI.

## Actualizaciones de yt-dlp

La aplicación descarga yt-dlp solo desde la release estable oficial (`github.com/yt-dlp/yt-dlp/releases/latest`) y compara su SHA-256 con el `SHA2-256SUMS` de esa misma release **antes** de instalarlo y de ejecutarlo (`EngineRelease`, `EngineUpdater`). Si el hash no coincide, se descarta. Si el motor nuevo no arranca, `ExtractorRollback` restaura el anterior.

Esta verificación detecta descargas dañadas o alteradas en tránsito. Como el hash y el archivo vienen del mismo origen, no protege si la propia cuenta de yt-dlp en GitHub fuera comprometida.

Las conexiones a GitHub exigen una de las autoridades raíz listadas en `network_security_config.xml`. El workflow **Vigilar motor** compara cada día esos pines con los certificados reales; si falla, los usuarios dejarán de recibir motores nuevos y hay que publicar una versión con los pines corregidos. Los APK de depuración no aplican los pines, por lo que ese fallo solo se ve en la versión publicada.
