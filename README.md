# Cielora

Aplicación meteorológica Android independiente, centrada en datos oficiales de AEMET y Material 3 Expressive.

Estado: 0.1.0-alpha.6. No es una aplicación oficial de AEMET.

[Especificación visual](design/DESIGN.md)

## Alpha 0.1

Esta primera APK nativa funciona sin Gradle ni servicios propios: onboarding, demo identificada, navegación principal, validación real de API Key contra AEMET, cifrado con Android Keystore, modo sin conexión, widget compacto y pantallas preparadas para radar, avisos y lugares. La clave nunca se registra ni se incluye en el repositorio.

La API de predicción municipal de AEMET devuelve una URL de datos adicional; alpha.3 separa demo y datos reales, persiste solo la última respuesta descargada, permite cambiar municipio y gestionar la clave desde Ajustes. Avisos, radar y el conjunto ampliado de widgets quedan para una siguiente iteración. La validación ejecutada en esta versión es de compilación, firma, instalación, onboarding, demo y cambio de municipio; la consulta real requiere que el usuario introduzca su propia clave.

### Atribuciones

Cielora usa AEMET OpenData como fuente oficial. No reutiliza código ni recursos de Breezy Weather, WeatherMaster u Overmorrow; se revisaron como referencia arquitectónica y de licencias.
