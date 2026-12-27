# Shakely — Linterna al Agitar

Aplicación nativa de Android escrita en **Kotlin + Jetpack Compose (Material 3)** que enciende y apaga la linterna LED agitando el teléfono dos veces rápido, incluso en segundo plano o con la pantalla apagada.

> **Creada por `betitogc2` • Desarrollada con IA**

## Descargar última versión (APK)

- **Descarga directa (`v1.3.0`):** **[Descargar `Shakely-v1.3.0-release.apk`](https://github.com/betitogc2/shakely/raw/main/releases/Shakely-v1.3.0-release.apk)**
- **Notas de la versión:** [GitHub Releases (`v1.3.0`)](https://github.com/betitogc2/shakely/releases/latest)

---

## Características principales

- **Detección inteligente de doble agitación con protección anti-caídas (`ShakeDetectorEngine`):** aísla la gravedad (funciona en cualquier orientación), detecta caída libre sostenida (ignora impactos y rebotes al dejar caer el celular en la cama o sillón) y exige inversión real de dirección (ida y vuelta) en una ventana de 700 ms, con enfriamiento de 1.1 s.
- **Idioma inglés y español automático:** toda la interfaz, calibrador, notificaciones y alertas siguen el idioma configurado en Android.
- **Protección de bolsillo (`ProximityPocketGuard`):** consulta el sensor de proximidad (`Sensor.TYPE_PROXIMITY`) de forma 100% local para evitar encender la linterna dentro del bolsillo o mochila (nunca bloquea el apagado si ya está encendida).
- **Segundo plano y pantalla apagada (`ShakeFlashlightService`):** servicio en primer plano (`foregroundServiceType="specialUse"`) con `PARTIAL_WAKE_LOCK` y notificación silenciosa persistente con botones rápidos para **Encender/Apagar** y **Detener**.
- **Sin permiso de cámara:** utiliza `CameraManager.setTorchMode()` y `CameraManager.TorchCallback`, manteniéndose sincronizada con los ajustes rápidos de Android.
- **Sensibilidad ajustable y calibrador interactivo:** control deslizante continuo entre 10.5 y 24.5 m/s² más un medidor en vivo ("Calibrar agitando el teléfono") que mide tu sacudida real y te sugiere el nivel ideal para guardar.
- **Apagado automático:** opciones de *Desactivado, 1 min, 3 min, 5 min y 10 min* con cuenta regresiva en vivo en la pantalla y en la notificación.
- **Vibración háptica diferenciada:** pulso corto al encender y doble pulso suave al apagar.
- **Reinicio automático (`BootReceiver`):** opción para reactivar la detección automáticamente tras reiniciar el celular.

---

## Requisitos técnicos

- **Android mínimo:** Android 8.0 (API 26)
- **Target / Compile SDK:** Android 16 (API 36)
- **Package ID:** `com.shakely.flashlight`
- **JDK:** 17+

## Cómo compilar y ejecutar

```bash
# Ejecutar pruebas unitarias (ShakeDetectorEngineTest y PocketDetectionMathTest)
./gradlew testDebugUnitTest

# Compilar APK de depuración
./gradlew assembleDebug

# Compilar Android App Bundle (.aab) y APK de producción
./gradlew bundleRelease assembleRelease
```

> **Firma de producción:** coloca tu llave de firma en `shakely-upload-key.jks` y tus credenciales en `keystore.properties` en la raíz del proyecto (ambos archivos están ignorados en `.gitignore` por seguridad):
> ```properties
> storeFile=shakely-upload-key.jks
> storePassword=TU_CONTRASEÑA
> keyAlias=shakely-upload
> keyPassword=TU_CONTRASEÑA
> ```

## Política de Privacidad (GitHub Pages)

La carpeta [`docs/`](docs/privacy-policy.html) incluye la política de privacidad lista para publicarse gratis activando **Settings → Pages → Branch: `main` / `/docs`** en GitHub.

## Créditos

Creada por **betitogc2** • Desarrollada con IA.
