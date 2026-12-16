# Sistema de diseño Cielora

Material 3 Expressive, Jetpack Compose, diseño edge-to-edge, colores dinámicos opcionales, modo claro/oscuro, tipografía Roboto, formas orgánicas y movimiento reducido según accesibilidad.

## Identidad
Azul atmosférico #4169B1, cielo #B9D9FF, noche #141C30, sol #FFC66D. Usar roles semánticos Material y verificar contraste AA. Icono original: horizonte curvo, nube y disco solar.

## Pantallas
1. Bienvenida: identidad, explicación de datos oficiales y privacidad.
2. API: enlace a AEMET OpenData, campo ocultable, validación, error y renovación.
3. Municipios: búsqueda, favoritos, ubicación opcional, ordenación.
4. Inicio: municipio, actualización, temperatura prevista, máxima/mínima, estado, aviso, horas, días y tarjetas de viento, humedad y precipitación.
5. Detalle horario: gráfico interactivo y tabla accesible.
6. Detalle diario: intervalos, lluvia, viento, temperaturas.
7. Radar: imagen oficial, hora, zoom y controles; animación solo si hay secuencia disponible.
8. Avisos: gravedad, zona, vigencia y fuente.
9. Ajustes: clave, unidades, tema, actualización, privacidad y atribuciones.
10. Widgets: selector de municipio, vista previa, tamaño, tema y transparencia.

## Navegación
Inicio, Radar, Avisos y Lugares; ajustes desde cabecera. Adaptar a navigation rail en pantallas amplias.

## Componentes y estados
Tarjetas expresivas, chips, gráficos, indicadores de actualización, skeleton, vacío, error, sin conexión, clave inválida, datos caducados. Nunca confundir previsión con observación. No depender solo del color. Objetivos táctiles de 48dp. Texto ampliable, TalkBack y movimiento reducido.

## Widgets
2x1 actual, 2x2 resumen, 4x2 horas, 4x3 días, aviso compacto. Datos ficticios únicamente en previews. Actualización mediante WorkManager sin prometer intervalos exactos.

## Implementación futura
Kotlin, Compose Material3, Glance, Room, WorkManager, almacenamiento cifrado con Android Keystore. Auditar Breezy Weather y licencias antes de reutilizar código. Verificar endpoints y límites AEMET. No incluir claves en repositorio. Sin servidor central. No implementar todavía.
