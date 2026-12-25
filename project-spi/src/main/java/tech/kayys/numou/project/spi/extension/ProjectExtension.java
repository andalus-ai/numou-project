package tech.kayys.numou.project.spi.extension;

/**
 * Marker contract implemented by an industry module that contributes
 * capabilities to Numou Project.
 *
 * Implementations describe their extension only. Business behavior,
 * persistence and lifecycle remain owned by the contributing module.
 */
public interface ProjectExtension {

    ProjectExtensionDescriptor descriptor();
}
