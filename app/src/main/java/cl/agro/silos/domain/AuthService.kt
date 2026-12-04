package cl.agro.silos.domain

import cl.agro.silos.data.Role
import cl.agro.silos.network.ApiException
import cl.agro.silos.network.AuthApiService
import cl.agro.silos.network.LoginRequest
import cl.agro.silos.network.RetrofitClient
import cl.agro.silos.network.SessionToken
import cl.agro.silos.network.safeCall

data class User(val email: String, val name: String, val role: Role)

/** Autenticación contra el microservicio usuarios-service (devuelve un JWT). */
class AuthService(private val api: AuthApiService = RetrofitClient.authApi) {

    /** Usuarios de prueba que crea el microservicio al iniciar (para mostrar en la pantalla de login). */
    val demoCredentials: List<Pair<User, String>> = listOf(
        User("operario@silos.cl", "Operario Demo", Role.OPERARIO) to "Operario1",
        User("supervisor@silos.cl", "Supervisor Demo", Role.SUPERVISOR) to "Supervisor1",
        User("jefatura@silos.cl", "Jefatura Demo", Role.JEFATURA) to "Jefatura1"
    )

    suspend fun login(email: String, password: String): Result<User> =
        safeCall { api.login(LoginRequest(email.trim(), password)) }.fold(
            onSuccess = { body ->
                val role = Role.entries.firstOrNull { it.name.equals(body.rol, ignoreCase = true) }
                if (role == null) {
                    Result.failure(IllegalStateException("Perfil desconocido: ${body.rol}"))
                } else {
                    SessionToken.jwt = body.token
                    Result.success(User(body.email, body.nombre, role))
                }
            },
            onFailure = { e ->
                if (e is ApiException && (e.code == 401 || e.code == 403)) {
                    Result.failure(IllegalArgumentException("Correo o contraseña incorrectos"))
                } else {
                    Result.failure(e)
                }
            }
        )

    fun logout() {
        SessionToken.jwt = null
    }
}
