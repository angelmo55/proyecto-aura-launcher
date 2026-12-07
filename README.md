# Proyecto Aura Launcher 1.2

Launcher nativo en vertical para celulares Android 8.0 o superior. Identificador de paquete: `com.aura.launcher`.

## Empezar

1. Abra Aura y toque el engranaje de la pantalla de inicio.
2. Entre en **Temas**, seleccione una vista previa y pulse **Aplicar tema**.
3. En **Ajustes → Launcher predeterminado**, seleccione Aura en el selector de Android. Para volver al launcher anterior, elija la app anterior en los ajustes de Inicio de Android.
4. Deslice hacia la izquierda desde el inicio o toque **Todas las apps**. En la cuadrícula, deslice a los lados para cambiar de página. Deslice a la derecha desde la primera página para volver al inicio. Mantenga pulsado un acceso para cambiar la app. Las seis posiciones de favoritos se guardan de forma compartida. Cada diseño usa las posiciones que caben en su distribución.

## Temas originales

- **Viñetas manga:** dos tiras de favoritos con papel y tinta.
- **Aura nocturna:** buscador, una fila de favoritos y dock. Es el tema inicial.
- **Campamento del cielo:** accesos a clima y música y fila de favoritos.
- **Dōjō de energía:** acceso a la agenda y cuadrícula asimétrica con Música.
- **Ráfaga celeste:** cuatro favoritos en una barra lateral y un botón independiente para el cajón.
- **Isla arcade:** carpetas automáticas por categoría. La categoría usa los metadatos disponibles y convenciones de los paquetes de las apps.

Las imágenes del selector son las maquetas de referencia. La pantalla activa usa ilustraciones de fondo independientes, reloj del sistema e iconos que adoptan la forma, los colores y el estilo del tema activo. En **Ajustes → Iconos de las apps** puede recuperar los iconos originales de Android. Música y Agenda abren aplicaciones del teléfono; las maquetas muestran ejemplos visuales de esos controles. El clima usa Open-Meteo y la ciudad indicada en Ajustes, con Río de Janeiro como valor inicial. No solicita la ubicación del dispositivo.

## Temas nuevos

- **Obsidiana:** cañón de roca oscura, iconos de cobre y buscador en el inicio.
- **Jardín de Jade:** montañas entre niebla, clima e iconos de cerámica.
- **Órbita Violeta:** eclipse, reloj e iconos de vidrio lila.
- **Barrio de Tinta:** barrio de caricatura retro e iconos entintados.
- **Planeta Gelatina:** mundo de caricatura espacial e iconos de caramelo.

El menú Todas las apps tiene un buscador visible y utiliza el estilo del tema activo. Para los cinco temas nuevos, el selector muestra maquetas de Inicio y Todas las apps. Los nombres del menú corresponden a las aplicaciones instaladas.


## Compilar

Abra esta carpeta en Android Studio con JDK 17 y el SDK 35. El proyecto incluye Gradle Wrapper 8.14.3. Ejecute `./gradlew assembleDebug` para compilar una versión de desarrollo. Para firmar una release use **Build → Generate Signed Bundle / APK** y el almacén de firma correspondiente. El ZIP no contiene claves privadas.

