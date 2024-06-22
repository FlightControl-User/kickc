package dk.camelot64.kickc.model.linker;

/**
 * Represents the platform information for the linker.
 * This class is used to manage the platform details during the linking process.
 */
public class LinkPlatform {

    /** The platform information for the linker. */
    private String linkPlatform;

    /**
     * Constructs a new LinkPlatform instance with the specified platform information.
     *
     * @param linkPlatform the platform information
     */
    public LinkPlatform(String linkPlatform) {
        this.linkPlatform = linkPlatform;
    }

    /**
     * Gets the platform information.
     *
     * @return the platform information
     */
    public String getLinkPlatform() {
        return linkPlatform;
    }

    /**
     * Sets the platform information.
     *
     * @param linkPlatform the platform information to set
     */
    public void setLinkPlatform(String linkPlatform) {
        this.linkPlatform = linkPlatform;
    }
}
