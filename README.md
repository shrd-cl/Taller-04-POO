# SPOOtify · Vice FM

**Integrantes: Renato Martínez (ITI) y Alonso Arriagada (ITI).**

Reproductor de música local desarrollado en Java con Swing y Java Sound. Incluye una biblioteca de canciones y episodios, playlists, ecualizador y estadísticas de escucha.

## Ejecutar en Eclipse

1. Instala Eclipse IDE for Java Developers con soporte para Java 21 y un JDK 21.
2. Clona el repositorio o descomprime el ZIP. En Eclipse abre **File → Import → General → Existing Projects into Workspace**.
3. En **Select root directory**, elige la carpeta que contiene este README y el archivo `.project`. Marca **SPOOtify** y pulsa **Finish**.
4. Abre **src → app → App.java**. Haz clic derecho y selecciona **Run As → Java Application**.

El proyecto incluye la configuración de Eclipse y JLayer en `lib/` para leer MP3. Si Eclipse muestra un error en **JRE System Library [JavaSE-21]**, añade tu JDK desde **Window → Preferences → Java → Installed JREs** y asígnalo a **JavaSE-21** en **Execution Environments**.

Eclipse usa la raíz del proyecto como directorio de trabajo. Si personalizas la configuración de ejecución, selecciona esa carpeta en **Run Configurations → Arguments → Working directory** para que el programa encuentre `biblioteca.txt`, los archivos de audio.

## Uso

- En **Biblioteca**, selecciona un audio y pulsa **Reproducir**. Haz clic en la barra de tiempo o arrastra su indicador para avanzar o retroceder. También puedes cambiar de posición en pausa.
- Ajusta **Volumen** entre 0 % y 100 %. El nivel se mantiene al cambiar de canción o ecualización durante la sesión.
- Pulsa **Añadir MP3** para importar una canción desde tu equipo. Si el MP3 tiene una carátula incrustada compatible, se muestra durante la reproducción. La aplicación guarda una copia WAV en `sonidos/importados/` y la carga en futuras sesiones.
- Crea una lista en **Playlists** y añade canciones desde **Biblioteca**. En **Ecualizador** puedes cambiar el preset mientras escuchas.
- **Wrapped** muestra las estadísticas de la sesión. Las playlists y esas estadísticas se conservan mientras la aplicación está abierta.

## Estructura y pruebas

El código está en `src/`. La interfaz se encuentra en `gui`, los modelos en `dominio` y el control de reproducción en `singleton/SistemaImpl.java`. Los paquetes `factory`, `strategy` y `visitor` se encargan de crear los audios, aplicar el ecualizador y calcular estadísticas.

Para ejecutar las comprobaciones en Eclipse, abre **pruebas → (default package) → Prueba.java** y selecciona **Run As → Java Application**. El resultado aparece en **Console**.
