# Pruebas unitarias de PrestaAula

Las reglas probadas corresponden al flujo de reservas del proyecto:

- Se puede reservar un equipo existente y disponible cuando no tiene un préstamo activo en la fecha y bloque solicitados.
- Un equipo inexistente o en mantención no se puede reservar.
- Los préstamos `RESERVADO` y `RETIRADO` bloquean equipo y horario.
- Los préstamos `DEVUELTO` y `CANCELADO` liberan el equipo y el horario.
- Un docente con una reserva activa no puede reservar otro equipo en la misma fecha y bloque.
- Otra fecha, otro bloque u otro docente no producen un conflicto.

La regla está en `app/src/main/java/cl/duoc/prestaaula/model/ReglasPrestamo.kt` y la usa `PrestaAulaViewModel`. Los casos JUnit 4 están en `app/src/test/java/cl/duoc/prestaaula/model/ReglasPrestamoTest.kt`.

## Ejecutar en Android Studio

1. Abre la carpeta `PrestaAula` y espera a que termine Gradle Sync.
2. En la vista Project, abre `app/src/test/java/cl/duoc/prestaaula/model/ReglasPrestamoTest.kt`.
3. Pulsa el triángulo verde junto a la clase y selecciona **Run 'ReglasPrestamoTest'**.
4. Revisa que los nueve casos aparezcan aprobados en la ventana Run.

También se pueden ejecutar desde la terminal del proyecto con `gradle :app:testDebugUnitTest` si Gradle está instalado.

JUnit se declara como dependencia local en `app/build.gradle.kts`. Estas pruebas corren en la JVM y no requieren emulador.
