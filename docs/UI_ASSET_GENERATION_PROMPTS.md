# PHANTOM GHOST — UI Asset Generation Prompts

These prompts are for optional artwork assets only. The actual app screens, text, buttons, fields, cards, navigation and animations must be implemented in Jetpack Compose.

## Global art direction
Use the user-approved PHANTOM GHOST identity: deep black/obsidian, electric cyan and neon purple, with crisp angular geometry and restrained glow. Do not introduce gold, amber, yellow, glossy fantasy effects, or a different hooded character design. Use the supplied original logo as the visual reference. Avoid clutter, fake interface text, watermarks, logos from other brands, and random symbols. Generate clean assets that can be cropped for mobile layouts.

## 1. Main Phantom Ghost emblem
"Create an original, premium futuristic emblem for an AI assistant brand named PHANTOM GHOST. A mysterious but friendly abstract spectral core formed from elegant geometric energy lines, centered composition, obsidian-black background, controlled neon purple and electric-blue edge light with a small cyan highlight, symmetrical, highly recognizable at tiny app-icon size, polished 3D-meets-vector finish, no letters, no words, no watermark, square 1:1."

## 2. Assistant orb
"Create a single luminous AI energy orb for a premium mobile assistant interface. Perfectly centered spherical core, layered translucent glass rings, subtle flowing light filaments, inner electric-blue and violet glow, a restrained cyan highlight, deep black background, sophisticated and calm rather than aggressive, crisp silhouette, no text, no UI, no watermark, square 1:1."

## 3. Welcome onboarding background
"Create a minimal cinematic background for a futuristic personal AI onboarding screen. Vast deep obsidian space, very subtle purple and electric-blue atmospheric haze, a small distant luminous energy point in the center, faint elegant particles, large clean dark negative space for app text and buttons, premium restrained lighting, no text, no logos, no interface elements, vertical 9:16."

## 4. Ghost Brain illustration
"Create a refined abstract illustration representing AI reasoning and planning: a luminous geometric neural constellation with connected nodes and a central light, obsidian background, electric-blue and violet lines with tiny cyan accents, clean composition, readable at small mobile-card size, no text, no letters, no watermark, square 1:1."

## 5. Ghost Memory illustration
"Create a refined abstract illustration representing secure digital memory: a transparent crystalline archive with a few softly glowing data layers and connected points, obsidian background, violet and electric-blue lighting, small cyan accent, calm premium sci-fi aesthetic, no text, no letters, no watermark, square 1:1."

## 6. Ghost Ears and Voice illustration
"Create a refined abstract illustration representing speech input and voice output: elegant sound-wave ribbons flowing around a small luminous audio core, obsidian background, electric-blue and violet light with a restrained cyan accent, balanced simple silhouette, no microphone brand, no text, no letters, no watermark, square 1:1."

## 7. Ghost Eyes illustration
"Create a refined abstract illustration representing visual understanding: a minimal luminous lens surrounded by a few geometric image fragments and subtle scanning rings, obsidian background, electric-blue and violet light with a tiny cyan accent, clean and non-threatening, no text, no letters, no watermark, square 1:1."

## 8. Ghost Hands illustration
"Create a refined abstract illustration representing user-authorized device actions: a translucent geometric hand made of light interacting with a simple floating control node, elegant and minimal, obsidian background, violet and electric-blue lighting, small cyan highlight, no text, no letters, no watermark, square 1:1."

## 9. Voice enrollment screen background
"Create a quiet, minimal background for a voice-personalization setup screen. Deep obsidian black, a centered faint circular audio resonance pattern, gentle electric-blue and violet light, subtle cyan indicator, lots of negative space for instructions and a waveform rendered by the app, no person, no text, no UI, no watermark, vertical 9:16."

## 10. Empty conversation state
"Create a small, understated illustration for an empty AI conversation screen: a floating glass-like energy orb with two delicate orbit lines, centered on a transparent or pure black background, violet and electric-blue glow with a tiny cyan accent, minimal visual weight so chat messages remain the focus, no text, no UI, no watermark, square 1:1."

## 11. Offline mode illustration
"Create a minimal abstract illustration representing private on-device intelligence without internet: a small luminous core inside a protective transparent geometric shell, disconnected from external network lines, obsidian background, electric-blue and violet light, tiny cyan detail, premium and calm, no text, no letters, no watermark, square 1:1."

## 12. System health illustration
"Create a clean abstract technical illustration representing device health and performance: three elegant translucent rings suggesting memory, processor and battery status, restrained neon purple, electric blue and cyan on obsidian black, balanced composition, no numbers, no labels, no text, no watermark, square 1:1."

## Implementation notes
- Do not generate an entire screen with text baked into the image.
- Prefer SVG/vector icons for small feature symbols; they stay sharp and are easier to recolor.
- Keep the orb as an image or vector asset, while its pulse, rotation and state transitions are animated in Compose.
- Export transparent PNG/WebP where supported for isolated assets; use 9:16 backgrounds only when needed.
- Optimize assets for Android density buckets and avoid unnecessarily huge source images.
