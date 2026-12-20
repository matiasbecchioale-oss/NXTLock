# NXTLock 4.0

Una especie de «Good Lock» para el **TCL K70 Power** y la TCL UI: un menú con 38 módulos (29 normales y 9 «súper módulos» con Shizuku). Java puro; la única librería es la API de Shizuku. No necesita root.

> **Estado:** el código **no se compiló ni se probó en un teléfono**. Solo se verificó la sintaxis Java y que los XML estén bien formados. Pueden aparecer errores de compilación o de comportamiento al primer intento.

## Novedades de 4.0

- **Íconos SVG** (vectores de Android) en todo el menú y las pantallas; ya no hay emojis.
- **Franjas que no bloquean**: los toques sin gesto asignado se reenvían a la app de detrás; franjas más cortas, finas y con posición elegible; y un modo sin franjas con Shizuku.
- **Ajustes rápidos**: ordena, quita y agrega mosaicos del panel.
- **Íconos de barra**: Wi-Fi, señal y batería propios en 4 estilos.
- **Reloj y fuentes**: reloj propio con fuente del sistema o archivo .ttf/.otf importado, tamaño, color, formato y fecha.
- **Animación de carga**: 4 estilos al conectar el cargador.
- **Animación de arranque**: validar, previsualizar, instalar con Shizuku o exportar módulo Magisk.
- **Súper módulos con Shizuku**: centro, gestos sin franjas, terminal, apps avanzadas, resolución y DPI, overlays, editor de ajustes, rendimiento pro, captura y grabación.

## Súper módulos (Shizuku)

Necesitan la app Shizuku en marcha y el permiso concedido (módulo «Centro Shizuku»). Con un toque el Centro concede a NXTLock el permiso de ajustes seguros y activa solo el servicio de accesibilidad (evita el interruptor gris).

Límites a tener en cuenta:

- **Gestos sin franjas** lee el panel táctil con `getevent`; la app de detrás también recibe esos toques.
- **Reenvío de toques** en modo franjas: un tap o deslizamiento sin gesto asignado se reproduce al soltar; un arrastre largo no es en vivo.
- **Overlays**: NXTLock no incluye paquetes de temas, fuentes o íconos; activa los que ya existan en tu teléfono.
- **Animación de arranque**: copiar a `/data/local/bootanimation.zip` solo sirve si la ROM lo lee; el módulo Magisk requiere root. El logo estático del bootloader no se puede cambiar desde una app.
- **Reloj e íconos propios** se dibujan encima de la barra de estado; los originales se ocultan con la lista negra del sistema, que TCL UI podría ignorar.
- Shizuku se detiene al reiniciar el teléfono.

## Módulos

| Módulo | Qué hace | Permiso extra |
|---|---|---|
| **Gestos** | 24 gestos (4 bordes, ambos lados, sensores) × 45 acciones | ninguno |
| **Panel de apps** | Panel lateral con hasta 8 apps favoritas | ninguno |
| **Perfiles por app** | Con una app abierta: pantalla activa, rotación, gestos off, brillo y volumen propios | Ajustes del sistema (brillo) |
| **Pantalla** | Brillo, texto, tiempo de apagado, rotación, frecuencia de actualización, protector, carga | Ajustes del sistema; ADB para protector |
| **Animaciones** | Escala de ventanas, transiciones y animador; sin desenfoque | ADB |
| **Sonido y vibración** | Volúmenes, modo del timbre, tonos, sonidos al tocar | Ajustes del sistema |
| **Barra de estado** | Oculta 25 íconos; porcentaje de batería; segundos | ADB / Ajustes del sistema |
| **Ajustes extra** | Mostrar toques, puntero, navegación, sonidos de carga, comandos de densidad | Ajustes del sistema + ADB |
| **Botones** | Pulsación larga de Subir/Bajar volumen y ambos a la vez | accesibilidad |
| **Rutinas** | Acción automática al conectar cargador o auriculares, batería baja, desbloqueo | accesibilidad |
| **Color y visión** | Escala de grises, daltonismo, invertir, alto contraste, atenuación extra, luz nocturna | ADB |
| **Bloqueo y privacidad** | Notificaciones en el bloqueo, despertar con doble toque o al levantar, pantalla ambiental | ADB |
| **Notificaciones** | Puntos, emergentes, globos, historial | ADB |
| **Conectividad** | DNS privado (AdGuard, Cloudflare, Google, Quad9), Wi-Fi, estado de red | ADB |
| **Multitarea y dev** | Ventanas libres, depuración USB e inalámbrica, no conservar actividades | ADB / Ajustes |
| **Apariencia** | Modo claro/oscuro, fondo, launcher, idioma | ADB |
| **Rendimiento** | RAM, almacenamiento, limpiar memoria, modos de rendimiento | ADB (modos) |
| **Batería** | Estado, salud, temperatura, corriente, ahorro, carga | ADB (ahorro) |
| **Herramientas** | Linterna con intensidad, SOS, vibración, prueba de pantalla, multitoque y sensores | ninguno |
| **Toque y entrada** | Retraso de pulsación larga, puntero, teclado | Ajustes del sistema + ADB |
| **No molestar** | 4 modos al instante | Acceso a No molestar |
| **Gestor de apps** | Buscar, abrir, información, desinstalar, agregar al panel | ninguno |
| **Info del teléfono** | Modelo, Android, memoria, pantalla, sensores, copiar todo | ninguno |
| **Sistema** | Estado de permisos, atajos, copia y restauración de la configuración | ninguno |
| **Ajustes rápidos** | Editar y ordenar los mosaicos del panel | ADB o Shizuku |
| **Iconos de barra** | Wi-Fi, señal y batería propios, 4 estilos | accesibilidad |
| **Reloj y fuentes** | Reloj propio con fuente, tamaño y color | accesibilidad |
| **Animación de carga** | 4 efectos al conectar el cargador | accesibilidad |
| **Animación de arranque** | Instalar o exportar bootanimation.zip | Shizuku / root |
| **Súper módulos** | Centro, gestos sin franjas, terminal, apps avanzadas, DPI, overlays, editor, rendimiento, grabación | Shizuku |

Además hay tres mosaicos para el panel de ajustes rápidos: **Gestos**, **Linterna** y **Pantalla activa**.

## Qué esperar de la TCL UI

NXTLock usa solo ajustes públicos de Android (`Settings.System/Secure/Global`) y el servicio de accesibilidad:

- Gestos, panel, perfiles, botones, rutinas, herramientas, gestor de apps, info y mosaicos usan funciones estándar y deberían funcionar igual en TCL UI.
- Muchos ajustes de sistema (barra de estado, bloqueo, frecuencia de actualización, navegación, luz nocturna…) son los de Android estándar. Si tu versión de TCL UI usa claves propias, **algunos interruptores no tendrán efecto**: la app escribe el ajuste, pero el sistema lo ignora.
- No se puede cambiar el launcher, los temas ni los íconos propios de TCL UI sin root o sin APIs privadas del fabricante.
- Las acciones marcadas con `*` en la lista de acciones necesitan el permiso por ADB.

## Cómo compilar

**A — Android Studio:** abre la carpeta, espera la sincronización de Gradle y usa *Build → Build APK(s)*.

**B — Línea de comandos** (JDK 17 y Android SDK con la plataforma 35):

```bash
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

**C — GitHub Actions:** sube la carpeta a un repositorio; `.github/workflows/build-apk.yml` compila solo y deja el APK descargable en la pestaña *Actions*.

## Puesta en marcha

1. Instala el APK y ábrelo.
2. Toca **Activar el servicio** y activa «NXTLock» en Accesibilidad.
   Android 13 o superior: si el interruptor está gris, *Ajustes → Apps → NXTLock → ⋮ → Permitir ajustes restringidos*.
3. Cuando un módulo lo pida, concede *Modificar ajustes del sistema*.
4. Para los módulos que dicen «ADB», una sola vez desde una PC con depuración USB:

```bash
adb shell pm grant com.nxtlock android.permission.WRITE_SECURE_SETTINGS
```

5. Panel de ajustes rápidos → lápiz de editar → agrega los mosaicos de NXTLock.

## Notas de funcionamiento

- Los gestos de borde usan franjas invisibles; en *Gestos* y en *Gestos sin franjas* puedes mostrarlas, cambiar grosor, largo y posición, y separarlas del borde si chocan con el «Atrás» de Android.
- Con *Botones* activo, NXTLock intercepta las teclas de volumen y reproduce la pulsación corta por su cuenta; si notas algo raro con el volumen, deja las tres opciones en «Sin acción».
- «Pantalla siempre encendida» y la rotación forzada usan una ventana invisible de 1 px del servicio de accesibilidad.
- Los perfiles detectan la app en primer plano por eventos de accesibilidad; el brillo propio de una app se restaura al salir de ella.
- Las franjas de borde solo se colocan con el teléfono desbloqueado; los sensores funcionan también en el bloqueo.
- La sensibilidad de los sensores probablemente haya que ajustarla en el teléfono real.

## Estructura

```
app/src/main/java/com/nxtlock/
  MainActivity, Modules, ModuleActivity     menú en cuadrícula y registro de módulos
  BaseActivity                              estilo visual y constructores de interfaz
  PagesSettings / PagesTools / PagesInfo    páginas de los módulos nuevos
  Gestures/Panel/Profiles/Display/
  Animations/Sound/StatusBar/System         módulos con pantalla propia
  SensorsActivity, ScreenTestActivity,
  TouchTestActivity                         pruebas
  GestureService                            servicio de accesibilidad (núcleo)
  ActionRunner, PanelOverlay, TorchHelper   acciones, panel y linterna
  EdgeStripView, SensorGestureDetector      detección de gestos
  Gesture, ActionType, Routine, AppProfile, Prefs, Sys
  tiles/                                    mosaicos de ajustes rápidos
```
