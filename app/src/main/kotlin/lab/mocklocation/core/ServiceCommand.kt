package lab.mocklocation.core

/** UI → 服务的命令。 */
sealed interface ServiceCommand {
    data object Start : ServiceCommand
    data object Stop : ServiceCommand
    data class Update(val target: Coordinates) : ServiceCommand
}
