package org.hexworks.zircon.fonts

import org.hexworks.zircon.compose.ComposeResourceLoader
import org.hexworks.zircon.fonts.resources.Res
import org.hexworks.zircon.internal.resource.BuiltInNerdFontResource

/**
 * Makes the font files behind [org.hexworks.zircon.api.NerdFontResources] loadable.
 * Compose resources belong to the module that ships them, so the loader has to be told
 * about this one.
 */
public object NerdFonts {

    private const val PREFIX = "files" + BuiltInNerdFontResource.FONTS_DIR + "/"
    private var installed = false

    /**
     * Registers the Nerd Font files with [ComposeResourceLoader]. Call it once at startup,
     * before a grid uses a Nerd Font; calling it again does nothing.
     */
    public fun install() {
        if (installed) return
        installed = true
        ComposeResourceLoader.addProjectResources { path ->
            if (path.startsWith(PREFIX)) Res.readBytes(path) else null
        }
    }
}
