package gg.tan.fablepet.core

import gg.tan.fablepet.companion.CompanionEntityService
import gg.tan.fablepet.companion.CompanionService
import gg.tan.fablepet.companion.PlayerCompanionRepository
import gg.tan.fablepet.config.ConfigService
import gg.tan.fablepet.db.Database
import gg.tan.fablepet.gui.GuiEngine
import gg.tan.fablepet.gui.listeners.GuiListener
import gg.tan.fablepet.hologram.HologramService
import gg.tan.fablepet.incubator.EggConfigService
import gg.tan.fablepet.incubator.IncubatorRepository
import gg.tan.fablepet.incubator.IncubatorService
import gg.tan.fablepet.items.CustomItemService
import gg.tan.fablepet.mm.MiniMessageService
import gg.tan.fablepet.pets.PetService
import gg.tan.fablepet.pets.db.PetRepository
import gg.tan.fablepet.pets.items.PetItemService
import gg.tan.fablepet.pets.species.SpeciesConfigService
import gg.tan.fablepet.residents.ActiveResidentRepository
import gg.tan.fablepet.residents.ResidentService
import gg.tan.fablepet.sanctuary.IncubatorRepository as SanctuaryIncubatorRepository
import gg.tan.fablepet.sanctuary.SanctuaryEntityService
import gg.tan.fablepet.sanctuary.SanctuaryRepository
import gg.tan.fablepet.sanctuary.SanctuaryService
import gg.tan.fablepet.sanctuary.listeners.EntityProtectionListener
import gg.tan.fablepet.sanctuary.listeners.SanctuaryInteractListener
import gg.tan.fablepet.sanctuary.listeners.SanctuaryPlaceListener
import gg.tan.fablepet.sanctuary.ui.SanctuaryUiService
import org.bukkit.plugin.java.JavaPlugin
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class Services private constructor(
    val plugin: JavaPlugin,
    val keys: FablePetKeys,
    val config: ConfigService,
    val miniMessage: MiniMessageService,
    val database: Database,
    val customItems: CustomItemService,

    val sanctuaryRepository: SanctuaryRepository,
    val sanctuaryIncubatorRepository: SanctuaryIncubatorRepository,
    val sanctuaryEntityService: SanctuaryEntityService,
    val hologramService: HologramService,
    val sanctuaryService: SanctuaryService,

    val eggConfigService: EggConfigService,
    val incubatorRepository: IncubatorRepository,
    val incubatorService: IncubatorService,

    val speciesConfigService: SpeciesConfigService,
    val petRepository: PetRepository,
    val petService: PetService,
    val petItemService: PetItemService,

    val activeResidentRepository: ActiveResidentRepository,
    val residentService: ResidentService,

    val playerCompanionRepository: PlayerCompanionRepository,
    val companionEntityService: CompanionEntityService,
    val companionService: CompanionService,

    val guiEngine: GuiEngine,
    val sanctuaryUiService: SanctuaryUiService,
) {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "FablePet-Shutdown").apply { isDaemon = true }
    }

    fun shutdown() {
        executor.submit {
            runCatching { companionService.shutdown() }
            runCatching { incubatorService.shutdown() }
            runCatching { hologramService.shutdown() }
            runCatching { database.stop() }
        }
        executor.shutdown()
        executor.awaitTermination(10, TimeUnit.SECONDS)
    }

    companion object {
        fun bootstrap(plugin: JavaPlugin): Services {
            val keys = FablePetKeys(plugin)
            val config = ConfigService(plugin)
            config.loadAll()

            val miniMessage = MiniMessageService(plugin, config)
            val database = Database(plugin, config)
            val customItems = CustomItemService(plugin, keys, miniMessage, config)

            val sanctuaryRepository = SanctuaryRepository(plugin)
            val sanctuaryIncubatorRepository = SanctuaryIncubatorRepository(plugin)
            val sanctuaryEntityService = SanctuaryEntityService(plugin, config)
            val hologramService = HologramService(plugin, miniMessage, config)

            val sanctuaryService = SanctuaryService(
                plugin = plugin,
                keys = keys,
                config = config,
                miniMessage = miniMessage,
                customItems = customItems,
                sanctuaryRepository = sanctuaryRepository,
                incubatorRepository = sanctuaryIncubatorRepository,
                sanctuaryEntityService = sanctuaryEntityService,
                hologramService = hologramService
            )

            val eggConfigService = EggConfigService(plugin, config, miniMessage, keys, customItems)
            val incubatorRepository = IncubatorRepository(plugin)

            val speciesConfigService = SpeciesConfigService(plugin, config)
            val petRepository = PetRepository()
            val petService = PetService(plugin, config, eggConfigService, speciesConfigService, petRepository)
            val petItemService = PetItemService(plugin, keys, config, miniMessage)

            val playerCompanionRepository = PlayerCompanionRepository()
            val companionEntityService = CompanionEntityService(plugin, keys, config)
            val companionService = CompanionService(plugin, config, sanctuaryService, petService, playerCompanionRepository, companionEntityService)

            val incubatorService = IncubatorService(
                plugin = plugin,
                config = config,
                miniMessage = miniMessage,
                sanctuaryService = sanctuaryService,
                sanctuaryEntityService = sanctuaryEntityService,
                hologramService = hologramService,
                eggConfigService = eggConfigService,
                incubatorRepository = incubatorRepository,
                petService = petService,
                petItemService = petItemService
            )

            val activeResidentRepository = ActiveResidentRepository()
            val residentService = ResidentService(plugin, config, sanctuaryService, petService, activeResidentRepository)

            val guiEngine = GuiEngine(
                plugin = plugin,
                miniMessage = miniMessage,
                config = config,
                customItems = customItems,
                keys = keys,
                sanctuaryService = sanctuaryService,
                incubatorService = incubatorService,
                petService = petService,
                petItemService = petItemService,
                residentService = residentService,
                companionService = companionService
            )
            val sanctuaryUiService = SanctuaryUiService(plugin, miniMessage, config, guiEngine, sanctuaryService, keys)

            plugin.server.pluginManager.registerEvents(SanctuaryPlaceListener(plugin, sanctuaryService), plugin)
            plugin.server.pluginManager.registerEvents(
    EntityProtectionListener(plugin, sanctuaryService, incubatorService, companionEntityService, config),
    plugin
)
            plugin.server.pluginManager.registerEvents(SanctuaryInteractListener(plugin, sanctuaryUiService), plugin)
            plugin.server.pluginManager.registerEvents(
                GuiListener(plugin, guiEngine, eggConfigService, incubatorService, petItemService, petService, miniMessage),
                plugin
            )

            return Services(
                plugin = plugin,
                keys = keys,
                config = config,
                miniMessage = miniMessage,
                database = database,
                customItems = customItems,
                sanctuaryRepository = sanctuaryRepository,
                sanctuaryIncubatorRepository = sanctuaryIncubatorRepository,
                sanctuaryEntityService = sanctuaryEntityService,
                hologramService = hologramService,
                sanctuaryService = sanctuaryService,
                eggConfigService = eggConfigService,
                incubatorRepository = incubatorRepository,
                incubatorService = incubatorService,
                speciesConfigService = speciesConfigService,
                petRepository = petRepository,
                petService = petService,
                petItemService = petItemService,
                activeResidentRepository = activeResidentRepository,
                residentService = residentService,
                playerCompanionRepository = playerCompanionRepository,
                companionEntityService = companionEntityService,
                companionService = companionService,
                guiEngine = guiEngine,
                sanctuaryUiService = sanctuaryUiService
            )
        }
    }
}
