# HiDPI map rendering notes

## What changed
- Added a `HighResolutionMapPreferences` feature flag, default OFF.
- Added `RasterSourceConfig` so raster sources can declare tile size, pixel ratio, and native HiDPI support.
- Enabled higher-resolution raster rendering on:
  - Main map
  - Zone editor
  - Capture mini-map
- Disabled osmdroid DPI tile upscaling when the feature flag is ON.
- Increased parcels WMS request size from the same EPSG:3857 BBOX to 512px requests in HiDPI mode.
- Narrowed HiDPI behavior so only geometrically safe sources advertise larger tile geometry.

## Provider behavior
- **OpenStreetMap**: no native HiDPI endpoint used here, so HiDPI mode now keeps the standard 256px tile geometry.
- **MapTiler hybrid overlay**: native HiDPI enabled via `@2x` requests on the existing `maps/hybrid/256/...` pattern, rendered as 512px tiles.
- **Digitaal Vlaanderen WMTS layers** (Orthophoto, Ferraris, Hillshade, Skyview): no native HiDPI endpoint assumed, so HiDPI mode now keeps the standard tile geometry.
- **Parcels WMS overlay**: same BBOX, same EPSG:3857, larger WIDTH/HEIGHT in HiDPI mode.

## Root cause
- The regression came from treating non-native HiDPI XYZ/WMTS sources as if a `zoom + 1`, `x * 2`, `y * 2` request could still be rendered by osmdroid as a single 512px tile at the original `{z,x,y}` slot.
- That changes the geographic footprint of the fetched raster. osmdroid still places the bitmap using the original tile index, so the bitmap is drawn over the wrong map area.
- MapTiler was unaffected because its `@2x` endpoint preserves the same geographic footprint while only increasing raster density.

## What was tested
- `./gradlew testDebugUnitTest --tests 'be.wolf.metalfinds.data.RasterMapSourceTest' --tests 'be.wolf.metalfinds.RasterTileDensityPolicyTest' --tests 'be.wolf.metalfinds.MapBaseSupportTest' --tests 'be.wolf.metalfinds.MapChromeAttributionPolicyTest'`
- `./gradlew assembleDebug`

## Observed / expected impact
- Map geometry stays correct for OSM and Vlaanderen WMTS layers.
- MapTiler satellite overlay still benefits from native retina tiles.
- Parcels overlay still benefits from larger same-BBOX WMS rasters.
- Non-native raster sources may look less sharp than the removed oversampling path, but they no longer misalign.
