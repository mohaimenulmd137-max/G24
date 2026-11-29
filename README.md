# GeoMotion — Map Animation & Video Studio

GeoMotion is an Android map animation and video studio (inspired by GeoLayers 3) with:
- **Real Detailed Map Tiles**: Satellite Hybrid, Dark GeoLayers, OpenStreetMap Street, Terrain Topo, and Editorial Atlas with disk caching & offline vector fallback.
- **Sequential Scene-by-Scene Storyboard (Up to 1 Hour)**: Chain unlimited scenes one after another — Fly & Zoom, Country Highlight, Route Journey, 360° Orbit, Title Cards, or Blank/Pause gaps — each with exact **Minutes & Seconds** timing (`00:01` to `60:00`).
- **100% In-App Smart Director**: Understands Bengali, English & Banglish text or voice prompts, auto-corrects misspelled place names, and builds sequential timelines without any external AI API key.
- **Audio Beat-Syncing**: Import MP3/WAV/M4A tracks or use built-in synth beats with automatic BPM/onset detection and keyframe beat-snapping.
- **Real-Time GPS Tracking**: Record live movement paths via Android LocationManager and convert them into animated route videos.
- **MP4 Video Export**: Hardware-accelerated H.264 + AAC `.mp4` export saved directly to `Movies/GeoMotion/`.

## Build on GitHub Actions
Push this repository to GitHub (`main` or `master` branch) and open the **Actions** tab. The included `.github/workflows/android-build.yml` workflow automatically runs unit tests, builds `app-debug.apk`, and uploads it as a downloadable artifact.
