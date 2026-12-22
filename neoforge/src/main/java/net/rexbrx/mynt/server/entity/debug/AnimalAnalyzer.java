package net.rexbrx.mynt.server.entity.debug;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.rexbrx.mynt.MyntConstants;
import net.rexbrx.mynt.server.entity.core.AnimalBase;

/**
 * Saida do relatorio: chat do jogador, console (log) e arquivo
 * {@code animaldataanalysis/<animal>/<animal>_<yyyy-MM-dd_HH-mm-ss>.txt} (na pasta do jogo/servidor).
 * Agachado: o chat mostra so as secoes-resumo (console e arquivo sempre completos).
 */
public final class AnimalAnalyzer {
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private AnimalAnalyzer() {}

    /** Le o animal e envia para chat + console + arquivo. Devolve o arquivo salvo (ou null se falhou). */
    @Nullable
    public static Path analyze(ServerPlayer player, AnimalBase animal) {
        AnimalDataReader.Report report = AnimalDataReader.read(animal);
        String text = report.toPlainText();

        // console
        for (String line : text.split("\n")) {
            MyntConstants.LOGGER.info("[Analyzer] {}", line);
        }

        // arquivo
        Path file = save(report, text);

        // chat
        boolean summary = player.isShiftKeyDown();
        player.sendSystemMessage(Component.literal("== Animal Analyzer: " + report.animalName() + " ==")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        for (AnimalDataReader.Section section : report.sections()) {
            if (summary && !section.summary()) continue;
            MutableComponent msg = Component.literal("-- " + section.title() + " --")
                    .withStyle(ChatFormatting.GOLD);
            for (AnimalDataReader.Line line : section.lines()) {
                msg.append(Component.literal("\n"));
                if (line.value() == null) {
                    msg.append(Component.literal(line.key()).withStyle(ChatFormatting.DARK_GRAY));
                } else {
                    msg.append(Component.literal(line.key() + ": ").withStyle(ChatFormatting.AQUA));
                    msg.append(Component.literal(line.value()).withStyle(ChatFormatting.WHITE));
                }
            }
            player.sendSystemMessage(msg);
        }
        if (summary) {
            player.sendSystemMessage(Component.literal("(resumo - sem agachar o chat mostra tudo)")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        player.sendSystemMessage(file != null
                ? Component.literal("Relatorio completo salvo em: " + file.toAbsolutePath()).withStyle(ChatFormatting.GREEN)
                : Component.literal("Nao foi possivel salvar o arquivo (veja o console).").withStyle(ChatFormatting.RED));
        return file;
    }

    @Nullable
    private static Path save(AnimalDataReader.Report report, String text) {
        try {
            String name = report.animalName().replaceAll("[^a-zA-Z0-9_.-]", "_");
            Path dir = AnimalDataReader.baseDir().resolve(name);
            Files.createDirectories(dir);
            Path file = dir.resolve(name + "_" + LocalDateTime.now().format(FILE_STAMP) + ".txt");
            Files.writeString(file, text, StandardCharsets.UTF_8);
            return file;
        } catch (IOException | RuntimeException e) {
            MyntConstants.LOGGER.error("[Analyzer] Falha ao salvar relatorio: {}", e.toString());
            return null;
        }
    }
}
