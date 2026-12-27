package com.example.data

import com.example.model.DeviceTelemetry
import kotlinx.coroutines.delay

/**
 * Single interface for all AI interactions inside RAT AI.
 * Currently backed by PlaceholderAiRepository because Firebase AI Logic setup was declined.
 */
interface AiRepository {
    val isLiveAiEnabled: Boolean
    suspend fun ask(prompt: String, telemetry: DeviceTelemetry): String
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = false

    override suspend fun ask(prompt: String, telemetry: DeviceTelemetry): String {
        delay(650)
        val q = prompt.lowercase()
        val realRam = telemetry.realRamTotalBytes?.let { DeviceTelemetryProvider.formatBytes(it) }
            ?: "indisponível"
        val realStorage = telemetry.realStorageAvailableBytes?.let { DeviceTelemetryProvider.formatBytes(it) }
            ?: "indisponível"
        val battery = telemetry.realBatteryPercent?.let { "$it%" } ?: "indisponível"

        return when {
            "ram" in q || "memória" in q || "memoria" in q || "dispositivo" in q || "bateria" in q ->
                """
                [Resposta de exemplo — Firebase AI Logic desativado]

                Resumo real lido do aparelho agora:
                • RAM física total: $realRam
                • Armazenamento livre: $realStorage
                • Bateria: $battery
                • Perfil conceitual exibido no painel: 8 GB RAM / 250 GB

                Para respostas inteligentes completas via Gemini, ative o Firebase AI Logic neste projeto.
                """.trimIndent()

            "clima" in q || "tempo" in q ->
                """
                [Resposta de exemplo — Firebase AI Logic desativado]

                Você pode consultar o clima real na Tela Inicial usando a permissão de localização ou buscando uma cidade manualmente (dados via Open-Meteo).

                Ative o Firebase AI Logic para habilitar recomendações climáticas geradas por IA.
                """.trimIndent()

            "arquivo" in q || "file" in q || "nota" in q ->
                """
                [Resposta de exemplo — Firebase AI Logic desativado]

                No RAT Files você pode criar pastas, notas reais (.txt, .md, .json) e importar arquivos ou fotos do dispositivo com segurança via seletor nativo do Android.

                Ative o Firebase AI Logic para resumos e organização inteligente de arquivos com Gemini.
                """.trimIndent()

            else ->
                """
                [Resposta de exemplo — Firebase AI Logic desativado]

                Recebi sua mensagem: "$prompt".
                Como o Firebase não foi ativado neste projeto, estou operando em modo demonstração local com respostas pré-definidas.

                Para conectar o RAT AI ao Gemini em tempo real via Firebase AI Logic, solicite a ativação do Firebase.
                """.trimIndent()
        }
    }
}
