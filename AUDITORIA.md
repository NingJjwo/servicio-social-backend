# Auditoría de endpoints

Registro de auditoría por controlador. `[x]` = audited, `[ ]` = pendiente.

## DashboardEntidadController
- [x] GET /api/dashboard/entidad/resumen -> bug found: un usuario de entidad puede consultar el resumen de OTRA entidad pasando `entidadId` (no hay chequeo de propiedad; el controlador ni el servicio validan que la entidad pertenezca al usuario autenticado). Test `resumen_entidadAjena` espera 403 y hoy responde 200. Fuera del alcance de la limpieza de claims, pendiente de decidir.
- [x] GET /api/dashboard/entidad/resumen -> regression cubierta: un claim `id_ent_ss` espo feado en el token es ignorado y la entidad se resuelve desde la BD (`entidadSs` del usuario por `ss-id`). Test `resumen_ignoraClaimSpoofeadoYUsaDB`.

## AuthController
- [x] POST   /api/auth/reset-password -> bug found: el código expirado se borra y la `BadRequestException` revierte la transacción, así que la fila de `ss_password_reset_token` sobrevive y el mismo código se puede reintentar indefinidamente. Test `reset_expiredToken` (ya existía, fallando). Sin `@Transactional`: la transacción de servicio mantenía una conexión del pool abierta a través de dos llamadas HTTP a Keycloak en un endpoint `permitAll`.
- [x] POST   /api/auth/forgot-password -> bug found: `toLowerCase()` sin locale. Bajo `tr`, `Imani@Example.COM` se persiste como `ımanı@example.com`. Test `forgot_correoConIMayusculaSeNormalizaConLocaleRoot`.
- [x] POST   /api/auth/register -> bug found (solo bajo locale turco): `JISOO@EXAMPLE.COM` no colisiona con `jisoo@example.com`, así que se crea un segundo usuario. Cubierto por el test preexistente `register_duplicateCorreoDiferenteCaso`, que falla bajo `-Duser.language=tr`.
- [x] POST   /api/auth/forgot-password -> sin bugs; verificado: el mismo mensaje genérico para correo existente e inexistente (anti-enumeración correcto en `AuthController:45`).