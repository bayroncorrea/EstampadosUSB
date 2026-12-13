# Estampados USB

App de Android para mostrar los diseños de una memoria USB en carrusel y escoger cuál estampar en la camiseta.

## Qué hace

1. **Conectar la memoria**: conecta la USB con un adaptador OTG, toca **Elegir memoria USB** y selecciónala en el menú de Android. La app recuerda la memoria (si conectas una memoria distinta hay que elegirla otra vez).
2. **Carrusel**: todas las imágenes (jpg, png, webp, gif, bmp, heic), incluidas las de subcarpetas, pasan solas cada 4 segundos a pantalla completa. También se pueden deslizar con el dedo.
3. **Buscador**: al tocar la pantalla aparece el buscador con el teclado abierto. Busca por nombre de archivo o de carpeta, sin importar mayúsculas ni tildes ("futbol" encuentra "Fútbol_Saprissa.png").
4. **Vista previa**: el diseño elegido se ve puesto en una camiseta negra (la única que se vende en el local).
5. **Pedido**: el cliente toca «Agregar al pedido», escoge talla y cantidad, y puede seguir agregando diseños. En «Mi pedido» revisa, pone su nombre (opcional) y toca «Finalizar pedido».
6. **Envío por WhatsApp**: aparece el número de pedido (#001, #002…) y un código QR. El cliente lo escanea con su celular, se abre WhatsApp con el pedido escrito y lo envía al número del negocio. También puede enviarse desde la pantalla con «Enviar desde aquí».
7. Si el cliente se va sin terminar, el pedido se borra solo y la pantalla vuelve al carrusel.

Extras: pantalla siempre encendida, modo pantalla completa y recarga automática al conectar o quitar la USB.

## Panel de administrador (oculto)

- **Cómo entrar:** toca **5 veces seguidas la esquina superior izquierda** de la pantalla. Te pedirá el PIN.
- **PIN inicial: `1234`**. Cámbialo la primera vez en la sección "Seguridad".
- **Qué se configura:**
  - Tiempo entre imágenes (de 2 a 30 segundos, con atajos de 3, 5, 8, 10, 15, 20 y 30 s).
  - Mostrar u ocultar el nombre del diseño en el carrusel.
  - Orden aleatorio de las imágenes.
  - Transición entre imágenes: Deslizar, Desvanecer, Zoom, Cubo 3D, Profundidad, Voltear o Aleatoria (cambia en cada imagen), con velocidad rápida, normal o lenta.
  - Tu negocio: logo, nombre, WhatsApp y horario/redes (se muestran en el carrusel).
  - Volver al carrusel automáticamente si nadie toca la pantalla (20 s a 2 min).
  - Modo kiosco: la app queda fijada, el botón atrás no la cierra y puede ser la "app de inicio" del equipo (se abre sola al encender).
  - Pedidos: tallas disponibles (agregar, quitar o restaurar) y numeración de pedidos.
  - Recargar fotos o cambiar de memoria USB (los clientes ya no ven estos botones).
  - Cambiar el PIN.
- Si olvidas el PIN: en el teléfono ve a Ajustes → Apps → Estampados USB → Almacenamiento → **Borrar datos**. El PIN vuelve a `1234`, pero hay que elegir la memoria otra vez.

## Cómo sacar el APK

### Opción A: Android Studio
1. Abre la carpeta `EstampadosUSB` en Android Studio (File → Open).
2. Espera a que termine "Gradle sync".
3. Conecta el teléfono con depuración USB y presiona ▶ Run, o usa **Build → Build APK(s)**.
   El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

### Opción B: GitHub (link de descarga)
1. En Android Studio: menú **Git → GitHub → Share Project on GitHub** (si no aparece "Git", usa **VCS → Share Project on GitHub**).
2. Inicia sesión con tu cuenta de GitHub, nombre del repositorio `EstampadosUSB`, **desmarca "Private"** y toca **Share**.
3. GitHub compila la app sola (~5 min, se ve en la pestaña **Actions**) y la publica en **Releases**.
4. Link fijo para descargar siempre la última versión:
   `https://github.com/TU_USUARIO/EstampadosUSB/releases/latest/download/EstampadosUSB.apk`
5. Para publicar cambios: en Android Studio **Git → Commit** (Ctrl+K), escribe qué cambió, y luego **Git → Push** (Ctrl+Shift+K). En unos minutos el link ya descarga la versión nueva.

La app está firmada siempre con la misma llave (`app/firma/estampados.jks`), así cada versión nueva se instala encima de la anterior sin perder la configuración.

## Ajustes rápidos

- Velocidad del carrusel: `INTERVALO_CARRUSEL` en `Pantallas.kt` (milisegundos).
- Colores: `Acento`, `FondoPanel` y `FondoTarjeta` en `Pantallas.kt`.
- Nombre de la app: `app/src/main/res/values/strings.xml`.

## Requisitos

- Android 8.0 o superior.
- Que el teléfono o tablet soporte USB OTG (casi todos los modernos lo soportan).
- La memoria en formato FAT32 o exFAT (NTFS solo funciona en algunas marcas).
