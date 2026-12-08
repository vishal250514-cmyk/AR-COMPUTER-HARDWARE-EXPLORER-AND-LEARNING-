# AR COMPUTER EXPLORER
### Explore • Interact • Learn Computer Hardware in 3D & Augmented Reality

A complete **Java 21 + Java Swing + OpenCV 4.9.0 + SQLite + Blender-Compatible Wavefront OBJ 3D** educational simulator built for college mini-project demonstrations and computer expo exhibitions.

---

## Implemented Modules & Features

1. **Module 1 — AR Camera Experience (`ArExperiencePanel`)**
   - Live laptop webcam feed via OpenCV `VideoCapture` with Pause / Resume, camera index switching (`Webcam 0/1/2`), and Full-Screen AR toggle.
   - Real-time ArUco fiducial marker detection (`DICT_4X4_50`) and 6-DoF 3D pose estimation (`Calib3d.solvePnP` with `SOLVEPNP_IPPE_SQUARE`) + temporal pose smoothing.
   - Generates a printable marker sheet (`assets/markers/AR_Motherboard_Marker_Sheet.png`) for Marker `#0` (Motherboard Base) and Markers `#1–#4` (CPU, RAM, GPU, SSD).
   - Includes a clearly labeled **Virtual Marker Demo** feed that warps the real ArUco marker through a perspective desk view and runs the exact same OpenCV detector + `solvePnP` pipeline when no physical webcam is connected.

2. **Module 2 — 3D Hardware Explorer (`HardwareExplorerPanel`)**
   - Detailed multi-part Blender-compatible Wavefront `.obj` / `.mtl` models for all 10 hardware components:
     `Motherboard`, `CPU`, `RAM`, `GPU`, `SSD`, `HDD`, `SMPS`, `CPU Cooling Fan`, `Heat Sink`, `CMOS Battery`.
   - Orbit, zoom, pan, preset angles (`Isometric`, `Front`, `Top-Down`, `Side`), click-to-select pixel picking, floating HUD callouts, and `Show on Motherboard` toggle.

3. **Module 3 — Interactive Motherboard (Integrated in AR & Explorer)**
   - Clicking any component on the live AR or 3D Motherboard highlights it with neon wireframe, renders data/power bus connection lines (`CPU ↔ RAM`, `CPU ↔ GPU`, `SMPS ↔ Motherboard`), supports real-time Exploded View in AR, and displays Beginner/Advanced specifications.

4. **Module 4 — Virtual Computer Assembly (`VirtualAssemblyPanel`)**
   - 7-step interactive **Drag-and-Drop** PC assembly simulator (`Motherboard → CPU → Cooling Fan/Heatsink → RAM → GPU → SSD → SMPS`).
   - Pulsing 3D target ghost sockets, drop-in installation animation, out-of-order educational warnings, mistake counter, timer, and SQLite build record persistence.

5. **Module 5 — Exploded View (`ExplodedViewPanel`)**
   - Smooth animated separation of all 10 hardware subsystems along 3D vectors with interactive inspection, bus connection overlay, and `Reset Assembly`.

6. **Module 6 — Learning Centre & Glossary (`LearningCentrePanel`)**
   - Structured beginner-friendly lessons (Definition, Purpose, How It Works, Specifications, Applications, Advantages, Related Components) paired with spinning 3D previews, global `Beginner / Advanced` mode switch, component search, and a searchable 16-term Hardware Glossary.

7. **Module 7 — AR Quiz Game (`ArQuizPanel`)**
   - All 5 quiz formats: *Identify Hardware (3D)*, *Match Function*, *Find on 3D Motherboard* (click directly on the 3D board!), *Multiple Choice*, and *Assembly Challenges*.
   - Difficulty levels (`Beginner`, `Intermediate`, `Expert`), countdown timer, instant explanations, and SQLite score tracking.

8. **Module 8 — Hardware Comparison (`ComparisonPanel`)**
   - Dual 3D previews and visual metric bar charts comparing: `HDD vs SSD`, `RAM vs ROM`, `CPU vs GPU`, and `Air Cooling vs Liquid Cooling`.

9. **User Progress & Achievements (`ProgressPanel`)**
   - Per-component mastery tracker, 6 unlockable achievement badges, quiz leaderboard, and assembly completion logs stored in `data/ar_computer_explorer.db`.

---

## Project Package Structure

- `src/com/arcomputer/Main.java` — Application launcher
- `src/com/arcomputer/model/` — Domain POJOs (`HardwareComponent`, `QuizQuestion`, `QuizResult`, `AssemblyRecord`, `GlossaryTerm`, `AchievementBadge`, `AppMode`)
- `src/com/arcomputer/db/` — SQLite connectivity, schema & seed data (`DatabaseManager`, `HardwareDao`, `QuizDao`, `ProgressDao`)
- `src/com/arcomputer/engine3d/` — 3D math (`Vec3`, `Mat4`), `.obj`/`.mtl` loader (`ObjModelLoader`), model generator (`HardwareObjExporter`), scene graph (`SceneNode`, `PcSceneFactory`), Z-buffered renderer (`SoftwareRenderer3D`), and Swing viewport (`Interactive3DViewport`)
- `src/com/arcomputer/ar/` — OpenCV native loader (`OpenCVLoader`), marker sheet generator (`MarkerGenerator`), and 6-DoF ArUco tracker (`ArTracker`, `ArTrackingResult`)
- `src/com/arcomputer/ui/` & `src/com/arcomputer/ui/modules/` — Futuristic glassmorphism Swing UI and all 8 modules
- `lib/` — Bundled JAR dependencies (`opencv-4.9.0-0.jar`, `sqlite-jdbc-3.46.1.3.jar`, `slf4j-api-2.0.16.jar`, `slf4j-nop-2.0.16.jar`)

---

## How to Build & Run

### Option A: Quick Run on Windows (Command Line)
```bat
build.bat
run.bat
```

### Option B: Eclipse IDE
1. Open **Eclipse IDE** (`Java 21` / JDK 21).
2. Click **File → Open Projects from File System...** (or **Import → Existing Projects into Workspace**).
3. Select this project root folder (`COMPUTER EXPO`). `.project` and `.classpath` are pre-configured with `lib/*.jar`.
4. Run `com.arcomputer.Main` as a **Java Application**.

### Using Blender 3D Models
- The 10 `.obj` and `hardware.mtl` models in `assets/models/` use standard Wavefront OBJ/MTL syntax (`v`, `vn`, `f`, `mtllib`, `usemtl`, `g`).
- You can import any of them into **Blender**, customize or replace them (`File → Export → Wavefront (.obj)` keeping the same filename in `assets/models/`), and `ObjModelLoader` will load your custom Blender geometry automatically.
- **Note on 3D Engine Choice**: To achieve flicker-free alpha compositing over live OpenCV webcam video in Java Swing without platform-specific OpenGL driver crashes, 3D rendering uses a custom Java Z-buffered Phong/specular software rasterizer (`SoftwareRenderer3D`) that integrates directly with OpenCV's `solvePnP` projection matrix.
