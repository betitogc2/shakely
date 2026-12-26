# Textos listos para copiar en Google Play Console — Shakely

## 1. Ficha de la tienda (Español - Latinoamérica / España)

- **Nombre de la app (máx. 30 caracteres):**
  `Shakely - Linterna al Agitar` *(28 caracteres)*

- **Descripción breve (máx. 80 caracteres):**
  `Enciende y apaga la linterna agitando tu celular, incluso con pantalla apagada.` *(79 caracteres)*

- **Descripción completa:**
  > Enciende tu linterna al instante sin desbloquear el teléfono ni buscar botones en la oscuridad. Con **Shakely**, solo agita tu celular dos veces rápido para encender o apagar el flash LED, incluso en segundo plano o con la pantalla apagada.
  >
  > **Funciones principales:**
  > • **Doble agitación inteligente:** filtra la gravedad y evita encendidos accidentales al caminar.
  > • **Protección de bolsillo:** utiliza el sensor de proximidad para evitar que la linterna se encienda dentro del bolsillo o mochila.
  > • **Funciona con la pantalla apagada:** servicio ligero en primer plano con controles rápidos directamente desde la notificación.
  > • **Sensibilidad ajustable:** configura qué tan fuerte o suave deseas agitar tu dispositivo.
  > • **Apagado automático para ahorrar batería:** elige 1, 3, 5 o 10 minutos con cuenta regresiva visible.
  > • **Vibración háptica:** confirmación táctil diferenciada al encender y apagar.
  > • **Privacidad total:** sin anuncios, sin cuenta, sin internet y sin solicitar permiso de cámara.

---

## 2. Seguridad de datos (Data Safety)

- ¿Tu app recopila o comparte alguno de los tipos de datos de usuario obligatorios? → **No**
- Todo se procesa y guarda localmente en el dispositivo (`SharedPreferences`).

---

## 3. Declaración de Servicio en Primer Plano (`FOREGROUND_SERVICE_SPECIAL_USE`)

Cuando Play Console pida justificar `specialUse`:

- **Explicación (puedes pegarla tal cual):**
  > Shakely utiliza un servicio en primer plano (`specialUse`) únicamente cuando el usuario activa la opción "Detección al agitar". El servicio escucha el acelerómetro del dispositivo de forma continua para detectar un gesto de doble agitación y encender o apagar la linterna LED (`CameraManager.setTorchMode`), incluso cuando la app está en segundo plano o la pantalla está apagada. Muestra una notificación persistente con botones directos para alternar la linterna o detener el servicio en cualquier momento.

- **Video de demostración requerido por Google (15–30 s):**
  Graba la pantalla de tu celular (o con otro teléfono) mostrando:
  1. Que activas el interruptor "Detección al agitar" en Shakely.
  2. La notificación persistente activa en la barra de estado.
  3. Cómo apagas o sales de la app, agitas el teléfono dos veces y la linterna se enciende y se apaga.

---

## 4. Archivos listos en esta carpeta

- `shakely-icon-512x512.png` → Ícono de la app (512 × 512 px)
- `shakely-feature-graphic-1024x500.png` → Gráfico de funciones (1024 × 500 px)
- `privacy-policy.html` → Página de Política de Privacidad (súbela gratis a GitHub Pages o copia el texto en Google Sites)
- `Shakely-v1.0.0-release.aab` → Archivo que se sube a Google Play Console
- `Shakely-v1.0.0-release.apk` → Archivo para probar la versión final firmada en tu celular
