# Android Media Cleanup App - Especificación de Proyecto

## Objetivo

Desarrollar una aplicación Android nativa utilizando Android Studio y Kotlin para revisar rápidamente fotografías y videos almacenados en el dispositivo, utilizando una interfaz inspirada en Tinder.

El usuario podrá deslizar cada elemento multimedia hacia la izquierda o hacia la derecha:

* Deslizar a la izquierda → Enviar a papelera.
* Deslizar a la derecha → Conservar.

La aplicación debe permitir revisar grandes cantidades de contenido de manera rápida y fluida.

---

# Requisitos funcionales

## Acceso a medios

La aplicación debe:

* Detectar automáticamente imágenes y videos almacenados en el dispositivo.
* Utilizar MediaStore como fuente principal.
* Solicitar únicamente los permisos necesarios según la versión de Android.
* Ser compatible con Android 11+.
* Adaptarse correctamente a Android 13 y Android 14.

---

## Navegación tipo Tinder

La pantalla principal mostrará:

* Una tarjeta principal con la imagen o video actual.
* Parte de la siguiente tarjeta visible detrás.
* Un contador indicando:

  * Elementos revisados.
  * Elementos restantes.
  * Elementos enviados a papelera.

El comportamiento será:

### Swipe derecha

Acción:

* Mantener archivo.
* Animación de salida hacia la derecha.
* Cargar siguiente elemento.

### Swipe izquierda

Acción:

* Enviar archivo a papelera.
* Animación de salida hacia la izquierda.
* Cargar siguiente elemento.

---

## Animaciones

Las animaciones deben sentirse similares a Tinder.

Durante el arrastre:

* La tarjeta debe desplazarse horizontalmente.
* La tarjeta debe rotar ligeramente alrededor de su centro.
* La rotación debe aumentar gradualmente con la distancia del arrastre.
* Debe existir interpolación suave.

Mientras se arrastra:

* Debe verse la siguiente tarjeta detrás.
* La siguiente tarjeta debe escalar levemente para dar sensación de profundidad.
* La siguiente tarjeta debe acercarse gradualmente a medida que la tarjeta actual se mueve.

Al liberar:

* Si supera el umbral:

  * Animación de expulsión fuera de pantalla.
* Si no supera el umbral:

  * Regreso elástico al centro.

Objetivo UX:

* 60 FPS estables.
* Sin saltos ni parpadeos.
* Animaciones aceleradas por hardware.

---

## Soporte de imágenes

Las imágenes deben:

* Cargarse mediante Coil.
* Ajustarse a la pantalla manteniendo proporciones.
* Soportar:

  * JPEG
  * PNG
  * WEBP
  * HEIC

---

## Soporte de videos

Los videos deben:

* Reproducirse automáticamente al mostrarse.
* Comenzar en mute.
* Tener reproducción en loop.

Controles mínimos:

* Botón mute/unmute.
* Indicador visual del estado de audio.

Tecnología recomendada:

* ExoPlayer (Media3).

Formatos:

* MP4
* MOV
* MKV
* WEBM

---

# Sistema de papelera

## Comportamiento deseado

Los archivos NO deben eliminarse inmediatamente.

Al enviarlos a papelera:

### Opción preferida

Utilizar la papelera nativa de Android mediante:

MediaStore.createTrashRequest()

cuando esté disponible.

### Opción alternativa

Si la versión de Android no lo permite:

* Mantener un registro interno de elementos marcados.
* Permitir restaurarlos posteriormente.
* Nunca eliminar permanentemente sin confirmación explícita.

---

## Papelera de la aplicación

Crear una sección:

"Papelera"

que permita:

* Ver todos los elementos enviados.
* Restaurar elementos individuales.
* Restaurar todos.
* Vaciar papelera.

---

# Botón Deshacer

Siempre visible después de cada swipe.

Comportamiento:

* Recupera el último elemento enviado a papelera.
* Devuelve la tarjeta al stack visual.
* Restaura también el estado de la UI.

Opcional:

* Snackbar con acción UNDO.

---

# Rendimiento

La aplicación debe:

* Manejar bibliotecas con miles de fotos.
* No cargar todos los archivos simultáneamente.
* Utilizar paginación.
* Precargar:

  * elemento actual
  * siguiente
  * siguiente del siguiente

Evitar:

* OutOfMemory.
* Bloqueos de UI.
* GC excesivo.

---

# Arquitectura

Utilizar:

* Kotlin
* Jetpack Compose
* MVVM
* StateFlow
* Coroutines
* Hilt

Capas:

## data

* MediaRepository
* TrashRepository

## domain

* Casos de uso

## presentation

* ViewModels
* Compose Screens

---

# Pantallas

## Splash

Carga inicial.

---

## Review Screen

Pantalla principal.

Contiene:

* Tarjeta actual.
* Vista previa de siguiente tarjeta.
* Indicadores.
* Botón deshacer.
* Acceso a papelera.

---

## Trash Screen

Contiene:

* Grid de elementos eliminados.
* Restauración individual.
* Restauración masiva.
* Vaciado de papelera.

---

## Settings

Opcional.

Configuraciones:

* Reproducción automática.
* Audio automático.
* Tamaño de caché.
* Sensibilidad del swipe.

---

# Persistencia

Utilizar Room para almacenar:

* Historial de revisiones.
* Elementos enviados a papelera.
* Configuración de usuario.

---

# Dependencias recomendadas

* Jetpack Compose
* Navigation Compose
* Hilt
* Room
* Coil
* Media3 ExoPlayer
* Accompanist (si es necesario)
* Kotlin Coroutines

---

# Criterios de aceptación

La aplicación será considerada terminada cuando:

1. Muestre imágenes y videos desde MediaStore.
2. Permita swipe izquierda y derecha.
3. Muestre la siguiente tarjeta detrás de la actual.
4. Tenga animaciones fluidas con rotación.
5. Reproduzca videos automáticamente.
6. Permita activar/desactivar sonido.
7. Disponga de botón deshacer.
8. Utilice papelera nativa de Android cuando sea posible.
9. Posea una pantalla de papelera funcional.
10. Mantenga 60 FPS en dispositivos modernos.
11. Compile sin errores en Android Studio actual.
12. Siga arquitectura MVVM con Jetpack Compose.

---

# Entregables esperados

El agente debe generar:

* Proyecto Android Studio completo.
* Gradle Kotlin DSL.
* Código documentado.
* README.md con instrucciones de compilación.
* Arquitectura modular y mantenible.
* Sin código experimental ni dependencias obsoletas.

Prioridad máxima: fluidez de uso y velocidad para clasificar miles de imágenes rápidamente.
