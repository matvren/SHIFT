"""Builds bundled map styles: dark style with POI layers (shops, cafes, etc.).

OpenFreeMap's "dark" style has no POI layers, so shops never appear.
This script takes the OpenFreeMap dark style and adds POI layers that
read the "poi" layer from the same OpenMapTiles vector source.
Output: app/src/main/assets/map_dark.json
Run: python tools/build_map_style.py (needs network)
"""
import json
import os
import urllib.request

OUT_DIR = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets")


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode("utf-8"))


def poi_layers(min_zooms):
    """Three POI layers, like OpenFreeMap 'liberty', tuned for a dark map.
    min_zooms = (rank1, rank7, rank20) minimum zoom levels."""
    def layer(lid, minzoom, rank_filter):
        name = ["case", ["has", "name:nonlatin"],
                ["concat", ["get", "name:latin"], "\n", ["get", "name:nonlatin"]],
                ["coalesce", ["get", "name_en"], ["get", "name"]]]
        return {
            "id": lid,
            "type": "symbol",
            "source": "openmaptiles",
            "source-layer": "poi",
            "minzoom": minzoom,
            "filter": ["all",
                       ["match", ["geometry-type"], ["MultiPoint", "Point"], True, False],
                       *rank_filter],
            "layout": {
                "icon-image": ["match", ["get", "subclass"],
                               ["florist", "furniture"], ["get", "subclass"],
                               ["get", "class"]],
                "icon-size": ["interpolate", ["linear"], ["zoom"], 14, 0.8, 17, 1.1],
                "text-anchor": "top",
                "text-field": name,
                "text-font": ["Noto Sans Regular"],
                "text-max-width": 9,
                "text-offset": [0, 0.7],
                "text-size": ["interpolate", ["linear"], ["zoom"], 14, 10, 17, 12.5],
                "text-padding": 2,
            },
            "paint": {
                "text-color": "#EDEDF0",
                "text-halo-color": "#0B0B0C",
                "text-halo-width": 1.4,
                "text-halo-blur": 0.4,
                "icon-opacity": 0.95,
            },
        }

    r1, r7, r20 = min_zooms
    return [
        layer("poi_r1", r1, [[">=", ["get", "rank"], 1], ["<", ["get", "rank"], 7]]),
        layer("poi_r7", r7, [[">=", ["get", "rank"], 7], ["<", ["get", "rank"], 20]]),
        layer("poi_r20", r20, [[">=", ["get", "rank"], 20]]),
        {
            "id": "poi_transit",
            "type": "symbol",
            "source": "openmaptiles",
            "source-layer": "poi",
            "minzoom": 13,
            "filter": ["match", ["get", "class"], ["airport", "bus", "rail"], True, False],
            "layout": {
                "icon-image": ["to-string", ["get", "class"]],
                "icon-size": 0.8,
                "text-anchor": "left",
                "text-field": ["coalesce", ["get", "name_en"], ["get", "name"]],
                "text-font": ["Noto Sans Regular"],
                "text-max-width": 9,
                "text-offset": [0.9, 0],
                "text-size": 11.5,
            },
            "paint": {
                "text-color": "#A9C4D8",
                "text-halo-color": "#0B0B0C",
                "text-halo-width": 1.4,
            },
        },
    ]


def build_dark():
    style = fetch("https://tiles.openfreemap.org/styles/dark")
    paint_override = {
        "background": {"background-color": "#0B0B0C"},
        "water": {"fill-color": "#151A21"},
        "landuse_residential": {"fill-color": "#101013", "fill-opacity": 0.6},
        "landcover_wood": {"fill-color": "#0F1512"},
        "landuse_park": {"fill-color": "#0F1512"},
        "building": {"fill-color": "#151519", "fill-outline-color": "#202026"},
        "highway_minor": {"line-color": "#2A2A30"},
        "highway_major_inner": {"line-color": "#3A3A42"},
        "highway_motorway_inner": {"line-color": "#55555F"},
        "highway_major_casing": {"line-color": "#0B0B0C"},
        "highway_motorway_casing": {"line-color": "#0B0B0C"},
    }
    for layer in style["layers"]:
        lid = layer["id"]
        if lid in paint_override:
            layer.setdefault("paint", {}).update(paint_override[lid])
        paint = layer.get("paint", {})
        if "text-color" in paint:
            if lid.startswith("place_"):
                paint["text-color"] = "#D2D2D8"
            elif lid.startswith("highway_name"):
                paint["text-color"] = "#9A9AA4"
            elif lid.startswith("water_name"):
                paint["text-color"] = "#7E9BB2"
            else:
                paint["text-color"] = "#B8B8C0"
            paint["text-halo-color"] = "#0B0B0C"
    style["layers"].extend(poi_layers((13, 14, 16)))
    return style


def build_light():
    style = fetch("https://tiles.openfreemap.org/styles/bright")
    for layer in style["layers"]:
        if layer["id"] == "poi_r1":
            layer["minzoom"] = 13
        elif layer["id"] == "poi_r7":
            layer["minzoom"] = 14
        elif layer["id"] == "poi_r20":
            layer["minzoom"] = 16
    return style


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    for name, builder in (("map_dark.json", build_dark), ("map_light.json", build_light)):
        style = builder()
        path = os.path.join(OUT_DIR, name)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(style, f, separators=(",", ":"))
        print(name, len(style["layers"]), "layers", os.path.getsize(path), "bytes")


if __name__ == "__main__":
    main()
