package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Item(
    @SerialName("createdBy")
    var createdBy: IdentitySet? = null,

    /**
     * The Created Date Time.
     */
    @SerialName("createdDateTime")
    var createdDateTime: String? = null,//Calendar,

    /**
     * The CTag.
     */
    @SerialName("cTag")
    var cTag: String? = null,

    /**
     * The Description.
     */
    @SerialName("description")
    var description: String? = null,

    /**
     * The ETag.
     */
    @SerialName("eTag")
    var eTag: String? = null,

    /**
     * The Id.
     */
    @SerialName("id")
    var id: String = "",

    /**
     * The Last Modified By.
     */
    @SerialName("lastModifiedBy")
    var lastModifiedBy: IdentitySet? = null,

    /**
     * The Last Modified Date Time.
     */
    @SerialName("lastModifiedDateTime")
    var lastModifiedDateTime: String? = null,//Calendar,

    /**
     * The Name.
     */
    @SerialName("name")
    var name: String,

    /**
     * The Parent Reference.
     */
    @SerialName("parentReference")
    var parentReference: ItemReference? = null,

    /**
     * The Size.
     */
    @SerialName("size")
    var size: Long? = null,

    /**
     * The Web Url.
     */
    @SerialName("webUrl")
    var webUrl: String? = null,

    /**
     * The Folder.
     */
    @SerialName("folder")
    var folder: Folder? = null,

    @SerialName("file")
    val file: File? = null,

    @SerialName("content")
    val content: Content? = null
) : ModelBase()
