package be.wolf.metalfinds.data.export

internal data class ExportFileSpec(
    val mimeType: String,
    val defaultExtension: String
)

internal fun ExportFormat.fileSpec(): ExportFileSpec = when (this) {
    ExportFormat.PDF -> ExportFileSpec(
        mimeType = "application/pdf",
        defaultExtension = "pdf"
    )
    ExportFormat.ZIP -> ExportFileSpec(
        mimeType = "application/zip",
        defaultExtension = "zip"
    )
    ExportFormat.KML -> ExportFileSpec(
        mimeType = "application/vnd.google-earth.kml+xml",
        defaultExtension = "kml"
    )
    ExportFormat.KMZ -> ExportFileSpec(
        mimeType = "application/vnd.google-earth.kmz",
        defaultExtension = "kmz"
    )
}
