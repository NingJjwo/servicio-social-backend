# Auditoría de endpoints

Registro de auditoría por controlador. `[x]` = audited, `[ ]` = pendiente.

## DashboardEntidadController
- [x] GET /api/dashboard/entidad/resumen -> bug found: un usuario de entidad puede consultar el resumen de OTRA entidad pasando `entidadId` (no hay chequeo de propiedad; el controlador ni el servicio validan que la entidad pertenezca al usuario autenticado). Test `resumen_entidadAjena` espera 403 y hoy responde 200. Fuera del alcance de la limpieza de claims, pendiente de decidir.
- [x] GET /api/dashboard/entidad/resumen -> regression cubierta: un claim `id_ent_ss` espo feado en el token es ignorado y la entidad se resuelve desde la BD (`entidadSs` del usuario por `ss-id`). Test `resumen_ignoraClaimSpoofeadoYUsaDB`.