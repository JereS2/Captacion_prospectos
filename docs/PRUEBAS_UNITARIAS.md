# Guía de pruebas unitarias – Captación de Prospectos

> Todo lo que aparece aquí (código, números y comandos) sale de las pruebas que están en
> `app/src/test/` y de la última ejecución: **264 pruebas, 0 fallas**.

---

## 1. Qué es una prueba unitaria y por qué importa

Una prueba unitaria es un pequeño programa que revisa **una sola pieza** de la app (una función, un
ViewModel, una pantalla) y comprueba que haga lo que esperamos. Se ejecuta en segundos, sin teléfono
y sin servidor. Importa porque, si mañana alguien cambia el código y rompe algo (por ejemplo, la
validación del RUT), la prueba falla al tiro y nos avisa **antes** de que llegue a un usuario.

---

## 2. Herramientas que usamos

| Herramienta | Para qué sirve (en una frase) |
|---|---|
| **JUnit 4** | Es el "motor": encuentra los métodos marcados con `@Test`, los ejecuta y dice cuáles pasaron. |
| **MockK** | Crea objetos de mentira (*mocks*) para reemplazar la base de datos o el servidor y decidir qué responden. |
| **kotlinx-coroutines-test** | Permite probar código con corrutinas (`suspend`, `viewModelScope`) de forma controlada y rápida. |
| **Turbine** | Sirve para revisar, uno por uno, los valores que va emitiendo un `Flow`. |
| **Robolectric** | Simula Android en el computador, así podemos dibujar pantallas Compose y usar Room sin emulador. |
| **Kover** | Mide qué porcentaje del código ejecutaron las pruebas (la *cobertura*) y hace fallar el build si es bajo. |

### JUnit – una prueba es una función con `@Test`
```kotlin
// app/src/test/.../viewmodel/UiStateTest.kt
@Test
fun `un error sin mensaje muestra un texto generico`() {
    val estado = Result.failure<Int>(IllegalStateException()).aUiState()
    assertEquals(UiState.Error("OCURRIÓ UN ERROR INESPERADO"), estado)
}
```
`assertEquals(esperado, real)` compara: si no son iguales, la prueba falla.

### MockK – `mockk`, `every`, `coEvery`, `verify`
```kotlin
// ProspectoRepositoryTest.kt
dao = mockk(relaxUnitFun = true)   // base de datos de mentira
api = mockk()                      // servidor de mentira

// every: qué responde una función normal
every { dao.contarPorEstado(Estudiante.ESTADO_PENDIENTE) } returns flowOf(3, 0)

// coEvery: lo mismo, pero para funciones suspend (las que usan corrutinas)
coEvery { api.sincronizar(any()) } throws IOException("sin red")

// coVerify / verify: revisar que algo se llamó (o NO se llamó)
coVerify(exactly = 0) { dao.actualizarEstado(any(), any()) }
```

### coroutines-test – `runTest` y `MainDispatcherRule`
```kotlin
// runTest: ejecuta una prueba que llama funciones suspend (ProspectoRepositoryTest.kt)
@Test
fun `insertar guarda el cupon en Room`() = runTest { ... }

// MainDispatcherRule (util/MainDispatcherRule.kt): en una prueba no existe el "hilo principal"
// de Android, así que lo reemplazamos por uno de prueba. Así viewModelScope.launch funciona.
@get:Rule
val mainDispatcherRule = MainDispatcherRule()
```

### Turbine – revisar los valores de un `Flow`
```kotlin
// ProspectoRepositoryTest.kt
repository.contarPendientes().test {
    assertEquals(3, awaitItem())   // primer valor emitido
    assertEquals(0, awaitItem())   // segundo valor
    awaitComplete()                // y el Flow terminó
}
```

### Robolectric – pantallas Compose sin emulador
```kotlin
// view/PantallasKioscoTest.kt
@RunWith(AndroidJUnit4::class)           // corre con Robolectric
class PantallasKioscoTest {
    @get:Rule
    val compose = createComposeRule()    // permite dibujar y tocar la pantalla

    @Test
    fun `Continuar esta deshabilitado hasta que se autoriza`() {
        montar(Rutas.AUTORIZACION)
        compose.onNodeWithText("Continuar").assertIsNotEnabled()
        compose.onNodeWithText("Sí, autorizo").performClick()
        compose.onNodeWithText("Continuar").assertIsEnabled()
    }
}
```

### Kover – medir y exigir cobertura
```kotlin
// app/build.gradle.kts
total {
    verify { rule("Gate B: modulo app completo") { minBound(80) } }
}
variant("logica") {
    verify { rule("Gate A: logica") { minBound(85) } }
}
```

---

## 3. El patrón AAA (Arrange – Act – Assert)

Todas nuestras pruebas tienen tres partes, marcadas con comentarios:

- **Arrange (preparar):** dejar todo listo (datos, mocks).
- **Act (actuar):** hacer **una** acción, la que queremos probar.
- **Assert (comprobar):** revisar que el resultado sea el esperado.

### Ejemplo 1 – RUT con dígito verificador incorrecto (`EstudianteViewModelTest.kt`)
```kotlin
@Test
fun `rut con digito verificador incorrecto muestra RUT INVALIDO`() {   // (1)
    // Arrange
    llenarDatosPersonalesValidos()                                     // (2)
    viewModel.onRutChange("12345678-9")                                // (3)

    // Act
    val valido = viewModel.validarDatosPersonales()                    // (4)

    // Assert
    assertFalse(valido)                                                // (5)
    assertEquals("RUT INVÁLIDO", estado.errores.rut)                   // (6)
}
```
1. El nombre de la prueba dice, en español, qué se espera que pase.
2. Llenamos todos los datos personales con valores correctos (función de ayuda de la misma clase).
3. Cambiamos solo el RUT por uno con el **dígito equivocado** (el correcto es `12345678-5`).
4. Ejecutamos lo mismo que hace el botón "Continuar" de la pantalla.
5. Debe responder `false`: no se puede avanzar.
6. Y bajo el campo RUT debe aparecer el mensaje exacto `RUT INVÁLIDO`.

### Ejemplo 2 – Sincronizar sin internet (`ProspectoRepositoryTest.kt`)
```kotlin
@Test
fun `sincronizar sin conexion devuelve error y el cupon sigue PENDIENTE`() = runTest {  // (1)
    // Arrange
    coEvery { api.sincronizar(any()) } throws IOException("sin red")                    // (2)

    // Act
    val resultado = repository.sincronizar(DatosDePrueba.estudiante())                   // (3)

    // Assert
    assertTrue(resultado.isFailure)                                                      // (4)
    assertEquals(ErroresApi.SIN_CONEXION, resultado.exceptionOrNull()?.message)          // (5)
    coVerify(exactly = 0) { dao.actualizarEstado(any(), any()) }                         // (6)
}
```
1. `runTest` porque `sincronizar` es una función `suspend`.
2. Le decimos al servidor de mentira que, si lo llaman, lance un error de red.
3. Intentamos enviar un cupón de ejemplo.
4. El resultado tiene que ser un fallo…
5. …con el mensaje en español que ve el usuario: "NO SE PUDO CONECTAR CON EL SERVIDOR…".
6. Y **nunca** se tocó la base de datos: el cupón sigue `PENDIENTE` y se enviará después.

---

## 4. Qué probamos

| Clase de prueba | Qué se prueba | Nº de tests |
|---|---|---|
| `EstudianteViewModelTest` | Todas las validaciones del cupón (RUT módulo 11 con K y 0, con o sin guion, edad 17/100 y cumpleaños, celular, email, "Otra", establecimiento con letras, máx. 3 carreras, sedes), los filtros al escribir y `finalizarRegistro` | 59 |
| `ProspectoRepositoryTest` | Guardar en Room, sincronizar (éxito, sin red, rechazo por RUT), lotes de 500, 409, 404, eliminar | 18 |
| `MapeoProspectoTest` | Conversión app ↔ servidor: apellidos, fechas, carreras | 8 |
| `ErroresApiTest` | Traducción de errores HTTP/red a mensajes en español | 11 |
| `EventoRepositoryTest` | CRUD de eventos contra ms-eventos | 5 |
| `FeriadosRepositoryTest` | API externa de feriados: caché, errores, una sola consulta a la vez | 8 |
| `ClientesHttpTest` | Retrofit contra un servidor HTTP local de mentira (rutas y JSON) | 6 |
| `EstudianteDaoTest` | Consultas SQL reales de Room (Robolectric) y migración 1→2 | 7 |
| `EventoActivoPreferenciasTest` | Evento activo guardado en SharedPreferences y contenedor de dependencias | 4 |
| `AdminViewModelTest` | Contador de pendientes y "Sincronizar pendientes" | 7 |
| `EventosViewModelTest` | Lista de eventos: Loading→Success/Error, eliminar, evento activo | 11 |
| `EventoFormularioViewModelTest` | Crear/editar evento, validaciones, aviso de feriado | 17 |
| `ProspectosViewModelTest` | Lista de prospectos y filtro por evento | 9 |
| `ProspectoDetalleYEdicionViewModelTest` | Detalle, eliminar y edición con las validaciones del kiosco | 12 |
| `ReporteYFeriadosViewModelTest` | Reporte de carreras y pantalla de feriados | 11 |
| `UiStateTest` | Estados Loading/Success/Error | 3 |
| `PantallasKioscoTest` | Los 6 pasos del kiosco y la pantalla final (Robolectric) | 18 |
| `PantallasAdminEventosTest` | Panel de administración, lista y formulario de eventos (Robolectric) | 22 |
| `PantallasAdminProspectosTest` | Prospectos, detalle, edición, reporte y feriados (Robolectric) | 25 |
| `MainActivityTest` | La app abre con sus dependencias reales y navega el kiosco | 3 |
| **Total** | | **264** |

---

## 5. Los 3 tests más interesantes para mostrar en vivo

### 5.1 El RUT con dígito verificador K (módulo 11)
**Archivo:** `EstudianteViewModelTest.kt` – `rut con digito verificador K es valido`

```kotlin
llenarDatosPersonalesValidos()
viewModel.onRutChange("10000013-K")
viewModel.validarDatosPersonales()
assertNull(estado.errores.rut)
```
**En palabras simples:** el último dígito del RUT se calcula multiplicando los números de derecha a
izquierda por 2, 3, 4, 5, 6, 7 (y se repite), sumando y haciendo `11 − (suma % 11)`.
Para `10000013`: 3×2 + 1×3 + 1×3 = 12 → 12 % 11 = 1 → 11 − 1 = **10, que se escribe K**.
La prueba confirma que la app acepta ese RUT. Hay pruebas hermanas para el caso **0**
(`10000004-0`, donde el resultado es 11) y para un dígito incorrecto.

### 5.2 Guardar el cupón cuando falla la base de datos
**Archivo:** `EstudianteViewModelTest.kt` – `finalizar con error de base de datos muestra mensaje y no avanza`

```kotlin
llenarFormularioCompleto()
coEvery { repository.insertar(any()) } throws SQLiteException("disco lleno")
var avanzo = false

viewModel.finalizarRegistro { avanzo = true }

assertFalse(avanzo)
assertEquals("NO SE PUDO GUARDAR. INTENTA DE NUEVO", estado.errores.guardado)
coVerify(exactly = 0) { repository.sincronizar(any()) }
```
**En palabras simples:** con un mock hacemos que la base de datos "falle" (algo difícil de provocar
en un teléfono real). Revisamos que la app no se cae, que el interesado **no** pasa a la pantalla de
gracias, que ve un mensaje claro y que no se intenta enviar nada al servidor.

### 5.3 ViewModel con el servidor caído
**Archivo:** `EventosViewModelTest.kt` – `si el servidor no responde pasa de Loading a Error`

```kotlin
coEvery { repository.listar() } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
viewModel.cargar()
assertEquals(UiState.Error("SIN CONEXIÓN"), viewModel.estado.value)
```
**En palabras simples:** no necesitamos apagar el servidor de verdad: el mock responde "sin conexión"
y comprobamos que la pantalla queda en estado **Error** (que muestra el mensaje y el botón
"Reintentar"). En `PantallasAdminEventosTest` hay una versión que dibuja la pantalla, toca
"Reintentar" y verifica que aparece la lista.

---

## 6. Cobertura

**Qué significa 80 %:** de todas las líneas de código que se pueden ejecutar, al menos 80 de cada 100
fueron ejecutadas por alguna prueba. No garantiza que no haya errores, pero muestra que casi todo el
código fue probado.

### Resultados reales (Kover, última ejecución)

| Meta | Qué mide | Mínimo exigido | Resultado |
|---|---|---|---|
| **Gate A – lógica** | ViewModels, repositorios, mapeos, validaciones y manejo de errores (`viewmodel`, `repository`, `data/external`, `remote`) | 85 % | **99,26 %** (802 de 808 líneas) |
| **Gate B – app completa** | Todo el módulo `app`, **incluidas las pantallas** | 80 % | **97,03 %** (2.611 de 2.691 líneas) |

**Qué se excluye (y por qué):** solo código que **no escribimos nosotros**, sino que generan las
herramientas: `BuildConfig`, `R`, las clases `*_Impl` que genera Room, los serializadores
`$$serializer` de kotlinx.serialization y cualquier clase `*Generated*`. También el tema visual
(`ui/theme`: colores y tipografía). **Las pantallas sí cuentan.**

**Lo que queda sin cubrir (80 líneas), con honestidad:**
- `MainActivity` (50,6 %): la prueba abre la app real, pero no entra a las pantallas que llaman a los
  microservicios, para no depender de la red. Esas pantallas sí se prueban por separado.
- `ProspectoEditarScreen` (70,2 %): el diálogo "Agregar carrera" se probó a mano en el emulador;
  Robolectric no logra medir esa ventana con una lista, así que no tiene prueba automática.
- 2 líneas de valores por defecto en `ProspectoApi` y 4 en `ProspectoDtos`.

### Cómo abrir el reporte HTML
1. Ejecutar `./gradlew koverHtmlReportDebug`.
2. Abrir en el navegador: **`app/build/reports/kover/htmlDebug/index.html`**
   (en Android Studio: clic derecho sobre el archivo → *Open In* → *Browser*).
3. Ahí se ve el porcentaje por paquete y por clase; al entrar a una clase, las líneas en **verde**
   están probadas y las **rojas** no.

> El reporte HTML muestra el total de la app (Gate B). El número del Gate A lo calcula
> `koverVerify`; si estuviera bajo el 85 %, el comando falla y lo dice.

---

## 7. Demo en vivo

### Comandos (terminal, en la carpeta del proyecto)
```bash
# Windows: usar gradlew.bat en vez de ./gradlew
./gradlew testDebugUnitTest        # corre las 264 pruebas (~1 minuto en nuestro equipo)
./gradlew koverHtmlReportDebug     # genera el reporte de cobertura HTML
./gradlew koverVerify              # revisa el Gate A (85 %) y el Gate B (80 %)
```
Si todo está bien, cada comando termina con **`BUILD SUCCESSFUL`**.

### En Android Studio
- Abrir `app/src/test/java/com/example/estudiante/viewmodel/EstudianteViewModelTest.kt`.
- Clic en el **triángulo verde** al lado de una prueba (por ejemplo, `rut con digito verificador K es valido`)
  → *Run*. Abajo aparece el panel con un ✔ verde.
- Para todas: clic derecho en la carpeta `app/src/test` → *Run 'Tests in…'*.
- Para la cobertura: en el panel **Gradle** (derecha) usar la lupa y escribir `koverHtmlReportDebug`,
  doble clic para ejecutarla y luego abrir el `index.html`. (También sirve escribir el comando en la
  pestaña *Terminal* de Android Studio.)

### Guion (60–90 segundos)
> "Nuestra app tiene **264 pruebas unitarias** escritas con JUnit. Las voy a ejecutar ahora.
> *(lanzar `./gradlew testDebugUnitTest`)*
> Mientras corren: probamos tres niveles. Primero la **lógica**: por ejemplo, la validación del RUT
> con el módulo 11, incluyendo los casos difíciles del dígito K y del 0. Segundo, los **repositorios**:
> como no podemos depender de que el servidor esté arriba, usamos **MockK** para simular respuestas,
> como 'sin internet' o un 409 de RUT repetido, y revisamos que la app muestre el mensaje correcto y
> que el cupón quede pendiente. Tercero, las **pantallas**: con **Robolectric** dibujamos cada pantalla
> en el computador y comprobamos, por ejemplo, que 'Continuar' está deshabilitado hasta autorizar.
> *(termina: BUILD SUCCESSFUL)*
> Pasaron todas. Ahora la cobertura con **Kover**: *(abrir el HTML)* la lógica está en **99 %** y la app
> completa en **97 %**, sobre el 80 % pedido. Y solo excluimos el código generado por las herramientas,
> no las pantallas."

---

## 8. Preguntas probables del profesor

1. **¿Qué es un mock y por qué no llaman al servidor real?**
   Un mock es un objeto de mentira que responde lo que le indicamos. No usamos el servidor real porque
   la prueba sería lenta, dependería de la red y no podríamos provocar a voluntad errores como
   "sin conexión" o "409".

2. **¿Diferencia entre prueba unitaria y de integración?**
   La unitaria prueba una pieza aislada (con mocks alrededor). La de integración prueba varias piezas
   reales juntas, por ejemplo la app conectada al microservicio de verdad.

3. **¿Por qué excluyen el código generado?**
   Porque no lo escribimos nosotros (lo generan Room, kotlinx.serialization o Gradle) y no tiene lógica
   nuestra que probar. Las pantallas no se excluyeron.

4. **¿Qué pasa si un test falla?**
   Gradle muestra cuál falló y por qué (valor esperado vs. real) y el comando termina en
   `BUILD FAILED`. Se corrige el código (o la prueba, si estaba mal) y se vuelve a ejecutar.

5. **¿Cómo se prueban las corrutinas?**
   Con `runTest` para las funciones `suspend` y con `MainDispatcherRule`, que reemplaza el hilo
   principal de Android para que `viewModelScope` funcione en la prueba.

6. **¿Qué es el patrón AAA?**
   Arrange (preparar), Act (actuar) y Assert (comprobar). Hace que cada prueba se lea igual y sea fácil
   de entender.

7. **¿Para qué sirve Turbine?**
   Para revisar en orden los valores que emite un `Flow`, por ejemplo que el estado pase de `Loading` a
   `Success`.

8. **¿Cómo prueban las pantallas sin un celular?**
   Con Robolectric, que simula Android en el computador, y `createComposeRule`, que dibuja la pantalla y
   permite buscar textos, tocar botones y revisar si están habilitados.

9. **¿Tener 97 % de cobertura significa que no hay errores?**
   No. Significa que casi todo el código se ejecutó en alguna prueba. Por eso además revisamos
   resultados concretos (mensajes, estados, llamadas al repositorio) y no solo "que se ejecute".

10. **¿Qué hace `koverVerify`?**
    Calcula la cobertura y la compara con nuestras dos metas (Gate A ≥ 85 %, Gate B ≥ 80 %). Si alguna
    no se cumple, el build falla. Lo probamos subiendo la meta a 100 %: falló diciendo que había 99,26 %.
