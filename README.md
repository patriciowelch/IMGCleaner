# IMGCleaner

Aplicación Android para limpiar tu galería de fotos y videos rápidamente mediante una interfaz tipo Tinder.

## Requisitos

- Android Studio Hedgehog 2023.1.1+ (o más reciente)
- Android SDK 35 (compileSdk)
- minSdk 30 (Android 11)
- JDK 11+

## Compilación

### Desde Android Studio

1. Abre Android Studio
2. Selecciona **File → Open** y navega a esta carpeta
3. Espera a que Gradle sincronice las dependencias
4. Pulsa **Run ▶** o `Shift+F10`

### Desde línea de comandos

```bat
gradlew.bat assembleDebug
```

El APK de salida estará en:
```
app/build/outputs/apk/debug/app-debug.apk
```

## Arquitectura

```
app/src/main/java/com/imgcleaner/
├── data/
│   ├── db/           → Room (TrashEntity, TrashDao, AppDatabase)
│   ├── model/        → MediaItem, MediaType
│   └── repository/   → MediaRepository, TrashRepository
├── domain/
│   └── usecase/      → GetMediaItemsUseCase, TrashItemUseCase, RestoreItemUseCase
├── presentation/
│   ├── review/       → ReviewScreen + ReviewViewModel (swipe principal)
│   ├── trash/        → TrashScreen + TrashViewModel
│   ├── splash/       → SplashScreen
│   ├── permission/   → PermissionScreen
│   └── video/        → VideoPlayer (ExoPlayer)
├── di/               → DatabaseModule (Hilt)
├── navigation/       → NavGraph
└── ui/theme/         → Color, Theme
```

## Funcionalidades

- Swipe derecha = conservar, swipe izquierda = papelera
- Animaciones fluidas con rotación tipo Tinder (60 FPS)
- Reproducción automática de videos con botón mute/unmute
- Botón deshacer siempre visible
- Papelera con restauración individual y masiva
- Vaciado de papelera usando `MediaStore.createDeleteRequest` (Android 11+)
- Paginación: carga 50 elementos a la vez con precarga automática
- Compatible con Android 11, 12, 13 y 14+
