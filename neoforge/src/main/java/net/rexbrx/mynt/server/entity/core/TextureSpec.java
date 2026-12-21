package net.rexbrx.mynt.server.entity.core;

import javax.annotation.Nullable;

/**
 * Onde ficam as texturas. Arquivo: {@code <folder><age>_<species>_<gender>[_<variante>][_decayed|_bones].png}
 * ex.: {@code textures/entity/deer/adult_deer_male.png}, {@code .../adult_deer_female_albino.png}.
 * A textura normal NAO tem sufixo de variante.
 *
 * @param species nome da especie nos arquivos (null = path do id do EntityType)
 * @param folder  pasta; {@code {species}} e substituido (ex.: "textures/dinosaurs/{species}/")
 */
public record TextureSpec(@Nullable String species, String folder) {
    public static final String DEFAULT_FOLDER = "textures/entity/{species}/";

    public TextureSpec {
        if (!folder.endsWith("/")) folder = folder + "/";
    }

    public static TextureSpec defaults() { return new TextureSpec(null, DEFAULT_FOLDER); }
}
