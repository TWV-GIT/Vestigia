package be.wolf.metalfinds.data.export

import android.content.Context
import android.graphics.Bitmap
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.ZoneCoordinateFormatter
import be.wolf.metalfinds.data.ZonePoint
import be.wolf.metalfinds.data.ZonePolygon
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipFindsExportService {
    private const val DETAIL_MAP_WIDTH = 1000
    private const val DETAIL_MAP_HEIGHT = 760
    private const val OVERVIEW_MAP_WIDTH = 720
    private const val OVERVIEW_MAP_HEIGHT = 400

    fun export(
        context: Context,
        bundle: ExportFindBundle,
        options: ExportOptions,
        onProgress: ((ExportProgress) -> Unit)? = null
    ): File {
        val warnings = bundle.warnings.toMutableList()
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, "vestigia-${System.currentTimeMillis()}.zip")
        val totalSteps = bundle.zones.size + bundle.allFinds.size + 2
        var completedSteps = 0

        fun reportProgress(phase: String, increment: Boolean = false) {
            if (increment) completedSteps += 1
            onProgress?.invoke(ExportProgress(phase = phase, completedSteps = completedSteps, totalSteps = totalSteps))
        }

        val zoneMapPaths = mutableMapOf<String, String>()
        val zoneMapCalibrations = mutableMapOf<String, ManifestRasterCalibration>()
        var overviewMapPath: String? = null
        val includedImageRefs = mutableMapOf<String, MutableList<ManifestImageRef>>()

        val manifest = ZipManifest(
            schemaVersion = "1.4",
            generatedAtEpochMs = System.currentTimeMillis(),
            exportIdentity = ManifestExportIdentity(
                appName = "Vestigia",
                artifactLabel = "Vestigia export",
                coordinateSystem = ManifestCoordinateSystem(
                    storageValue = options.coordinateSystem.storageValue,
                    displayName = options.coordinateSystem.displayName,
                    xLabel = options.coordinateSystem.xLabel,
                    yLabel = options.coordinateSystem.yLabel
                )
            ),
            options = ManifestOptions(options.includeAlreadyExported, options.markExportedAfterSuccess),
            summary = ManifestSummary(bundle.zones.size, bundle.allFinds.size, 0),
            warnings = warnings,
            overview = null,
            zones = emptyList(),
            unzonedFinds = emptyList()
        )

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            bundle.zones.forEach { zoneBundle ->
                reportProgress("Bundling ZIP zone ${zoneBundle.zone.name.ifBlank { zoneBundle.zone.id }}", increment = true)
                val polygon = ZonePolygon.fromStored(zoneBundle.zone.polygonDraft, zoneBundle.zone.polygonJson)
                val zoneBounds = polygon.toBounds()
                val mapRender = zoneBounds?.let { TileImageExportService.render(it, width = DETAIL_MAP_WIDTH, height = DETAIL_MAP_HEIGHT) }
                if (mapRender != null) {
                    val path = "zones/${sanitize(zoneBundle.zone.id)}/map.png"
                    addBitmap(zip, path, mapRender.bitmap)
                    zoneMapPaths[zoneBundle.zone.id] = path
                    zoneMapCalibrations[zoneBundle.zone.id] = mapRender.calibration
                    mapRender.bitmap.recycle()
                } else if (zoneBounds != null) {
                    warnings += "Raster tile image unavailable for zone ${zoneBundle.zone.id}; detail view falls back to overlay-only rendering."
                }

                zoneBundle.finds.forEach { findBundle ->
                    reportProgress("Bundling ZIP media ${findBundle.pinNumber}/${bundle.allFinds.size}", increment = true)
                    appendFindImages(context, zip, findBundle, warnings, includedImageRefs)
                }
            }

            bundle.unzonedFinds.forEach { findBundle ->
                reportProgress("Bundling ZIP media ${findBundle.pinNumber}/${bundle.allFinds.size}", increment = true)
                appendFindImages(context, zip, findBundle, warnings, includedImageRefs)
            }

            val zones = bundle.zones.map { zoneBundle ->
                val polygon = ZonePolygon.fromStored(zoneBundle.zone.polygonDraft, zoneBundle.zone.polygonJson)
                val bounds = polygon.toBounds()
                val osm = bounds?.let {
                    runCatching { OsmVectorExportService.fetch(it) }.getOrElse { error ->
                        warnings += "OSM vector data unavailable for zone ${zoneBundle.zone.id}: ${error.message ?: error::class.java.simpleName}"
                        null
                    }
                }
                if (bounds != null && osm == null) {
                    warnings += "OSM vector data unavailable for zone ${zoneBundle.zone.id}; export falls back to zone geometry only for this area."
                }
                ManifestZone(
                    id = zoneBundle.zone.id,
                    name = zoneBundle.zone.name,
                    description = zoneBundle.zone.description,
                    group = zoneBundle.zone.groupName,
                    tags = zoneBundle.zone.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() },
                    mapImagePath = zoneMapPaths[zoneBundle.zone.id],
                    mapCalibration = zoneMapCalibrations[zoneBundle.zone.id],
                    polygon = polygon.map { ManifestCoordinate(it.latitude, it.longitude) },
                    displayPolygon = polygon.map { point ->
                        val fields = ZoneCoordinateFormatter.format(point, options.coordinateSystem)
                        ManifestDisplayCoordinate(
                            xLabel = options.coordinateSystem.xLabel,
                            yLabel = options.coordinateSystem.yLabel,
                            x = fields.x,
                            y = fields.y
                        )
                    },
                    bounds = bounds,
                    surfaceAreaSquareMeters = ZonePolygon.computeArea(polygon).squareMeters,
                    osm = osm,
                    finds = zoneBundle.finds.map { findBundle ->
                        mapFind(findBundle, includedImageRefs[findBundle.find.id].orEmpty(), options)
                    }
                )
            }
            val unzonedFinds = bundle.unzonedFinds.map { mapFind(it, includedImageRefs[it.find.id].orEmpty(), options) }
            val totalImages = includedImageRefs.values.sumOf { it.size }
            val overviewBounds = zones.mapNotNull { it.bounds }.mergeBounds()
            var overviewMapCalibration: ManifestRasterCalibration? = null
            overviewBounds?.let { bounds ->
                val render = TileImageExportService.render(bounds, width = OVERVIEW_MAP_WIDTH, height = OVERVIEW_MAP_HEIGHT)
                if (render != null) {
                    overviewMapPath = "overview/map.png"
                    overviewMapCalibration = render.calibration
                    addBitmap(zip, overviewMapPath!!, render.bitmap)
                    render.bitmap.recycle()
                } else {
                    warnings += "Raster tile image unavailable for overview map; overview falls back to markers on a plain canvas."
                }
            }
            val overview = ManifestOverview(
                bounds = overviewBounds,
                mapImagePath = overviewMapPath,
                mapCalibration = overviewMapCalibration,
                areaCenters = zones.mapNotNull { zone ->
                    zone.bounds?.let { bounds ->
                        ManifestAreaCenter(
                            zoneId = zone.id,
                            name = zone.name.ifBlank { "Unnamed zone" },
                            lat = (bounds.minLat + bounds.maxLat) / 2.0,
                            lng = (bounds.minLng + bounds.maxLng) / 2.0
                        )
                    }
                }
            )
            val finalManifest = manifest.copy(
                summary = ManifestSummary(bundle.zones.size, bundle.allFinds.size, totalImages),
                warnings = warnings.toList(),
                overview = overview,
                zones = zones,
                unzonedFinds = unzonedFinds
            )

            reportProgress("Writing ZIP manifest", increment = true)
            addBytes(zip, "manifest.json", Json { prettyPrint = true }.encodeToString(finalManifest).toByteArray())
            addBytes(zip, "index.html", buildInteractiveHtml(finalManifest).toByteArray())
        }
        reportProgress("ZIP ready", increment = true)
        return outFile
    }

    private fun appendFindImages(
        context: Context,
        zip: ZipOutputStream,
        findBundle: FindExportBundle,
        warnings: MutableList<String>,
        includedImageRefs: MutableMap<String, MutableList<ManifestImageRef>>
    ) {
        findBundle.images.forEachIndexed { index, image ->
            val imgPath = "finds/${sanitize(findBundle.find.id)}/image-${(index + 1).toString().padStart(3, '0')}.jpg"
            when (val imageRead = readImageBytes(context, image.imageUri)) {
                null -> warnings += "Unreadable image skipped for find ${findBundle.find.id}: ${image.imageUri}"
                else -> if (imageRead.bytes == null) {
                    warnings += "Unreadable image skipped for find ${findBundle.find.id}: ${image.imageUri} (${imageRead.reason}) — ${imageRead.detail}"
                } else {
                    addBytes(zip, imgPath, imageRead.bytes)
                    includedImageRefs.getOrPut(findBundle.find.id) { mutableListOf() }
                        .add(ManifestImageRef(path = imgPath, sourceUri = image.imageUri))
                }
            }
        }
    }

    private fun mapFind(findBundle: FindExportBundle, images: List<ManifestImageRef>, options: ExportOptions): ManifestFind {
        val displayCoordinate = findBundle.find.latitude?.let { lat ->
            findBundle.find.longitude?.let { lng ->
                val fields = ZoneCoordinateFormatter.format(ZonePoint(lat, lng), options.coordinateSystem)
                ManifestDisplayCoordinate(
                    xLabel = options.coordinateSystem.xLabel,
                    yLabel = options.coordinateSystem.yLabel,
                    x = fields.x,
                    y = fields.y
                )
            }
        }
        return ManifestFind(
            pinNumber = findBundle.pinNumber,
            id = findBundle.find.id,
            status = findBundle.find.status,
            foundAt = findBundle.find.foundAt,
            acquiredAt = findBundle.find.acquiredAt,
            latitude = findBundle.find.latitude,
            longitude = findBundle.find.longitude,
            displayCoordinate = displayCoordinate,
            group = findBundle.find.groupName,
            tags = findBundle.find.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() },
            notes = findBundle.find.notes,
            images = images
        )
    }

    internal data class ImageReadResult(
        val bytes: ByteArray?,
        val reason: String? = null,
        val detail: String? = null
    )

    internal fun readImageBytes(context: Context, imageUri: String): ImageReadResult? {
        return runCatching {
            ImageStorageService.openInputStream(context, imageUri)?.use { input ->
                ImageReadResult(bytes = input.readBytes())
            } ?: ImageStorageService.legacyAssetAccessFailure(context, imageUri).let {
                ImageReadResult(bytes = null, reason = it.reason, detail = it.detail)
            }
        }.getOrElse { error ->
            val failure = ImageStorageService.legacyAssetAccessFailure(context, imageUri)
            ImageReadResult(bytes = null, reason = failure.reason, detail = error.message ?: failure.detail)
        }
    }

    private fun addBitmap(zip: ZipOutputStream, path: String, bitmap: Bitmap) {
        val bytes = java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            out.toByteArray()
        }
        addBytes(zip, path, bytes)
    }

    private fun addBytes(zip: ZipOutputStream, path: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun sanitize(value: String): String = value.lowercase().replace(Regex("[^a-z0-9._-]"), "_")

    internal fun buildInteractiveHtml(manifest: ZipManifest): String {
        val manifestJson = Json.encodeToString(manifest)
        return """
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>Vestigia export</title>
  <style>
    :root { color-scheme: light dark; }
    * { box-sizing: border-box; }
    body { font-family: system-ui, sans-serif; margin: 0; background: #0f172a; color: #e2e8f0; }
    header { padding: 16px 20px; background: #111827; border-bottom: 1px solid #334155; }
    main { display: grid; grid-template-columns: minmax(320px, 420px) 1fr; min-height: calc(100vh - 70px); }
    aside { padding: 16px; border-right: 1px solid #334155; overflow: auto; background: #111827; }
    section { padding: 16px; overflow: auto; }
    .card { background: #1e293b; border: 1px solid #334155; border-radius: 12px; padding: 12px; margin-bottom: 12px; }
    .zone { cursor: pointer; }
    .zone.active { outline: 2px solid #38bdf8; }
    .zone-title { display: flex; justify-content: space-between; gap: 8px; align-items: baseline; }
    .pill { display: inline-block; padding: 2px 8px; border-radius: 999px; background: #0f172a; border: 1px solid #334155; font-size: .8rem; color: #cbd5e1; }
    .muted { color: #94a3b8; font-size: 0.92rem; }
    .map-shell { background: #020617; border-radius: 16px; border: 1px solid #334155; padding: 12px; }
    .map-title { display: flex; justify-content: space-between; gap: 12px; align-items: center; margin-bottom: 12px; }
    svg { width: 100%; display: block; background: #f8fafc; border-radius: 16px; box-shadow: 0 10px 30px rgba(15,23,42,.35); }
    #overviewMap { height: 200px; }
    #detailMap { height: min(78vh, 900px); }
    .map-image { opacity: .94; }
    .overview-zone { fill: rgba(14,165,233,.12); stroke: #0f172a; stroke-width: 1.8; cursor: pointer; }
    .overview-zone.active { fill: rgba(2,132,199,.26); stroke: #0284c7; stroke-width: 2.4; }
    .overview-label { font: 12px system-ui, sans-serif; fill: #0f172a; }
    .landuse-fill { fill: rgba(34, 197, 94, .18); stroke: rgba(34, 197, 94, .48); stroke-width: 1.2; }
    .building-fill { fill: rgba(148, 163, 184, .36); stroke: rgba(100, 116, 139, .65); stroke-width: 1; }
    .water-line { fill: none; stroke: rgba(14, 165, 233, .75); stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
    .road-line { fill: none; stroke: rgba(71, 85, 105, .75); stroke-width: 2.5; stroke-linecap: round; stroke-linejoin: round; }
    .road-line.primary { stroke: rgba(249, 115, 22, .82); stroke-width: 3.2; }
    .road-line.secondary { stroke: rgba(245, 158, 11, .8); stroke-width: 2.8; }
    .zone-fill { fill: rgba(14,165,233,.14); stroke: #0284c7; stroke-width: 2.4; }
    .find-pin { fill: #dc2626; stroke: #fff; stroke-width: 1.5; cursor: pointer; }
    .find-label, .place-label { font: 12px system-ui, sans-serif; fill: #0f172a; }
    table { width: 100%; border-collapse: collapse; font-size: .92rem; }
    th, td { text-align: left; padding: 6px 4px; border-bottom: 1px solid #334155; vertical-align: top; }
    dialog { border: 0; border-radius: 16px; padding: 0; max-width: min(720px, 95vw); width: 100%; background: #111827; color: #e2e8f0; }
    dialog::backdrop { background: rgba(15,23,42,.75); }
    .modal-body { padding: 16px; }
    .gallery { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px,1fr)); gap: 12px; }
    .gallery img { width: 100%; border-radius: 12px; display: block; background: #0f172a; }
    button { background: #0284c7; color: white; border: 0; border-radius: 8px; padding: 8px 12px; cursor: pointer; }
    @media (max-width: 900px) { main { grid-template-columns: 1fr; } aside { border-right: 0; border-bottom: 1px solid #334155; } }
  </style>
</head>
<body>
<header>
  <strong>Vestigia export</strong>
  <div class="muted">Interactive offline document. Bundled raster map imagery renders without network after extraction; displayed coordinates use ${escapeHtml(manifest.exportIdentity.coordinateSystem.displayName)}.</div>
</header>
<main>
  <aside>
    <div class="card">
      <div><strong>Total finds:</strong> ${manifest.summary.totalFinds}</div>
      <div><strong>Total zones:</strong> ${manifest.summary.totalZones}</div>
      <div><strong>Total images:</strong> ${manifest.summary.totalImages}</div>
      <div><strong>Coordinate system:</strong> ${escapeHtml(manifest.exportIdentity.coordinateSystem.displayName)}</div>
    </div>
    <div class="card">
      <div><strong>Area overview</strong></div>
      <div class="muted" style="margin: 4px 0 10px;">Select a zone here or in the list to jump between distant exported areas.</div>
      <svg id="overviewMap" viewBox="0 0 360 200" preserveAspectRatio="xMidYMid meet" aria-label="Area overview map"></svg>
    </div>
    <div id="zoneList"></div>
    <div class="card">
      <div><strong>Unzoned finds:</strong> ${manifest.unzonedFinds.size}</div>
      <div class="muted">Pins stay clickable to inspect notes, coordinates, and images.</div>
    </div>
  </aside>
  <section>
    <div class="map-shell">
      <div class="map-title">
        <div>
          <div id="detailTitle"><strong>Zone map</strong></div>
          <div id="detailMeta" class="muted">Select an area to inspect its bundled raster tile imagery.</div>
        </div>
        <div class="pill" id="detailSource">Offline bundled tiles</div>
      </div>
      <svg id="detailMap" viewBox="0 0 1000 760" preserveAspectRatio="xMidYMid meet" aria-label="Export map"></svg>
    </div>
  </section>
</main>
<dialog id="findDialog"><div class="modal-body" id="findDialogBody"></div></dialog>
<script>
const manifest = ${manifestJson};
const overviewSvg = document.getElementById('overviewMap');
const detailSvg = document.getElementById('detailMap');
const zoneList = document.getElementById('zoneList');
const dialog = document.getElementById('findDialog');
const dialogBody = document.getElementById('findDialogBody');
const detailTitle = document.getElementById('detailTitle');
const detailMeta = document.getElementById('detailMeta');
const detailSource = document.getElementById('detailSource');

let activeZoneId = manifest.zones[0]?.id || null;

function esc(value) {
  return String(value ?? '').replace(/[&<>\"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '\"': '&quot;', "'": '&#39;' }[ch]));
}

function createSvgNode(name, attrs = {}) {
  const node = document.createElementNS('http://www.w3.org/2000/svg', name);
  Object.entries(attrs).forEach(([key, value]) => node.setAttribute(key, value));
  return node;
}

function latToWorldY(latitude, zoom) {
  const clamped = Math.max(-85.05112878, Math.min(85.05112878, latitude));
  const rad = clamped * Math.PI / 180;
  const mercator = Math.log(Math.tan(rad) + 1 / Math.cos(rad));
  const scale = 256 * Math.pow(2, zoom);
  return (1 - mercator / Math.PI) / 2 * scale;
}

function lonToWorldX(longitude, zoom) {
  const scale = 256 * Math.pow(2, zoom);
  return (longitude + 180) / 360 * scale;
}

function createProjector(bounds, width, height, pad, calibration) {
  if (calibration) {
    const scaleX = width / calibration.width;
    const scaleY = height / calibration.height;
    return {
      x: lng => (lonToWorldX(lng, calibration.zoom) - calibration.topLeftWorldX) * scaleX,
      y: lat => (latToWorldY(lat, calibration.zoom) - calibration.topLeftWorldY) * scaleY,
    };
  }

  const minLat = bounds?.minLat ?? 0;
  const maxLat = bounds?.maxLat ?? 1;
  const minLng = bounds?.minLng ?? 0;
  const maxLng = bounds?.maxLng ?? 1;
  const xSpan = Math.max(maxLng - minLng, 1e-9);
  const ySpan = Math.max(maxLat - minLat, 1e-9);
  return {
    x: lng => pad + ((lng - minLng) / xSpan) * (width - pad * 2),
    y: lat => height - pad - ((lat - minLat) / ySpan) * (height - pad * 2),
  };
}

function renderZoneList() {
  zoneList.innerHTML = manifest.zones.map(zone => `
    <div class="card zone§{zone.id === activeZoneId ? ' active' : ''}" data-zone-id="§{esc(zone.id)}">
      <div class="zone-title">
        <strong>§{esc(zone.name || 'Unnamed zone')}</strong>
        <span class="pill">§{zone.mapImagePath ? 'Bundled raster tiles' : 'Overlay only'}</span>
      </div>
      <div class="muted">§{zone.finds.length} finds • §{zone.displayPolygon.length} polygon points</div>
      <table>
        <thead><tr><th>#</th><th>§{esc(manifest.exportIdentity.coordinateSystem.xLabel)}</th><th>§{esc(manifest.exportIdentity.coordinateSystem.yLabel)}</th></tr></thead>
        <tbody>
          §{zone.displayPolygon.map((point, index) => `<tr><td>§{index + 1}</td><td>§{esc(point.x)}</td><td>§{esc(point.y)}</td></tr>`).join('')}
        </tbody>
      </table>
    </div>
  `).join('');
  zoneList.querySelectorAll('.zone').forEach(node => node.addEventListener('click', () => {
    activeZoneId = node.dataset.zoneId;
    renderAll();
  }));
}

function renderOverviewMap() {
  overviewSvg.innerHTML = '';
  const zones = manifest.zones || [];
  const bounds = manifest.overview?.bounds;
  if (!bounds || !zones.length) {
    const text = createSvgNode('text', { x: 16, y: 24, class: 'overview-label' });
    text.textContent = 'No zone overview available';
    overviewSvg.appendChild(text);
    return;
  }
  const projector = createProjector(bounds, 360, 200, 20, manifest.overview?.mapCalibration);
  if (manifest.overview?.mapImagePath) {
    overviewSvg.appendChild(createSvgNode('image', {
      href: manifest.overview.mapImagePath,
      x: 0,
      y: 0,
      width: 360,
      height: 200,
      preserveAspectRatio: 'none',
      class: 'map-image'
    }));
  }
  zones.forEach(zone => {
    if (!zone.polygon?.length) return;
    const centroid = (manifest.overview?.areaCenters || []).find(center => center.zoneId === zone.id);
    const polygon = createSvgNode('polygon', {
      points: zone.polygon.map(point => `§{projector.x(point.lng)},§{projector.y(point.lat)}`).join(' '),
      class: `overview-zone§{zone.id === activeZoneId ? ' active' : ''}`
    });
    polygon.addEventListener('click', () => {
      activeZoneId = zone.id;
      renderAll();
    });
    overviewSvg.appendChild(polygon);
    if (centroid) {
      const label = createSvgNode('text', {
        x: projector.x(centroid.lng) + 8,
        y: projector.y(centroid.lat) - 8,
        class: 'overview-label'
      });
      label.textContent = centroid.name;
      overviewSvg.appendChild(label);
    }
  });
}

function roadClass(category) {
  return ['motorway', 'trunk', 'primary'].includes(category) ? 'road-line primary'
    : ['secondary', 'tertiary'].includes(category) ? 'road-line secondary'
    : 'road-line';
}

function drawPolyline(svg, projector, feature, className) {
  if (!feature?.points?.length) return;
  svg.appendChild(createSvgNode('polyline', {
    points: feature.points.map(point => `§{projector.x(point.lng)},§{projector.y(point.lat)}`).join(' '),
    class: className
  }));
}

function drawPolygon(svg, projector, feature, className) {
  if (!feature?.points?.length) return;
  svg.appendChild(createSvgNode('polygon', {
    points: feature.points.map(point => `§{projector.x(point.lng)},§{projector.y(point.lat)}`).join(' '),
    class: className
  }));
}

function renderDetailMap() {
  detailSvg.innerHTML = '';
  const zone = manifest.zones.find(item => item.id === activeZoneId) || manifest.zones[0];
  if (!zone) {
    detailTitle.innerHTML = '<strong>Zone map</strong>';
    detailMeta.textContent = 'No exported zone available.';
    detailSource.textContent = 'Offline bundled tiles';
    return;
  }
  const bounds = zone.bounds || zone.osm?.bounds || manifest.overview?.bounds;
  const projector = createProjector(bounds, 1000, 760, 28, zone.mapCalibration);
  detailTitle.innerHTML = `<strong>§{esc(zone.name || 'Unnamed zone')}</strong>`;
  detailMeta.textContent = `§{zone.finds.length} finds • §{zone.mapImagePath ? 'Bundled raster tile imagery' : 'Zone geometry only'}`;
  detailSource.textContent = zone.mapImagePath ? 'OpenStreetMap raster tiles bundled at export time' : 'Offline zone geometry';

  if (zone.mapImagePath) {
    detailSvg.appendChild(createSvgNode('image', {
      href: zone.mapImagePath,
      x: 0,
      y: 0,
      width: 1000,
      height: 760,
      preserveAspectRatio: 'none',
      class: 'map-image'
    }));
  }

  if (zone.polygon?.length) {
    detailSvg.appendChild(createSvgNode('polygon', {
      points: zone.polygon.map(point => `§{projector.x(point.lng)},§{projector.y(point.lat)}`).join(' '),
      class: 'zone-fill'
    }));
  }

  zone.finds.forEach(find => addFindPin(find, zone.name || 'Unnamed zone', projector));
}

function addFindPin(find, zoneName, projector) {
  if (typeof find.latitude !== 'number' || typeof find.longitude !== 'number') return;
  const group = createSvgNode('g');
  const circle = createSvgNode('circle', {
    cx: projector.x(find.longitude),
    cy: projector.y(find.latitude),
    r: 7,
    class: 'find-pin'
  });
  circle.addEventListener('click', (event) => {
    event.stopPropagation();
    openFindDialog(find, zoneName);
  });
  const label = createSvgNode('text', {
    x: projector.x(find.longitude) + 10,
    y: projector.y(find.latitude) - 10,
    class: 'find-label'
  });
  label.textContent = `#§{find.pinNumber}`;
  group.appendChild(circle);
  group.appendChild(label);
  detailSvg.appendChild(group);
}

function openFindDialog(find, zoneName) {
  const images = (find.images || []).map(image => `<a href="§{esc(image.path)}" target="_blank" rel="noreferrer"><img src="§{esc(image.path)}" alt="§{esc(find.id)} image" /></a>`).join('');
  const coord = find.displayCoordinate
    ? `<div><strong>§{esc(find.displayCoordinate.xLabel)}:</strong> §{esc(find.displayCoordinate.x)}</div><div><strong>§{esc(find.displayCoordinate.yLabel)}:</strong> §{esc(find.displayCoordinate.y)}</div>`
    : '<div><strong>Coordinates:</strong> -</div>';
  dialogBody.innerHTML = `
    <div style="display:flex; justify-content:space-between; gap:16px; align-items:start; margin-bottom:12px;">
      <div>
        <h2 style="margin:0 0 8px;">Find #§{esc(find.pinNumber)} — §{esc(find.id)}</h2>
        <div><strong>Zone:</strong> §{esc(zoneName)}</div>
        <div><strong>Status:</strong> §{esc(find.status)}</div>
        <div><strong>Group:</strong> §{esc(find.group || '-')}</div>
        <div><strong>Tags:</strong> §{esc((find.tags || []).join(', ') || '-')}</div>
        §{coord}
        <div><strong>Notes:</strong> §{esc(find.notes || '-')}</div>
      </div>
      <button id="closeDialogButton">Close</button>
    </div>
    <div class="gallery">§{images || '<div class="muted">No images exported for this find.</div>'}</div>
  `;
  dialog.showModal();
  document.getElementById('closeDialogButton').addEventListener('click', () => dialog.close());
}

function renderAll() {
  renderZoneList();
  renderOverviewMap();
  renderDetailMap();
}

dialog.addEventListener('click', event => {
  const rect = dialog.getBoundingClientRect();
  const inside = rect.top <= event.clientY && event.clientY <= rect.bottom && rect.left <= event.clientX && event.clientX <= rect.right;
  if (!inside) dialog.close();
});
renderAll();
</script>
</body>
</html>
        """.trimIndent().replace("§", "$")
    }

    private fun escapeHtml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun List<ZonePoint>.toBounds(): ManifestBounds? =
        if (isEmpty()) null else ManifestBounds(
            minLat = minOf { it.latitude },
            maxLat = maxOf { it.latitude },
            minLng = minOf { it.longitude },
            maxLng = maxOf { it.longitude }
        )

    private fun List<ManifestBounds>.mergeBounds(): ManifestBounds? =
        if (isEmpty()) null else ManifestBounds(
            minLat = minOf { it.minLat },
            maxLat = maxOf { it.maxLat },
            minLng = minOf { it.minLng },
            maxLng = maxOf { it.maxLng }
        )
}
