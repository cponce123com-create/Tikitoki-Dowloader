# Registro de cambios

## 0.6.1

- Aviso de versión nueva: al abrir la app, o con una notificación si solo usas la ventana de compartir. «Descargar» baja el APK de tu teléfono y se instala encima. También se puede buscar desde Ajustes.
- Las descargas que fallan quedan visibles en la cola con la causa y los botones «Reintentar» y «Quitar».
- La notificación de una descarga muestra el título, se toca para abrir el archivo y tiene «Abrir» y «Compartir».
- La app abre sin la pausa de un segundo con el logo.
- Las descargas nuevas se guardan en «Descargas/Baja.pe». Las anteriores siguen en «Descargas/TikitokiDownloader» y se abren igual desde la biblioteca.

## 0.6.0

- Ventana flotante al compartir: aparece sobre TikTok, YouTube, Facebook o Instagram con «Video» y «Música». Un toque inicia la descarga sin esperar el análisis y la ventana se cierra. Las calidades con su tamaño aparecen debajo cuando están listas.
- El motor (yt-dlp) se actualiza solo: antes del primer uso, cada día y cuando una descarga falla por un motor antiguo; en ese caso la descarga se repite con el motor nuevo.
- Corregidos los pines de certificados de GitHub, que ya no coincidían con los certificados reales y bloqueaban la actualización del motor en la versión publicada.
- El motor nuevo se verifica con el SHA-256 oficial antes de instalarse y ejecutarse. Ya no usa la API de GitHub, que limita las consultas por IP en redes móviles.
- Una descarga ya no falla cuando Android rechaza la notificación por estar la app en segundo plano.
- YouTube reutiliza el reproductor ya resuelto entre la lectura de calidades y la descarga.
- Corregida la compilación de la release, que R8 detenía desde 0.5.6. La versión 0.5.6 nunca llegó a publicarse; sus cambios se incluyen aquí.

## 0.5.6

- El motor se revisa automáticamente al abrir si han pasado 24 horas, también con datos móviles. Las descargas en espera ya no bloquean la revisión.
- Si falla la carga del lector de formatos, se consultan las pistas de YouTube directamente para ofrecer video o MP3.

## 0.5.5

- Cuando no se pueden leer los formatos de un video, la hoja de descarga muestra la causa real (se puede seleccionar y copiar) además de «Vuelve a intentar».

## 0.5.4

- Si la app se cierra por un error, al volver a abrirla muestra un aviso con el informe técnico para copiarlo y enviarlo.
- Un fallo al cargar el extractor mientras se leen los formatos de un video ya no cierra la app: se muestra el error.

## 0.5.3

- Al compartir o pegar un video de YouTube, si el extractor principal no puede cargarse, se intenta el alternativo. Si tampoco se puede cargar, se muestra un error en pantalla.

## 0.5.2

- Videos compatibles por defecto: se prefiere H.264 con audio AAC en lugar de VP9, H.265 o AV1 con audio Opus, que muchos teléfonos, galerías y WhatsApp no pueden abrir. Ajuste nuevo «Videos compatibles» para elegir la máxima resolución.
- Comprobación del archivo terminado: si el teléfono no puede decodificarlo, o lleva audio Opus dentro de MP4, se descarga una versión H.264 + AAC automáticamente.
- La lista detallada de formatos muestra el códec y avisa cuando el teléfono no lo soporta.
- El reproductor prueba otro decodificador si el primero falla y explica la causa del error (códec, archivo dañado o archivo ausente).
- Las actualizaciones de yt-dlp vuelven a funcionar: una versión nueva se acepta si su hash coincide con el SHA2-256SUMS de la release oficial.
- El progreso ya no retrocede al pasar de la pista de video a la de audio.
- Corregido un cierre del reproductor de video al recibir un enlace inválido.
- Corregidos nombres con doble extensión al guardar en una carpeta elegida.

## 0.5.1

- Cifrado de las sesiones de fotos con Android Keystore y migración de sesiones importadas anteriormente.
- Aviso de privacidad antes de importar cookies, con indicaciones para eliminar la sesión y revocarla.
- Validación del hash de yt-dlp antes de ejecutar una actualización descargada.
- Firma de release mediante ejecución manual. El flujo exige CI exitoso en el commit del tag, verifica bibliotecas nativas y genera un borrador de publicación.

## 0.5.0

- Analizador de enlaces para plataformas compatibles y selección de formatos.
- Cola de descargas persistente y adaptativa con Room y WorkManager.
- Biblioteca local, reproducción de audio y video y seguimiento opcional de perfiles.
- Actualización del extractor con recuperación y diagnósticos locales.

Esta entrada describe la versión declarada en el proyecto; no certifica por sí sola un release publicado o firmado.
