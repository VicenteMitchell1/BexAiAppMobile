package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.dao.UsuarioDao
import com.bexai.inventario.data.local.entity.UsuarioEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.remote.OperacionResultado

/**
 * Repositorio de autenticación, registro, recuperación de PIN y gestión de perfil.
 * Persiste los usuarios locales en Room mediante [UsuarioDao].
 */
class AuthRepository(
    private val usuarioDao: UsuarioDao
) : BaseRepository(nombreModulo = "Autenticacion"), IAuthRepository {

    private val usuariosSemilla = listOf(
        UsuarioEntity(
            operadorId = "OP-01",
            nombreCompleto = "Carlos Muñoz (Demo)",
            correo = "op01@bexai.cl",
            rolClave = RolUsuario.OPERADOR.clave,
            pin = "1234",
            tiendaAsignadaId = 1
        ),
        UsuarioEntity(
            operadorId = "BOD-01",
            nombreCompleto = "Ana Rojas (Jefe Bodega)",
            correo = "bod01@bexai.cl",
            rolClave = RolUsuario.BODEGA.clave,
            pin = "1234",
            tiendaAsignadaId = 1
        ),
        UsuarioEntity(
            operadorId = "VEN-01",
            nombreCompleto = "Lucía Pérez (Ventas)",
            correo = "ven01@bexai.cl",
            rolClave = RolUsuario.VENTAS.clave,
            pin = "1234",
            tiendaAsignadaId = 1
        ),
        UsuarioEntity(
            operadorId = "GER-01",
            nombreCompleto = "Roberto Silva (Gerencia)",
            correo = "ger01@bexai.cl",
            rolClave = RolUsuario.GERENTE.clave,
            pin = "1234",
            tiendaAsignadaId = 1
        )
    )

    override suspend fun asegurarUsuariosBase() {
        if (usuarioDao.contar() == 0) {
            usuarioDao.insertarSiNoExiste(usuariosSemilla)
        }
    }

    override suspend fun autenticar(
        rol: RolUsuario,
        operadorId: String,
        pin: String
    ): OperacionResultado<UsuarioEntity> {
        return try {
            asegurarUsuariosBase()
            val idNormalizado = operadorId.trim().uppercase()
            val registrado = usuarioDao.obtenerPorOperadorId(idNormalizado)

            if (registrado != null) {
                if (!registrado.rolClave.equals(rol.clave, ignoreCase = true)) {
                    val rolReal = RolUsuario.desdeClave(registrado.rolClave)
                    return OperacionResultado.Error(
                        "El ID $idNormalizado está registrado bajo el perfil ${rolReal.titulo}"
                    )
                }
                if ((rol.requierePin || pin.isNotBlank()) && registrado.pin != pin) {
                    return OperacionResultado.Error("PIN incorrecto para el usuario $idNormalizado")
                }
                OperacionResultado.Exito(registrado, "Bienvenido, ${registrado.nombreCompleto}")
            } else {
                // Acceso rápido de demostración para IDs válidos aún no registrados explícitamente
                val demo = UsuarioEntity(
                    operadorId = idNormalizado,
                    nombreCompleto = "${rol.titulo} ($idNormalizado)",
                    correo = "${idNormalizado.lowercase()}@bexai.cl",
                    rolClave = rol.clave,
                    pin = pin.ifBlank { "1234" },
                    tiendaAsignadaId = 1
                )
                OperacionResultado.Exito(demo, "Sesión iniciada como $idNormalizado")
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Error verificando credenciales: ${e.message}")
        }
    }

    override suspend fun registrarUsuario(
        operadorId: String,
        nombreCompleto: String,
        correo: String,
        rol: RolUsuario,
        pin: String,
        tiendaAsignadaId: Int
    ): OperacionResultado<UsuarioEntity> {
        return try {
            asegurarUsuariosBase()
            val idNorm = operadorId.trim().uppercase()
            val correoNorm = correo.trim().lowercase()

            if (usuarioDao.obtenerPorOperadorId(idNorm) != null) {
                return OperacionResultado.Error("El identificador $idNorm ya se encuentra registrado")
            }
            if (usuarioDao.obtenerPorCorreo(correoNorm) != null) {
                return OperacionResultado.Error("El correo $correoNorm ya está asociado a otro operador")
            }

            val nuevo = UsuarioEntity(
                operadorId = idNorm,
                nombreCompleto = nombreCompleto.trim(),
                correo = correoNorm,
                rolClave = rol.clave,
                pin = pin,
                tiendaAsignadaId = tiendaAsignadaId.coerceAtLeast(1)
            )
            val idGenerado = usuarioDao.insertar(nuevo).toInt()
            val guardado = nuevo.copy(id = idGenerado)
            OperacionResultado.Exito(guardado, "Usuario $idNorm registrado correctamente")
        } catch (e: Exception) {
            OperacionResultado.Error("No se pudo registrar el usuario: ${e.message}")
        }
    }

    override suspend fun recuperarPin(
        operadorId: String,
        correo: String,
        nuevoPin: String
    ): OperacionResultado<UsuarioEntity> {
        return try {
            asegurarUsuariosBase()
            val idNorm = operadorId.trim().uppercase()
            val correoNorm = correo.trim().lowercase()
            val existente = usuarioDao.obtenerPorOperadorId(idNorm)
                ?: return OperacionResultado.Error("No existe un usuario registrado con ID $idNorm")

            if (!existente.correo.equals(correoNorm, ignoreCase = true)) {
                return OperacionResultado.Error("El correo ingresado no coincide con el registrado para $idNorm")
            }

            val actualizado = existente.copy(pin = nuevoPin)
            usuarioDao.actualizar(actualizado)
            OperacionResultado.Exito(actualizado, "PIN restablecido exitosamente para $idNorm")
        } catch (e: Exception) {
            OperacionResultado.Error("Error al recuperar PIN: ${e.message}")
        }
    }

    override suspend fun obtenerUsuarioPorId(operadorId: String): UsuarioEntity? {
        return try {
            asegurarUsuariosBase()
            usuarioDao.obtenerPorOperadorId(operadorId.trim().uppercase())
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun actualizarPerfil(
        operadorId: String,
        nombreCompleto: String,
        correo: String,
        tiendaAsignadaId: Int,
        nuevoPinOpcional: String?
    ): OperacionResultado<UsuarioEntity> {
        return try {
            asegurarUsuariosBase()
            val idNorm = operadorId.trim().uppercase()
            val correoNorm = correo.trim().lowercase()
            val existente = usuarioDao.obtenerPorOperadorId(idNorm)

            if (existente != null) {
                val otroConCorreo = usuarioDao.obtenerPorCorreo(correoNorm)
                if (otroConCorreo != null && otroConCorreo.id != existente.id) {
                    return OperacionResultado.Error("El correo $correoNorm ya pertenece a otra cuenta")
                }
                val actualizado = existente.copy(
                    nombreCompleto = nombreCompleto.trim(),
                    correo = correoNorm,
                    tiendaAsignadaId = tiendaAsignadaId.coerceAtLeast(1),
                    pin = if (!nuevoPinOpcional.isNullOrBlank()) nuevoPinOpcional else existente.pin
                )
                usuarioDao.actualizar(actualizado)
                OperacionResultado.Exito(actualizado, "Perfil actualizado correctamente")
            } else {
                // Si inició como usuario demo rápido, lo persistimos al editar su perfil
                val rolInferido = RolUsuario.entries.firstOrNull {
                    idNorm.startsWith(it.prefijoId)
                } ?: RolUsuario.OPERADOR
                val nuevo = UsuarioEntity(
                    operadorId = idNorm,
                    nombreCompleto = nombreCompleto.trim(),
                    correo = correoNorm,
                    rolClave = rolInferido.clave,
                    pin = nuevoPinOpcional?.takeIf { it.isNotBlank() } ?: "1234",
                    tiendaAsignadaId = tiendaAsignadaId.coerceAtLeast(1)
                )
                val genId = usuarioDao.insertar(nuevo).toInt()
                OperacionResultado.Exito(nuevo.copy(id = genId), "Perfil guardado correctamente")
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Error al actualizar perfil: ${e.message}")
        }
    }
}
